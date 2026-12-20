package com.tmswms.iot.infrastructure;

import com.tmswms.iot.domain.IotDevice;
import com.tmswms.iot.domain.IotEnums.DeviceStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface IotDeviceRepository extends JpaRepository<IotDevice, Long> {
    Optional<IotDevice> findByDeviceId(String deviceId);
    boolean existsByDeviceId(String deviceId);
    long countByStatus(DeviceStatus status);
}
