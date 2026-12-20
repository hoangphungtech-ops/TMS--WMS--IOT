package com.tmswms.fleet.application;

import com.tmswms.common.event.AuditEvent;
import com.tmswms.common.exception.ApiException;
import com.tmswms.fleet.api.FleetDtos.*;
import com.tmswms.fleet.domain.Driver;
import com.tmswms.fleet.domain.FleetEnums.DriverStatus;
import com.tmswms.fleet.domain.FleetEnums.VehicleStatus;
import com.tmswms.fleet.domain.Vehicle;
import com.tmswms.fleet.infrastructure.DriverRepository;
import com.tmswms.fleet.infrastructure.VehicleRepository;
import com.tmswms.identity.application.IdentityService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Service
public class FleetService {

    private final VehicleRepository vehicleRepository;
    private final DriverRepository driverRepository;
    private final IdentityService identityService;
    private final ApplicationEventPublisher events;

    public FleetService(
            VehicleRepository vehicleRepository,
            DriverRepository driverRepository,
            IdentityService identityService,
            ApplicationEventPublisher events
    ) {
        this.vehicleRepository = vehicleRepository;
        this.driverRepository = driverRepository;
        this.identityService = identityService;
        this.events = events;
    }

    @Transactional(readOnly = true)
    public List<VehicleResponse> listVehicles() {
        return vehicleRepository.findAll().stream().map(VehicleResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public VehicleResponse getVehicle(Long id) {
        return VehicleResponse.from(findVehicleEntity(id));
    }

    @Transactional
    public VehicleResponse createVehicle(CreateVehicleRequest req) {
        String plate = req.plateNumber().trim().toUpperCase();
        if (vehicleRepository.existsByPlateNumber(plate)) {
            throw ApiException.conflict("Vehicle plate already exists: " + plate);
        }
        Vehicle v = new Vehicle();
        v.setPlateNumber(plate);
        v.setVehicleType(req.vehicleType());
        v.setBrand(req.brand());
        v.setModel(req.model());
        v.setCapacityKg(req.capacityKg() != null ? req.capacityKg() : BigDecimal.ZERO);
        v.setCapacityM3(req.capacityM3() != null ? req.capacityM3() : BigDecimal.ZERO);
        Vehicle saved = vehicleRepository.save(v);
        events.publishEvent(AuditEvent.of("fleet", "CREATE_VEHICLE", "Vehicle",
                String.valueOf(saved.getId()), "{\"plate\":\"" + plate + "\"}"));
        return VehicleResponse.from(saved);
    }

    @Transactional
    public VehicleResponse updateVehicleStatus(Long id, VehicleStatus status) {
        Vehicle v = findVehicleEntity(id);
        v.setStatus(status);
        return VehicleResponse.from(vehicleRepository.save(v));
    }

    @Transactional(readOnly = true)
    public List<DriverResponse> listDrivers() {
        return driverRepository.findAll().stream().map(DriverResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public DriverResponse getDriver(Long id) {
        return DriverResponse.from(findDriverEntity(id));
    }

    @Transactional
    public DriverResponse createDriver(CreateDriverRequest req) {
        String code = req.driverCode().trim().toUpperCase();
        if (driverRepository.existsByDriverCode(code)) {
            throw ApiException.conflict("Driver code already exists: " + code);
        }
        String license = req.licenseNumber().trim().toUpperCase();
        if (driverRepository.existsByLicenseNumber(license)) {
            throw ApiException.conflict("License number already exists: " + license);
        }
        Driver d = new Driver();
        d.setDriverCode(code);
        if (req.userId() != null) {
            d.setUser(identityService.findUserEntity(req.userId()));
        }
        d.setFullName(req.fullName().trim());
        d.setPhone(req.phone().trim());
        d.setLicenseNumber(license);
        d.setLicenseClass(req.licenseClass().trim().toUpperCase());
        d.setLicenseExpiry(req.licenseExpiry());
        Driver saved = driverRepository.save(d);
        events.publishEvent(AuditEvent.of("fleet", "CREATE_DRIVER", "Driver",
                String.valueOf(saved.getId()), "{\"driverCode\":\"" + code + "\"}"));
        return DriverResponse.from(saved);
    }

    @Transactional
    public DriverResponse updateDriverStatus(Long id, DriverStatus status) {
        Driver d = findDriverEntity(id);
        d.setStatus(status);
        return DriverResponse.from(driverRepository.save(d));
    }

    @Transactional(readOnly = true)
    public Vehicle findVehicleEntity(Long id) {
        return vehicleRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Vehicle not found: " + id));
    }

    @Transactional(readOnly = true)
    public Optional<Vehicle> findVehicleByPlate(String plate) {
        return vehicleRepository.findByPlateNumber(plate.trim().toUpperCase());
    }

    @Transactional(readOnly = true)
    public Driver findDriverEntity(Long id) {
        return driverRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Driver not found: " + id));
    }

    @Transactional
    public void setVehicleStatusInternal(Vehicle v, VehicleStatus status) {
        v.setStatus(status);
        vehicleRepository.save(v);
    }

    @Transactional
    public void setDriverStatusInternal(Driver d, DriverStatus status) {
        d.setStatus(status);
        driverRepository.save(d);
    }

    @Transactional(readOnly = true)
    public long countVehicles() { return vehicleRepository.count(); }

    @Transactional(readOnly = true)
    public long countVehiclesByStatus(VehicleStatus status) { return vehicleRepository.countByStatus(status); }

    @Transactional(readOnly = true)
    public long countDrivers() { return driverRepository.count(); }
}
