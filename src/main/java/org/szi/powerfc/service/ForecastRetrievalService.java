package org.szi.powerfc.service;

import org.springframework.beans.factory.annotation.Autowired;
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
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ForecastRetrievalService {

    @Autowired
    private AssetRepository assetRepository;

    @Autowired
    private ForecastDataRepository forecastDataRepository;

    @Value("${forecast.provider.hierarchy}")
    private List<String> providerHierarchy;


    public RetrievalForecastResponse getForecastData(String cobString, String assetName,
                                                     ZonedDateTime startDateTime, ZonedDateTime endDateTime,
                                                     String provider) {

        LocalDate cob = LocalDate.parse(cobString, DateTimeFormatter.ofPattern("yyyyMMdd"));

        Optional<Asset> assetOpt = assetRepository.findByName(assetName);
        if (assetOpt.isEmpty()) {
            throw new IllegalArgumentException("Asset not found: " + assetName);
        }
        Asset asset = assetOpt.get();

        List<ForecastDataPoint> dataPoints;
        String responseProvider;

        if (provider != null) {
            dataPoints = getSingleProviderData(cob, asset, startDateTime, endDateTime, provider);
            responseProvider = provider;
        } else {
            dataPoints = getHierarchyData(cob, asset, startDateTime, endDateTime);
            responseProvider = String.join(",", providerHierarchy);
        }

        forwardFill(dataPoints);

        return new RetrievalForecastResponse(assetName, cobString, responseProvider, dataPoints);
    }

    /**
     * Merges the data of all providers in the configured hierarchy: for each timestamp the value of
     * the first provider (in hierarchy order) that has a non-null value is used. Timestamps where no
     * provider has a value are returned with a null value, to be imputed by {@link #forwardFill}.
     */
    private List<ForecastDataPoint> getHierarchyData(LocalDate cob, Asset asset,
                                                     ZonedDateTime startDateTime, ZonedDateTime endDateTime) {
        Map<ZonedDateTime, ForecastDataPoint> pointsByTimestamp = new TreeMap<>();

        for (String provider : providerHierarchy) {
            // CHANGED marks a value taken from a fallback provider
            DataQuality quality = provider.equals(providerHierarchy.get(0))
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
     * Imputes missing values with the last observed value (LOCF). Points before the first observed
     * value in the requested range stay null.
     */
    private void forwardFill(List<ForecastDataPoint> dataPoints) {
        Double previousValue = null;
        for (ForecastDataPoint point : dataPoints) {
            if (point.getPowerMw() != null) {
                previousValue = point.getPowerMw();
            } else if (previousValue != null) {
                point.setPowerMw(previousValue);
                point.setDataQuality(DataQuality.IMPUTED);
            }
        }
    }

    private List<ForecastDataPoint> getSingleProviderData(LocalDate cob, Asset asset,
                                                          ZonedDateTime startDateTime, ZonedDateTime endDateTime,
                                                          String provider) {
        List<ForecastData> rawData = forecastDataRepository
                .findByProviderAssetAndTimeRange(cob, provider, asset, startDateTime, endDateTime);

        List<ForecastDataPoint> retrieve_fc_dpts = rawData.stream()
                .map(fd -> new ForecastDataPoint(fd.getForecastTimeStamp(),
                        fd.getPowerMw(),
                        fd.getPowerMw() != null ? DataQuality.ORIGINAL : null))
                .collect(Collectors.toList());
        return retrieve_fc_dpts;
    }


}