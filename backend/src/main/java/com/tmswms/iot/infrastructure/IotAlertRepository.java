package com.tmswms.iot.infrastructure;

import com.tmswms.iot.domain.IotAlert;
import com.tmswms.iot.domain.IotEnums.AlertType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;

public interface IotAlertRepository extends JpaRepository<IotAlert, Long> {
    Page<IotAlert> findByAcknowledged(boolean acknowledged, Pageable pageable);
    long countByAcknowledgedFalseAndResolvedAtIsNull();
    boolean existsByDeviceIdAndAlertTypeAndResolvedAtIsNullAndCreatedAtAfter(
            String deviceId, AlertType alertType, Instant after);
}
