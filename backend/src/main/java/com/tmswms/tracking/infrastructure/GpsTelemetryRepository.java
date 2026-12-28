package com.tmswms.tracking.infrastructure;

import com.tmswms.tracking.domain.GpsTelemetry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface GpsTelemetryRepository extends JpaRepository<GpsTelemetry, Long> {
    java.util.Optional<GpsTelemetry> findFirstByDeviceIdAndIdLessThanOrderByIdDesc(String deviceId, Long id);
    Optional<GpsTelemetry> findByDeviceIdAndMessageId(String deviceId, String messageId);
    List<GpsTelemetry> findByTripIdOrderByRecordedAtAsc(Long tripId);
    List<GpsTelemetry> findByVehicleIdAndRecordedAtBetweenOrderByRecordedAtAsc(Long vehicleId, Instant from, Instant to);
    Optional<GpsTelemetry> findFirstByVehicleIdOrderByRecordedAtDesc(Long vehicleId);

    @Query("SELECT g FROM GpsTelemetry g WHERE g.id IN (" +
           "SELECT MAX(g2.id) FROM GpsTelemetry g2 WHERE g2.vehicle IS NOT NULL GROUP BY g2.vehicle.id)")
    List<GpsTelemetry> findLatestPerVehicle();

    @Query("SELECT g FROM GpsTelemetry g WHERE g.deviceId = :deviceId ORDER BY g.recordedAt DESC LIMIT 1")
    Optional<GpsTelemetry> findLatestByDevice(@Param("deviceId") String deviceId);
}
