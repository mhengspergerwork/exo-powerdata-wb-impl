package org.szi.powerfc.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.logging.log4j.util.Strings;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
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
import java.util.Optional;

@Service
public class ForecastIngestionService {

    private static final Logger log = LoggerFactory.getLogger(ForecastIngestionService.class);

    @Autowired
    private AssetRepository assetRepository;

    @Autowired
    private ForecastDataRepository forecastDataRepository;

    @Value("${app.data.dir}")
    private String dataDirectory;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Transactional
    public IngestionResponse ingestForecastData(String cobString, String provider) throws IOException {
        LocalDate cob = LocalDate.parse(cobString, DateTimeFormatter.ofPattern("yyyyMMdd"));

        String filePath = String.format("%s/cob/%s/%s.json", dataDirectory, cobString, provider);
        File file = new File(filePath);

        if (!file.exists()) {
            throw new IOException("File not found: " + filePath);
        }

        List<Map<String, Object>> assetDataList = objectMapper.readValue(file, List.class);

        int inserts = 0;
        int updates = 0;

        for (Map<String, Object> assetData : assetDataList) {
            String assetName = (String) assetData.get("asset");
            Map<String, Object> enginesAll = (Map<String, Object>) assetData.get("engines_all");

            // upsert
            Asset asset = assetRepository.findByName(assetName)
                    .orElseGet(() -> assetRepository.save(new Asset(assetName)));

            for (Map.Entry<String, Object> entry : enginesAll.entrySet()) {
                String timestampStr = entry.getKey();
                Object powerValue = entry.getValue();

                ZonedDateTime timestamp = ZonedDateTime.parse(timestampStr);
                Double powerMw = toPowerMw(powerValue, assetName, timestampStr);

                Optional<ForecastData> existingData = forecastDataRepository
                        .findByCobAndProviderAndAsset(cob, provider, asset)
                        .stream()
                        .filter(fd -> fd.getForecastTimeStamp().equals(timestamp))
                        .findFirst();

                if (existingData.isPresent()) {
                    ForecastData data = existingData.get();
                    data.setPowerMw(powerMw);
                    forecastDataRepository.save(data);
                    updates++;
                } else {
                    ForecastData newData = new ForecastData(cob, provider, asset, timestamp, powerMw);
                    forecastDataRepository.save(newData);
                    inserts++;
                }
            }
        }

        return new IngestionResponse(inserts, updates, 0);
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