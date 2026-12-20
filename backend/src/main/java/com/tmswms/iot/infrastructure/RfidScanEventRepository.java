package com.tmswms.iot.infrastructure;

import com.tmswms.iot.domain.RfidScanEvent;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RfidScanEventRepository extends JpaRepository<RfidScanEvent, Long> {
    Optional<RfidScanEvent> findByDeviceIdAndMessageId(String deviceId, String messageId);
    Page<RfidScanEvent> findByRfidTag(String rfidTag, Pageable pageable);
}
