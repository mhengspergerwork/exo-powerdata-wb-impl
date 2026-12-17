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
    private String providerHierarchy;


    public RetrievalForecastResponse getForecastData(String cobString, String assetName,
                                                     ZonedDateTime startDateTime, ZonedDateTime endDateTime,
                                                     String provider) {

        LocalDate cob = LocalDate.parse(cobString, DateTimeFormatter.ofPattern("yyyyMMdd"));

        Optional<Asset> assetOpt = assetRepository.findByName(assetName);
        if (assetOpt.isEmpty()) {
            throw new IllegalArgumentException("Asset not found: " + assetName);
        }
        Asset asset = assetOpt.get();

        List<ForecastDataPoint> dataPoints = new ArrayList<>();

        if (provider != null) {
            dataPoints = getSingleProviderData(cob, asset, startDateTime, endDateTime, provider);
        }


        return new RetrievalForecastResponse(assetName, cobString, provider, dataPoints);
    }

    private List<ForecastDataPoint> getSingleProviderData(LocalDate cob, Asset asset,
                                                          ZonedDateTime startDateTime, ZonedDateTime endDateTime,
                                                          String provider) {
        List<ForecastData> rawData = forecastDataRepository
                .findByProviderAssetAndTimeRange(cob, provider, asset, startDateTime, endDateTime);

        List<ForecastDataPoint> retrieve_fc_dpts = rawData.stream()
                .map(fd -> new ForecastDataPoint(fd.getForecastTimeStamp(),
                        fd.getPowerMw(),
                        DataQuality.ORIGINAL))
                .collect(Collectors.toList());
        return retrieve_fc_dpts;
    }


}