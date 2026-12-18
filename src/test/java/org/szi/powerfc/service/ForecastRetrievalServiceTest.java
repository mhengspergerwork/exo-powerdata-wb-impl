package org.szi.powerfc.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.szi.powerfc.dto.DataQuality;
import org.szi.powerfc.dto.ForecastDataPoint;
import org.szi.powerfc.dto.RetrievalForecastResponse;
import org.szi.powerfc.entity.Asset;
import org.szi.powerfc.entity.ForecastData;
import org.szi.powerfc.repository.AssetRepository;
import org.szi.powerfc.repository.ForecastDataRepository;

import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = {"forecast.provider.hierarchy=provider-A,provider-B"})
public class ForecastRetrievalServiceTest {

    @Autowired
    private ForecastRetrievalService retrievalService;

    @Autowired
    private AssetRepository assetRepository;

    @Autowired
    private ForecastDataRepository forecastDataRepository;

    private String assetName1;
    //private String assetName2;

    private Asset testAsset;
    private LocalDate testCob;
    private ZonedDateTime startTime;
    private ZonedDateTime endTime;
    private List<Map<String, Object>> testData;

    @BeforeEach
    void setUp() {
        forecastDataRepository.deleteAll();
        assetRepository.deleteAll();
        assetName1 = "TestAsset1";
        testAsset = assetRepository.save(new Asset(assetName1));
        testCob = LocalDate.of(2025, 3, 25);
        startTime = ZonedDateTime.parse("2025-03-25T00:00:00Z");
        endTime = ZonedDateTime.parse("2025-03-25T06:00:00Z");

        testData = createTestData();
        setupTestData();
    }

    private List<Map<String, Object>> createTestData() {
        // Provider-A data with gaps at T01:00 and T03:00 (using HashMap for null values)
        Map<String, Object> providerA_data = new java.util.HashMap<>();
        providerA_data.put("2025-03-25T00:00:00Z", 100.0);
        providerA_data.put("2025-03-25T01:00:00Z", null);
        providerA_data.put("2025-03-25T02:00:00Z", 102.0);
        providerA_data.put("2025-03-25T03:00:00Z", null);
        providerA_data.put("2025-03-25T04:00:00Z", null);
        providerA_data.put("2025-03-25T05:00:00Z", null);

        // Provider-B data with gaps at T00:00 and T02:00 (using HashMap for null values)
        Map<String, Object> providerB_data = new java.util.HashMap<>();
        providerB_data.put("2025-03-25T00:00:00Z", null);
        providerB_data.put("2025-03-25T01:00:00Z", 201.0);
        providerB_data.put("2025-03-25T02:00:00Z", null);
        providerB_data.put("2025-03-25T03:00:00Z", 203.0);
        providerB_data.put("2025-03-25T04:00:00Z", null);
        providerB_data.put("2025-03-25T05:00:00Z", null);

        return List.of(
                Map.of(
                        "provider", "provider-A",
                        "asset", assetName1,
                        "data", providerA_data
                ),
                Map.of(
                        "provider", "provider-B",
                        "asset", assetName1,
                        "data", providerB_data
                )
        );
    }

    private void setupTestData() {
        for (Map<String, Object> providerData : testData) { //we iterate on list
            String provider = (String) providerData.get("provider");
            String assetName = (String) providerData.get("asset");

            // Find existing asset or create new one
            Asset asset = assetRepository.findByName(assetName)
                    .orElseGet(() -> assetRepository.save(new Asset(assetName)));

            Map<String, Object> dataPoints = (Map<String, Object>) providerData.get("data");

            for (Map.Entry<String, Object> entry : dataPoints.entrySet()) {
                String timestampStr = entry.getKey();
                Object powerValue = entry.getValue();

                ZonedDateTime timestamp = ZonedDateTime.parse(timestampStr);
                Double power = powerValue != null ? ((Number) powerValue).doubleValue() : null;
                var fc = new ForecastData(testCob, provider, asset, timestamp, power);
                forecastDataRepository.save(fc);
            }
        }
    }

    @Test
    void testGetForecastDataWithSpecificProviderB() {
        RetrievalForecastResponse response = retrievalService.getForecastData("20250325", assetName1,
                startTime, endTime, "provider-B");

        assertThat(response.getAsset()).isEqualTo(assetName1);
        assertThat(response.getCob()).isEqualTo("20250325");
        assertThat(response.getProvider()).isEqualTo("provider-B");
        assertThat(response.getData()).hasSize(6);

        //dbg
        List<ForecastDataPoint> data = response.getData();
        data.stream()
                .forEach(dp -> {
                    System.out.println(dp);
                });
        //todo: sz add more asserts
    }

    @Test
    void testGetForecastDataWithSpecificProviderA() { //todo: sz ok
        RetrievalForecastResponse response = retrievalService.getForecastData("20250325", assetName1,
                startTime, endTime, "provider-A");

        assertThat(response.getAsset()).isEqualTo(assetName1);
        assertThat(response.getCob()).isEqualTo("20250325");
        assertThat(response.getProvider()).isEqualTo("provider-A");
        assertThat(response.getData()).hasSize(6);

        List<ForecastDataPoint> data = response.getData();

        // T00:00 - has value, should be ORIGINAL
        assertThat(data.get(0).getPowerMw()).isEqualTo(100.0);
        assertThat(data.get(0).getDataQuality()).isEqualTo(DataQuality.ORIGINAL);


    }


    @Test
    void testForwardFillWithSpecificProviderA() {
        RetrievalForecastResponse response = retrievalService.getForecastData("20250325", assetName1,
                startTime, endTime, "provider-A");

        assertThat(response.getData())
                .extracting(ForecastDataPoint::getPowerMw)
                .containsExactly(100.0, 100.0, 102.0, 102.0, 102.0, 102.0);
        assertThat(response.getData())
                .extracting(ForecastDataPoint::getDataQuality)
                .containsExactly(DataQuality.ORIGINAL, DataQuality.IMPUTED, DataQuality.ORIGINAL,
                        DataQuality.IMPUTED, DataQuality.IMPUTED, DataQuality.IMPUTED);
    }

    @Test
    void testForwardFillKeepsLeadingNullWithSpecificProviderB() {
        RetrievalForecastResponse response = retrievalService.getForecastData("20250325", assetName1,
                startTime, endTime, "provider-B");

        assertThat(response.getData())
                .extracting(ForecastDataPoint::getPowerMw)
                .containsExactly(null, 201.0, 201.0, 203.0, 203.0, 203.0);
        assertThat(response.getData())
                .extracting(ForecastDataPoint::getDataQuality)
                .containsExactly(null, DataQuality.ORIGINAL, DataQuality.IMPUTED,
                        DataQuality.ORIGINAL, DataQuality.IMPUTED, DataQuality.IMPUTED);
    }

    @Test
    void testForwardFillUsesValueBeforeStartDateTime() {
        // 01:00 is null for provider-A; the 00:00 value lies outside the requested window
        RetrievalForecastResponse response = retrievalService.getForecastData("20250325", assetName1,
                startTime.plusHours(1), endTime, "provider-A");

        assertThat(response.getData())
                .extracting(ForecastDataPoint::getPowerMw)
                .containsExactly(100.0, 102.0, 102.0, 102.0, 102.0);
        assertThat(response.getData().get(0).getDataQuality()).isEqualTo(DataQuality.IMPUTED);
    }

    @Test
    void testForwardFillWithHierarchyUsesLatestValueBeforeStartDateTime() {
        // both providers are null at 04:00; B's 203 at 03:00 is later than A's 102 at 02:00
        RetrievalForecastResponse response = retrievalService.getForecastData("20250325", assetName1,
                startTime.plusHours(4), endTime, null);

        assertThat(response.getData())
                .extracting(ForecastDataPoint::getPowerMw)
                .containsExactly(203.0, 203.0);
        assertThat(response.getData())
                .extracting(ForecastDataPoint::getDataQuality)
                .containsExactly(DataQuality.IMPUTED, DataQuality.IMPUTED);
    }

    @Test
    void testForwardFillWithHierarchyPrefersHigherRankedProviderBeforeStartDateTime() {
        // both providers have a value at 06:00 and none at 07:00
        ZonedDateTime sixOClock = startTime.plusHours(6);
        forecastDataRepository.save(new ForecastData(testCob, "provider-A", testAsset, sixOClock, 110.0));
        forecastDataRepository.save(new ForecastData(testCob, "provider-B", testAsset, sixOClock, 120.0));
        forecastDataRepository.save(new ForecastData(testCob, "provider-A", testAsset, sixOClock.plusHours(1), null));
        forecastDataRepository.save(new ForecastData(testCob, "provider-B", testAsset, sixOClock.plusHours(1), null));

        RetrievalForecastResponse response = retrievalService.getForecastData("20250325", assetName1,
                sixOClock.plusHours(1), sixOClock.plusHours(2), null);

        assertThat(response.getData())
                .extracting(ForecastDataPoint::getPowerMw)
                .containsExactly(110.0);
    }

    @Test
    void testGetForecastDataWithHierarchy() {
        RetrievalForecastResponse response = retrievalService.getForecastData("20250325", assetName1,
                startTime, endTime, null);

        assertThat(response.getProvider()).isEqualTo("provider-A,provider-B");
        // provider-A first, provider-B where A is missing, forward fill where both are missing
        assertThat(response.getData())
                .extracting(ForecastDataPoint::getPowerMw)
                .containsExactly(100.0, 201.0, 102.0, 203.0, 203.0, 203.0);
        assertThat(response.getData())
                .extracting(ForecastDataPoint::getDataQuality)
                .containsExactly(DataQuality.ORIGINAL, DataQuality.CHANGED, DataQuality.ORIGINAL,
                        DataQuality.CHANGED, DataQuality.IMPUTED, DataQuality.IMPUTED);
    }

    @Test
    void testGetForecastDataAssetNotFound() {
        assertThatThrownBy(() -> retrievalService.getForecastData("20250325", "NonExistentAsset",
                startTime, endTime, "provider-A"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Asset not found: NonExistentAsset");
    }

}