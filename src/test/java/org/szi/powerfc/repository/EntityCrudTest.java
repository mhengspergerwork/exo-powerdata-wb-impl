package org.szi.powerfc.repository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;
import org.szi.powerfc.entity.Asset;
import org.szi.powerfc.entity.ForecastData;

import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
public class EntityCrudTest {

    @Autowired
    private AssetRepository assetRepository;
    
    @Autowired
    private ForecastDataRepository forecastDataRepository;

    @Test
    public void testAssetCrudOperations() {
        Asset asset = new Asset("Isola");
        
        Asset saved = assetRepository.save(asset);
        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getName()).isEqualTo("Isola");
        
        Optional<Asset> found = assetRepository.findByName("Isola");
        assertThat(found).isPresent();
        assertThat(found.get().getName()).isEqualTo("Isola");
        
        assetRepository.delete(saved);
        Optional<Asset> deleted = assetRepository.findById(saved.getId());
        assertThat(deleted).isEmpty();
    }


    @Test
    public void testForecastDataCrudOperations() {
        Asset asset = new Asset("Zermatt");
        Asset savedAsset = assetRepository.save(asset);
        
        LocalDate cob = LocalDate.of(2025, 3, 25);
        String provider = "provider-B";
        ZonedDateTime timestamp = ZonedDateTime.parse("2025-03-27T10:00:00Z");
        Double powerMw = 245.8;
        
        ForecastData data = new ForecastData(cob, provider, savedAsset, timestamp, powerMw);
        ForecastData saved = forecastDataRepository.save(data);
        
        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getCob()).isEqualTo(cob);
        assertThat(saved.getProvider()).isEqualTo(provider);
        assertThat(saved.getAsset().getName()).isEqualTo("Zermatt");
        assertThat(saved.getForecastTimeStamp()).isEqualTo(timestamp);
        assertThat(saved.getPowerMw()).isEqualTo(powerMw);
        
        var found = forecastDataRepository.findByCobAndProviderAndAsset(cob, provider, savedAsset);
        assertThat(found).hasSize(1);
        assertThat(found.get(0).getPowerMw()).isEqualTo(powerMw);
        
        forecastDataRepository.delete(saved);
        Optional<ForecastData> deleted = forecastDataRepository.findById(saved.getId());
        assertThat(deleted).isEmpty();
    }

    @Test
    public void testForecastDataWithNullPowerMw() {
        Asset asset = new Asset("Sion");
        Asset savedAsset = assetRepository.save(asset);
        
        LocalDate cob = LocalDate.of(2025, 3, 25);
        String provider = "provider-A";
        ZonedDateTime timestamp = ZonedDateTime.parse("2025-03-27T11:00:00Z");
        ForecastData data = new ForecastData(cob, provider, savedAsset, timestamp, null);
        ForecastData saved = forecastDataRepository.save(data);
        
        assertThat(saved.getPowerMw()).isNull();
        
        var found = forecastDataRepository.findByCobAndProviderAndAsset(cob, provider, savedAsset);
        assertThat(found).hasSize(1);
        assertThat(found.get(0).getPowerMw()).isNull();
    }
}