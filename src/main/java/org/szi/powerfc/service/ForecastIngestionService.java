package org.szi.powerfc.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.szi.powerfc.dto.IngestionResponse;
import org.szi.powerfc.entity.Asset;
import org.szi.powerfc.entity.ForecastData;
import org.szi.powerfc.repository.AssetRepository;
import org.szi.powerfc.repository.ForecastDataRepository;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ForecastIngestionService {

    private static final Logger log = LoggerFactory.getLogger(ForecastIngestionService.class);

    private final AssetRepository assetRepository;
    private final ForecastDataRepository forecastDataRepository;
    private final String dataDirectory;
    private final List<String> providerHierarchy;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public ForecastIngestionService(AssetRepository assetRepository,
                                    ForecastDataRepository forecastDataRepository,
                                    @Value("${app.data.dir}") String dataDirectory,
                                    @Value("${forecast.provider.hierarchy}") List<String> providerHierarchy) {
        this.assetRepository = assetRepository;
        this.forecastDataRepository = forecastDataRepository;
        this.dataDirectory = dataDirectory;
        this.providerHierarchy = providerHierarchy;
    }

    /**
     * Reads the provider's forecast file of the given cob and upserts its values. Missing and invalid
     * values are stored as null.
     */
    @Transactional
    public IngestionResponse ingestForecastData(String cobString, String provider) throws IOException {
        LocalDate cob = LocalDate.parse(cobString, DateTimeFormatter.BASIC_ISO_DATE);
        List<Map<String, Object>> assetDataList = readForecastFile(cobString, provider);

        int inserts = 0;
        int updates = 0;

        for (Map<String, Object> assetData : assetDataList) {
            String assetName = (String) assetData.get("asset");
            Map<String, Object> enginesAll = (Map<String, Object>) assetData.get("engines_all");

            Asset asset = assetRepository.findByName(assetName)
                    .orElseGet(() -> assetRepository.save(new Asset(assetName)));

            Map<ZonedDateTime, ForecastData> existingByTimestamp = forecastDataRepository
                    .findByCobAndProviderAndAsset(cob, provider, asset)
                    .stream()
                    .collect(Collectors.toMap(ForecastData::getForecastTimeStamp, Function.identity()));

            for (Map.Entry<String, Object> entry : enginesAll.entrySet()) {
                ZonedDateTime timestamp = ZonedDateTime.parse(entry.getKey());
                Double powerMw = toPowerMw(entry.getValue(), assetName, entry.getKey());

                ForecastData existingData = existingByTimestamp.get(timestamp);
                if (existingData != null) {
                    existingData.setPowerMw(powerMw);
                    forecastDataRepository.save(existingData);
                    updates++;
                } else {
                    forecastDataRepository.save(new ForecastData(cob, provider, asset, timestamp, powerMw));
                    inserts++;
                }
            }
        }

        return new IngestionResponse(inserts, updates, 0);
    }

    private List<Map<String, Object>> readForecastFile(String cobString, String provider) throws IOException {
        // only configured providers are valid; this also keeps the file path inside the data directory
        if (!providerHierarchy.contains(provider)) {
            throw new IllegalArgumentException("Invalid provider: " + provider);
        }

        String filePath = String.format("%s/cob/%s/%s.json", dataDirectory, cobString, provider);
        File file = new File(filePath);

        if (!file.exists()) {
            throw new IOException("File not found: " + filePath);
        }

        return objectMapper.readValue(file, List.class);
    }

    /**
     * Converts a raw power value from the provider file. Anything that is not a JSON number
     * (e.g. letters) is treated as a missing value and stored as null, to be imputed at retrieval.
     */
    private Double toPowerMw(Object powerValue, String assetName, String timestamp) {
        if (powerValue instanceof Number number) {
            return number.doubleValue();
        }
        if (powerValue != null) {
            log.warn("Invalid power value '{}' for asset {} at {}, stored as missing", powerValue, assetName, timestamp);
        }
        return null;
    }
}
