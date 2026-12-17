package org.szi.powerfc.entity;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.ZonedDateTime;

@Entity
@Table(name = "forecast_data",
        indexes = {
                @Index(name = "idx_cob_asset_datetime", columnList = "forecast_cob_version,asset_id,forecast_ts"),
                @Index(name = "idx_cob_provider", columnList = "forecast_cob_version,provider")
        })
public class ForecastData {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(name = "forecast_cob_version", nullable = false)
    private LocalDate cob;
    
    @Column(name = "provider", nullable = false, length = 20)
    private String provider;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "asset_id", nullable = false)
    private Asset asset;
    
    @Column(name = "forecast_ts", nullable = false)
    private ZonedDateTime forecastTimeStamp;
    
    @Column(name = "power_mw")
    private Double powerMw;
    
    public ForecastData() {}
    
    public ForecastData(LocalDate cob, String provider, Asset asset, ZonedDateTime forecastTimeStamp, Double powerMw) {
        this.cob = cob;
        this.provider = provider;
        this.asset = asset;
        this.forecastTimeStamp = forecastTimeStamp;
        this.powerMw = powerMw;
    }
    
    public Long getId() {
        return id;
    }
    
    public void setId(Long id) {
        this.id = id;
    }
    
    public LocalDate getCob() {
        return cob;
    }
    
    public void seCob(LocalDate cob) {
        this.cob = cob;
    }
    
    public String getProvider() {
        return provider;
    }
    
    public void setProvider(String provider) {
        this.provider = provider;
    }
    
    public Asset getAsset() {
        return asset;
    }
    
    public void setAsset(Asset asset) {
        this.asset = asset;
    }
    
    public ZonedDateTime getForecastTimeStamp() {
        return forecastTimeStamp;
    }
    
    public void setForecastTimeStamp(ZonedDateTime forecastTimeStamp) {
        this.forecastTimeStamp = forecastTimeStamp;
    }
    
    public Double getPowerMw() {
        return powerMw;
    }
    
    public void setPowerMw(Double powerMw) {
        this.powerMw = powerMw;
    }
}