package com.tmswms.iot.infrastructure;

import com.tmswms.iot.domain.TemperatureTelemetry;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface TemperatureTelemetryRepository extends JpaRepository<TemperatureTelemetry, Long> {
    Optional<TemperatureTelemetry> findByDeviceIdAndMessageId(String deviceId, String messageId);

    @Query("SELECT t FROM TemperatureTelemetry t " +
           "WHERE (:deviceId IS NULL OR t.deviceId = :deviceId) " +
           "AND (:fromTime IS NULL OR t.recordedAt >= :fromTime) " +
           "AND (:toTime IS NULL OR t.recordedAt <= :toTime)")
    Page<TemperatureTelemetry> search(
            @Param("deviceId") String deviceId,
            @Param("fromTime") Instant fromTime,
            @Param("toTime") Instant toTime,
            Pageable pageable
    );

    @Query("SELECT t FROM TemperatureTelemetry t WHERE t.id IN (" +
           "SELECT MAX(t2.id) FROM TemperatureTelemetry t2 GROUP BY t2.deviceId) ORDER BY t.deviceId ASC")
    List<TemperatureTelemetry> findLatestPerDevice();
}
