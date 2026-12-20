package com.tmswms.fleet.infrastructure;

import com.tmswms.fleet.domain.Driver;
import com.tmswms.fleet.domain.FleetEnums.DriverStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DriverRepository extends JpaRepository<Driver, Long> {
    Optional<Driver> findByDriverCode(String driverCode);
    Optional<Driver> findByUserId(Long userId);
    boolean existsByDriverCode(String driverCode);
    boolean existsByLicenseNumber(String licenseNumber);
    long countByStatus(DriverStatus status);
}
