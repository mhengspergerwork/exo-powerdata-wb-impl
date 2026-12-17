package org.szi.powerfc.dto;

import java.util.List;

public class RetrievalForecastResponse {
    private String asset;
    private String cob;
    private String provider;
    private List<ForecastDataPoint> data;
    
    public RetrievalForecastResponse() {}
    
    public RetrievalForecastResponse(String asset, String cob, String provider, List<ForecastDataPoint> data) {
        this.asset = asset;
        this.cob = cob;
        this.provider = provider;
        this.data = data;
    }
    
    public String getAsset() {
        return asset;
    }
    
    public void setAsset(String asset) {
        this.asset = asset;
    }
    
    public String getCob() {
        return cob;
    }
    
    public void setCob(String cob) {
        this.cob = cob;
    }
    
    public String getProvider() {
        return provider;
    }
    
    public void setProvider(String provider) {
        this.provider = provider;
    }
    
    public List<ForecastDataPoint> getData() {
        return data;
    }
    
    public void setData(List<ForecastDataPoint> data) {
        this.data = data;
    }
}