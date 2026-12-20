package com.tmswms.fleet.api;

import com.tmswms.fleet.domain.Driver;
import com.tmswms.fleet.domain.FleetEnums.*;
import com.tmswms.fleet.domain.Vehicle;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public final class FleetDtos {
    private FleetDtos() {}

    public record CreateVehicleRequest(
            @NotBlank @Size(max = 30) String plateNumber,
            @NotNull VehicleType vehicleType,
            @Size(max = 60) String brand,
            @Size(max = 60) String model,
            @DecimalMin("0.0") BigDecimal capacityKg,
            @DecimalMin("0.0") BigDecimal capacityM3
    ) {}

    public record UpdateVehicleStatusRequest(@NotNull VehicleStatus status) {}

    public record VehicleResponse(
            Long id, String plateNumber, VehicleType vehicleType, String brand, String model,
            BigDecimal capacityKg, BigDecimal capacityM3, VehicleStatus status, boolean active
    ) {
        public static VehicleResponse from(Vehicle v) {
            return new VehicleResponse(v.getId(), v.getPlateNumber(), v.getVehicleType(),
                    v.getBrand(), v.getModel(), v.getCapacityKg(), v.getCapacityM3(), v.getStatus(), v.isActive());
        }
    }

    public record CreateDriverRequest(
            @NotBlank @Size(max = 40) String driverCode,
            Long userId,
            @NotBlank @Size(max = 120) String fullName,
            @NotBlank @Size(max = 30) String phone,
            @NotBlank @Size(max = 60) String licenseNumber,
            @NotBlank @Size(max = 20) String licenseClass,
            LocalDate licenseExpiry
    ) {}

    public record UpdateDriverStatusRequest(@NotNull DriverStatus status) {}

    public record DriverResponse(
            Long id, String driverCode, Long userId, String fullName, String phone,
            String licenseNumber, String licenseClass, LocalDate licenseExpiry, DriverStatus status, boolean active
    ) {
        public static DriverResponse from(Driver d) {
            return new DriverResponse(d.getId(), d.getDriverCode(),
                    d.getUser() != null ? d.getUser().getId() : null,
                    d.getFullName(), d.getPhone(), d.getLicenseNumber(), d.getLicenseClass(),
                    d.getLicenseExpiry(), d.getStatus(), d.isActive());
        }
    }
}
