package org.szi.powerfc.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.szi.powerfc.dto.DataQuality;
import org.szi.powerfc.dto.ForecastDataPoint;
import org.szi.powerfc.dto.RetrievalForecastResponse;
import org.szi.powerfc.entity.Asset;
import org.szi.powerfc.entity.ForecastData;
import org.szi.powerfc.repository.AssetRepository;
import org.szi.powerfc.repository.ForecastDataRepository;

import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

@Service
public class ForecastRetrievalService {

    private final AssetRepository assetRepository;
    private final ForecastDataRepository forecastDataRepository;
    private final List<String> providerHierarchy;

    public ForecastRetrievalService(AssetRepository assetRepository,
                                    ForecastDataRepository forecastDataRepository,
                                    @Value("${forecast.provider.hierarchy}") List<String> providerHierarchy) {
        this.assetRepository = assetRepository;
        this.forecastDataRepository = forecastDataRepository;
        this.providerHierarchy = providerHierarchy;
    }

    /**
     * Returns the forecast of the given provider, or, if no provider is given, of all providers merged
     * by the configured hierarchy. Missing values are forward filled.
     */
    public RetrievalForecastResponse getForecastData(String cobString, String assetName,
                                                     ZonedDateTime startDateTime, ZonedDateTime endDateTime,
                                                     String provider) {
        LocalDate cob = LocalDate.parse(cobString, DateTimeFormatter.BASIC_ISO_DATE);
        Asset asset = assetRepository.findByName(assetName)
                .orElseThrow(() -> new IllegalArgumentException("Asset not found: " + assetName));

        if (provider != null && !providerHierarchy.contains(provider)) {
            throw new IllegalArgumentException("Invalid provider: " + provider);
        }

        // a single provider is a hierarchy of one
        List<String> providers = provider != null ? List.of(provider) : providerHierarchy;

        List<ForecastDataPoint> dataPoints = mergeByHierarchy(cob, asset, startDateTime, endDateTime, providers);
        Double valueBeforeStart = findLatestValueBefore(cob, asset, startDateTime, providers);
        forwardFill(dataPoints, valueBeforeStart);

        return new RetrievalForecastResponse(assetName, cobString, String.join(",", providers), dataPoints);
    }

    /**
     * Merges the data of the given providers: for each timestamp the value of the first provider
     * (in hierarchy order) that has a non-null value is used. Timestamps where no provider has a value
     * are returned with a null value, to be imputed by {@link #forwardFill}.
     */
    private List<ForecastDataPoint> mergeByHierarchy(LocalDate cob, Asset asset,
                                                     ZonedDateTime startDateTime, ZonedDateTime endDateTime,
                                                     List<String> providers) {
        Map<ZonedDateTime, ForecastDataPoint> pointsByTimestamp = new TreeMap<>();

        for (String provider : providers) {
            // CHANGED marks a value taken from a fallback provider
            DataQuality quality = provider.equals(providers.get(0))
                    ? DataQuality.ORIGINAL
                    : DataQuality.CHANGED;

            List<ForecastData> providerData = forecastDataRepository
                    .findByProviderAssetAndTimeRange(cob, provider, asset, startDateTime, endDateTime);

            for (ForecastData forecast : providerData) {
                ForecastDataPoint dataPoint = pointsByTimestamp.computeIfAbsent(forecast.getForecastTimeStamp(),
                        timestamp -> new ForecastDataPoint(timestamp, null, null));

                // only fill timestamps that no higher-ranked provider has a value for
                if (dataPoint.getPowerMw() == null && forecast.getPowerMw() != null) {
                    dataPoint.setPowerMw(forecast.getPowerMw());
                    dataPoint.setDataQuality(quality);
                }
            }
        }

        return new ArrayList<>(pointsByTimestamp.values());
    }

    /**
     * Finds the last non-null value before the requested range, so that a gap at the start of the range
     * can be forward filled. The value at the latest timestamp wins; if several providers have a value at
     * that timestamp, the first one in the given (hierarchy) order wins.
     *
     * @return the value, or null if no provider has a value before {@code startDateTime}
     */
    private Double findLatestValueBefore(LocalDate cob, Asset asset, ZonedDateTime startDateTime,
                                         List<String> providers) {
        ForecastData latest = null;
        for (String provider : providers) {
            Optional<ForecastData> candidate = forecastDataRepository
                    .findLatestNonNullBefore(cob, provider, asset, startDateTime);

            // strictly later only: on equal timestamps the higher-ranked provider is kept
            if (candidate.isPresent() && (latest == null
                    || candidate.get().getForecastTimeStamp().isAfter(latest.getForecastTimeStamp()))) {
                latest = candidate.get();
            }
        }
        return latest != null ? latest.getPowerMw() : null;
    }

    /**
     * Imputes missing values with the last observed value (LOCF), starting from the value before the
     * requested range. Points stay null only if no value exists before them at all.
     */
    private void forwardFill(List<ForecastDataPoint> dataPoints, Double valueBeforeStart) {
        Double previousValue = valueBeforeStart;
        for (ForecastDataPoint dataPoint : dataPoints) {
            if (dataPoint.getPowerMw() != null) {
                previousValue = dataPoint.getPowerMw();
            } else if (previousValue != null) {
                dataPoint.setPowerMw(previousValue);
                dataPoint.setDataQuality(DataQuality.IMPUTED);
            }
        }
    }
}
