package org.szi.powerfc.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.szi.powerfc.entity.ForecastData;
import org.szi.powerfc.entity.Asset;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface ForecastDataRepository extends JpaRepository<ForecastData, Long> {
    
    @Query("SELECT fd FROM ForecastData fd WHERE fd.cob = :eod AND fd.asset = :asset " +
           "AND fd.forecastTimeStamp >= :startTime AND fd.forecastTimeStamp < :endTime " +
           "ORDER BY fd.forecastTimeStamp")
    List<ForecastData> findByAssetAndTimeRange(
        @Param("cob") LocalDate cob,
        @Param("asset") Asset asset,
        @Param("startTime") ZonedDateTime startTime,
        @Param("endTime") ZonedDateTime endTime
    );
    
    @Query("SELECT fd FROM ForecastData fd WHERE fd.cob = :cob AND fd.provider = :provider " +
           "AND fd.asset = :asset AND fd.forecastTimeStamp >= :startTime AND fd.forecastTimeStamp < :endTime " +
           "ORDER BY fd.forecastTimeStamp")
    List<ForecastData> findByProviderAssetAndTimeRange(
        @Param("cob") LocalDate cob,
        @Param("provider") String provider,
        @Param("asset") Asset asset,
        @Param("startTime") ZonedDateTime startTime,
        @Param("endTime") ZonedDateTime endTime
    );
    
    @Query("SELECT fd FROM ForecastData fd WHERE fd.cob = :cob AND fd.provider = :provider " +
           "AND fd.asset = :asset AND fd.forecastTimeStamp < :before AND fd.powerMw IS NOT NULL " +
           "ORDER BY fd.forecastTimeStamp DESC LIMIT 1")
    Optional<ForecastData> findLatestNonNullBefore(
        @Param("cob") LocalDate cob,
        @Param("provider") String provider,
        @Param("asset") Asset asset,
        @Param("before") ZonedDateTime before
    );

    List<ForecastData> findByCobAndProviderAndAsset(LocalDate eod, String provider, Asset asset);
}