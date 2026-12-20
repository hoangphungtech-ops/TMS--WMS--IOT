package com.tmswms.fleet.infrastructure;

import com.tmswms.fleet.domain.FleetEnums.VehicleStatus;
import com.tmswms.fleet.domain.Vehicle;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface VehicleRepository extends JpaRepository<Vehicle, Long> {
    Optional<Vehicle> findByPlateNumber(String plateNumber);
    boolean existsByPlateNumber(String plateNumber);
    long countByStatus(VehicleStatus status);
}
