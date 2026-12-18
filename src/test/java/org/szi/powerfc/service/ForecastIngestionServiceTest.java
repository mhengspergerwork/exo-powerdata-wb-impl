package org.szi.powerfc.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import org.szi.powerfc.entity.Asset;
import org.szi.powerfc.entity.ForecastData;
import org.szi.powerfc.repository.AssetRepository;
import org.szi.powerfc.repository.ForecastDataRepository;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@TestPropertySource(properties = {"app.data.dir=target/ingestion-test-data"})
public class ForecastIngestionServiceTest {

    private static final String COB = "20250325";
    private static final String PROVIDER = "provider-A";
    private static final String ASSET = "IngestionTestAsset";

    @Autowired
    private ForecastIngestionService ingestionService;

    @Autowired
    private AssetRepository assetRepository;

    @Autowired
    private ForecastDataRepository forecastDataRepository;

    @BeforeEach
    void setUp() throws IOException {
        forecastDataRepository.deleteAll();
        assetRepository.deleteAll();

        Path file = Path.of("target/ingestion-test-data/cob", COB, PROVIDER + ".json");
        Files.createDirectories(file.getParent());
        Files.writeString(file, """
                [
                  {
                    "asset": "%s",
                    "engines_all": {
                      "2025-03-27T00:00:00Z": 13.24,
                      "2025-03-27T01:00:00Z": null,
                      "2025-03-27T02:00:00Z": "abc",
                      "2025-03-27T03:00:00Z": "13.5",
                      "2025-03-27T04:00:00Z": 14
                    }
                  }
                ]
                """.formatted(ASSET));
    }

    @Test
    void testIngestStoresNonNumericValuesAsMissing() throws IOException {
        ingestionService.ingestForecastData(COB, PROVIDER);

        Asset asset = assetRepository.findByName(ASSET).orElseThrow();
        List<Double> storedValues = forecastDataRepository
                .findByCobAndProviderAndAsset(LocalDate.of(2025, 3, 25), PROVIDER, asset)
                .stream()
                .sorted(Comparator.comparing(ForecastData::getForecastTimeStamp))
                .map(ForecastData::getPowerMw)
                .toList();

        assertThat(storedValues).containsExactly(13.24, null, null, null, 14.0);
    }
}
