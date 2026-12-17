package org.szi.powerfc.dto;

import java.time.ZonedDateTime;
import java.util.Optional;

public class ForecastDataPoint {
    private ZonedDateTime datetime;
    private Double powerMw;
    private DataQuality dataQuality;
    
    public ForecastDataPoint() {}
    
    public ForecastDataPoint(ZonedDateTime datetime, Double powerMw, DataQuality dataQuality) {
        this.datetime = datetime;
        this.powerMw = powerMw;
        this.dataQuality = dataQuality;
    }



    public ZonedDateTime getDatetime() {
        return datetime;
    }
    
    public void setDatetime(ZonedDateTime datetime) {
        this.datetime = datetime;
    }
    
    public Double getPowerMw() {
        return powerMw;
    }
    
    public void setPowerMw(Double powerMw) {
        this.powerMw = powerMw;
    }
    
    public DataQuality getDataQuality() {
        return dataQuality;
    }
    
    public void setDataQuality(DataQuality dataQuality) {
        this.dataQuality = dataQuality;
    }

    public String toString() {
        return getDatetime() + " " + getPowerMw() + " " + getDataQuality();
    }
}