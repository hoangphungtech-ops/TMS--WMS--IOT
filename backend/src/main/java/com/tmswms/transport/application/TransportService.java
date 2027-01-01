package com.tmswms.transport.application;

import com.tmswms.common.api.PageResponse;
import com.tmswms.common.event.AuditEvent;
import com.tmswms.common.exception.ApiException;
import com.tmswms.common.util.CodeGenerator;
import com.tmswms.common.util.SecurityUtils;
import com.tmswms.fleet.application.FleetService;
import com.tmswms.fleet.domain.Driver;
import com.tmswms.fleet.domain.FleetEnums.DriverStatus;
import com.tmswms.fleet.domain.FleetEnums.VehicleStatus;
import com.tmswms.fleet.domain.Vehicle;
import com.tmswms.identity.application.IdentityService;
import com.tmswms.inventory.application.WarehouseOrderService;
import com.tmswms.transport.api.TransportDtos.*;
import com.tmswms.transport.domain.DeliveryProof;
import com.tmswms.transport.domain.Shipment;
import com.tmswms.transport.domain.TransportEnums.*;
import com.tmswms.transport.domain.Trip;
import com.tmswms.transport.domain.TripStop;
import com.tmswms.transport.infrastructure.DeliveryProofRepository;
import com.tmswms.transport.infrastructure.ShipmentRepository;
import com.tmswms.transport.infrastructure.TripRepository;
import com.tmswms.transport.infrastructure.TripStopRepository;
import com.tmswms.warehouse.application.WarehouseService;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
public class TransportService {

    private final ShipmentRepository shipmentRepository;
    private final TripRepository tripRepository;
    private final TripStopRepository tripStopRepository;
    private final DeliveryProofRepository podRepository;
    private final FleetService fleetService;
    private final WarehouseService warehouseService;
    private final WarehouseOrderService orderService;
    private final IdentityService identityService;
    private final ApplicationEventPublisher events;

    public TransportService(
            ShipmentRepository shipmentRepository,
            TripRepository tripRepository,
            TripStopRepository tripStopRepository,
            DeliveryProofRepository podRepository,
            FleetService fleetService,
            WarehouseService warehouseService,
            WarehouseOrderService orderService,
            IdentityService identityService,
            ApplicationEventPublisher events
    ) {
        this.shipmentRepository = shipmentRepository;
        this.tripRepository = tripRepository;
        this.tripStopRepository = tripStopRepository;
        this.podRepository = podRepository;
        this.fleetService = fleetService;
        this.warehouseService = warehouseService;
        this.orderService = orderService;
        this.identityService = identityService;
        this.events = events;
    }

    // ---- Shipments ----
    @Transactional(readOnly = true)
    public PageResponse<ShipmentResponse> listShipments(ShipmentStatus status, Pageable pageable) {
        var page = status != null ? shipmentRepository.findByStatus(status, pageable) : shipmentRepository.findAll(pageable);
        return PageResponse.from(page.map(ShipmentResponse::from));
    }

    @Transactional(readOnly = true)
    public ShipmentResponse getShipment(Long id) {
        return ShipmentResponse.from(findShipmentEntity(id));
    }

    @Transactional
    public ShipmentResponse createShipment(CreateShipmentRequest req) {
        Shipment s = new Shipment();
        s.setShipmentCode(CodeGenerator.generate("SHP"));
        if (req.warehouseOrderId() != null) {
            s.setWarehouseOrder(orderService.findOrderEntity(req.warehouseOrderId()));
        }
        if (req.originWarehouseId() != null) {
            s.setOriginWarehouse(warehouseService.findWarehouseEntity(req.originWarehouseId()));
        }
        s.setOriginAddress(req.originAddress().trim());
        s.setDestinationName(req.destinationName().trim());
        s.setDestinationAddress(req.destinationAddress().trim());
        s.setDestinationLat(req.destinationLat());
        s.setDestinationLng(req.destinationLng());
        s.setCargoWeightKg(req.cargoWeightKg() != null ? req.cargoWeightKg() : BigDecimal.ZERO);
        s.setCargoVolumeM3(req.cargoVolumeM3() != null ? req.cargoVolumeM3() : BigDecimal.ZERO);
        s.setPriority(req.priority() != null ? req.priority() : Priority.NORMAL);
        s.setStatus(ShipmentStatus.CREATED);
        s.setRequestedDeliveryAt(req.requestedDeliveryAt());
        s.setNotes(req.notes());
        Shipment saved = shipmentRepository.save(s);
        events.publishEvent(AuditEvent.of("transport", "CREATE_SHIPMENT", "Shipment",
                String.valueOf(saved.getId()), "{\"code\":\"" + saved.getShipmentCode() + "\"}"));
        return ShipmentResponse.from(saved);
    }

    @Transactional
    public ShipmentResponse updateShipmentStatus(Long id, ShipmentStatus status, String notes) {
        Shipment s = findShipmentEntity(id);
        if (status != s.getStatus() && !canMove(s.getStatus(), status)) {
            throw com.tmswms.common.exception.ApiException.conflict(
                    "Invalid shipment status change: " + s.getStatus() + " -> " + status);
        }
        s.setStatus(status);
        if (notes != null) s.setNotes(notes);
        if (status == ShipmentStatus.DELIVERED && s.getDeliveredAt() == null) {
            s.setDeliveredAt(Instant.now());
        }
        return ShipmentResponse.from(shipmentRepository.save(s));
    }

    private static boolean canMove(ShipmentStatus from, ShipmentStatus to) {
        return switch (from) {
            case CREATED -> to == ShipmentStatus.PLANNED || to == ShipmentStatus.CANCELLED;
            case PLANNED -> to == ShipmentStatus.ASSIGNED || to == ShipmentStatus.CANCELLED;
            case ASSIGNED -> to == ShipmentStatus.PICKED_UP || to == ShipmentStatus.CANCELLED;
            case PICKED_UP -> to == ShipmentStatus.IN_TRANSIT || to == ShipmentStatus.FAILED;
            case IN_TRANSIT -> to == ShipmentStatus.DELIVERED || to == ShipmentStatus.FAILED;
            case FAILED -> to == ShipmentStatus.PLANNED || to == ShipmentStatus.CANCELLED;
            case DELIVERED, CANCELLED -> false;
        };
    }

    // ---- POD ----
    @Transactional
    public PodResponse recordPod(Long shipmentId, CreatePodRequest req) {
        Shipment s = findShipmentEntity(shipmentId);
        if (podRepository.findByShipmentId(shipmentId).isPresent()) {
            throw ApiException.conflict("Proof of delivery already exists for shipment: " + s.getShipmentCode());
        }
        if (s.getStatus() != ShipmentStatus.PICKED_UP && s.getStatus() != ShipmentStatus.IN_TRANSIT
                && s.getStatus() != ShipmentStatus.DELIVERED) {
            throw com.tmswms.common.exception.ApiException.conflict(
                    "Proof of delivery not allowed in status " + s.getStatus());
        }
        DeliveryProof pod = new DeliveryProof();
        pod.setShipment(s);
        if (req.tripId() != null) {
            pod.setTrip(findTripEntity(req.tripId()));
        }
        pod.setRecipientName(req.recipientName().trim());
        pod.setRecipientPhone(req.recipientPhone());
        pod.setSignatureRef(req.signatureRef());
        pod.setPhotoRef(req.photoRef());
        pod.setNotes(req.notes());
        Instant deliveredAt = req.deliveredAt() != null ? req.deliveredAt() : Instant.now();
        pod.setDeliveredAt(deliveredAt);
        SecurityUtils.currentUsername().ifPresent(u -> {
            try { pod.setRecordedBy(identityService.findUserByUsername(u)); } catch (Exception ignored) {}
        });
        DeliveryProof saved = podRepository.save(pod);

        s.setStatus(ShipmentStatus.DELIVERED);
        s.setDeliveredAt(deliveredAt);
        shipmentRepository.save(s);
        events.publishEvent(AuditEvent.of("transport", "RECORD_POD", "DeliveryProof",
                String.valueOf(saved.getId()), "{\"shipment\":\"" + s.getShipmentCode() + "\"}"));
        return PodResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public PodResponse getPod(Long shipmentId) {
        return podRepository.findByShipmentId(shipmentId)
                .map(PodResponse::from)
                .orElseThrow(() -> ApiException.notFound("Proof of delivery not found for shipment: " + shipmentId));
    }

    // ---- Trips ----
    @Transactional(readOnly = true)
    public PageResponse<TripResponse> listTrips(TripStatus status, Pageable pageable) {
        var page = status != null ? tripRepository.findByStatus(status, pageable) : tripRepository.findAll(pageable);
        return PageResponse.from(page.map(TripResponse::from));
    }

    @Transactional(readOnly = true)
    public TripResponse getTrip(Long id) {
        return TripResponse.from(findTripEntity(id));
    }

    @Transactional
    public TripResponse createTrip(CreateTripRequest req) {
        Trip t = new Trip();
        t.setTripCode(CodeGenerator.generate("TRP"));
        t.setStatus(TripStatus.PLANNED);
        t.setPlannedDepartureAt(req.plannedDepartureAt());
        t.setPlannedArrivalAt(req.plannedArrivalAt());
        t.setTotalDistanceKm(req.totalDistanceKm());
        t.setRoutePolyline(req.routePolyline());
        t.setNotes(req.notes());
        if (req.vehicleId() != null) {
            Vehicle v = fleetService.findVehicleEntity(req.vehicleId());
            t.setVehicle(v);
            fleetService.setVehicleStatusInternal(v, VehicleStatus.ASSIGNED);
        }
        if (req.driverId() != null) {
            Driver d = fleetService.findDriverEntity(req.driverId());
            t.setDriver(d);
            fleetService.setDriverStatusInternal(d, DriverStatus.ON_TRIP);
        }
        Trip saved = tripRepository.save(t);
        events.publishEvent(AuditEvent.of("transport", "CREATE_TRIP", "Trip",
                String.valueOf(saved.getId()), "{\"code\":\"" + saved.getTripCode() + "\"}"));
        return TripResponse.from(saved);
    }

    @Transactional
    public TripResponse assignTrip(Long tripId, AssignTripRequest req) {
        Trip t = findTripEntity(tripId);
        if (t.getStatus() == TripStatus.COMPLETED || t.getStatus() == TripStatus.CANCELLED) {
            throw ApiException.conflict("Cannot assign vehicle/driver to a closed trip");
        }
        Vehicle v = fleetService.findVehicleEntity(req.vehicleId());
        Driver d = fleetService.findDriverEntity(req.driverId());
        t.setVehicle(v);
        t.setDriver(d);
        fleetService.setVehicleStatusInternal(v, VehicleStatus.ASSIGNED);
        fleetService.setDriverStatusInternal(d, DriverStatus.ON_TRIP);
        for (TripStop stop : t.getStops()) {
            Shipment s = stop.getShipment();
            if (s.getStatus() == ShipmentStatus.CREATED || s.getStatus() == ShipmentStatus.PLANNED) {
                s.setStatus(ShipmentStatus.ASSIGNED);
                shipmentRepository.save(s);
            }
        }
        return TripResponse.from(tripRepository.save(t));
    }

    @Transactional
    public TripResponse addStop(Long tripId, AddTripStopRequest req) {
        Trip t = findTripEntity(tripId);
        Shipment s = findShipmentEntity(req.shipmentId());
        TripStop stop = new TripStop();
        stop.setTrip(t);
        stop.setShipment(s);
        stop.setStopSequence(req.stopSequence() > 0 ? req.stopSequence() : t.getStops().size() + 1);
        stop.setStopType(req.stopType());
        stop.setAddress(req.address().trim());
        stop.setLatitude(req.latitude());
        stop.setLongitude(req.longitude());
        stop.setPlannedAt(req.plannedAt());
        stop.setStatus(StopStatus.PENDING);
        t.getStops().add(stop);
        if (s.getStatus() == ShipmentStatus.CREATED) {
            s.setStatus(t.getVehicle() != null ? ShipmentStatus.ASSIGNED : ShipmentStatus.PLANNED);
            shipmentRepository.save(s);
        }
        return TripResponse.from(tripRepository.save(t));
    }

    @Transactional
    public TripResponse dispatchTrip(Long tripId) {
        Trip t = findTripEntity(tripId);
        if (t.getVehicle() == null || t.getDriver() == null) {
            throw ApiException.conflict("Trip must have both vehicle and driver assigned before dispatch");
        }
        if (t.getStatus() != TripStatus.PLANNED) {
            throw ApiException.conflict("Only PLANNED trips can be dispatched");
        }
        t.setStatus(TripStatus.DISPATCHED);
        fleetService.setVehicleStatusInternal(t.getVehicle(), VehicleStatus.ASSIGNED);
        return TripResponse.from(tripRepository.save(t));
    }

    @Transactional
    public TripResponse startTrip(Long tripId) {
        Trip t = findTripEntity(tripId);
        if (t.getStatus() != TripStatus.PLANNED && t.getStatus() != TripStatus.DISPATCHED) {
            throw ApiException.conflict("Trip cannot be started from status: " + t.getStatus());
        }
        if (t.getVehicle() == null || t.getDriver() == null) {
            throw ApiException.conflict("Trip must have vehicle and driver assigned");
        }
        t.setStatus(TripStatus.IN_TRANSIT);
        t.setActualDepartureAt(Instant.now());
        fleetService.setVehicleStatusInternal(t.getVehicle(), VehicleStatus.IN_TRANSIT);
        fleetService.setDriverStatusInternal(t.getDriver(), DriverStatus.ON_TRIP);
        for (TripStop stop : t.getStops()) {
            Shipment s = stop.getShipment();
            if (s.getStatus() != ShipmentStatus.DELIVERED && s.getStatus() != ShipmentStatus.CANCELLED) {
                s.setStatus(ShipmentStatus.IN_TRANSIT);
                shipmentRepository.save(s);
            }
        }
        return TripResponse.from(tripRepository.save(t));
    }

    @Transactional
    public TripResponse completeTrip(Long tripId) {
        Trip t = findTripEntity(tripId);
        if (t.getStatus() != TripStatus.IN_TRANSIT && t.getStatus() != TripStatus.DISPATCHED) {
            throw ApiException.conflict("Trip cannot be completed from status: " + t.getStatus());
        }
        t.setStatus(TripStatus.COMPLETED);
        t.setActualArrivalAt(Instant.now());
        if (t.getVehicle() != null) {
            fleetService.setVehicleStatusInternal(t.getVehicle(), VehicleStatus.AVAILABLE);
        }
        if (t.getDriver() != null) {
            fleetService.setDriverStatusInternal(t.getDriver(), DriverStatus.AVAILABLE);
        }
        return TripResponse.from(tripRepository.save(t));
    }

    @Transactional
    public TripResponse cancelTrip(Long tripId) {
        Trip t = findTripEntity(tripId);
        if (t.getStatus() == TripStatus.COMPLETED) {
            throw ApiException.conflict("Cannot cancel a completed trip");
        }
        t.setStatus(TripStatus.CANCELLED);
        if (t.getVehicle() != null) fleetService.setVehicleStatusInternal(t.getVehicle(), VehicleStatus.AVAILABLE);
        if (t.getDriver() != null) fleetService.setDriverStatusInternal(t.getDriver(), DriverStatus.AVAILABLE);
        return TripResponse.from(tripRepository.save(t));
    }

    @Transactional
    public TripStopResponse updateStopStatus(Long stopId, StopStatus status) {
        TripStop stop = tripStopRepository.findById(stopId)
                .orElseThrow(() -> ApiException.notFound("Trip stop not found: " + stopId));
        stop.setStatus(status);
        if (status == StopStatus.ARRIVED && stop.getArrivedAt() == null) {
            stop.setArrivedAt(Instant.now());
        }
        if (status == StopStatus.COMPLETED) {
            stop.setCompletedAt(Instant.now());
            if (stop.getStopType() == StopType.PICKUP) {
                stop.getShipment().setStatus(ShipmentStatus.PICKED_UP);
                shipmentRepository.save(stop.getShipment());
            } else if (stop.getStopType() == StopType.DROPOFF) {
                stop.getShipment().setStatus(ShipmentStatus.DELIVERED);
                stop.getShipment().setDeliveredAt(Instant.now());
                shipmentRepository.save(stop.getShipment());
            }
        }
        return TripStopResponse.from(tripStopRepository.save(stop));
    }

    @Transactional(readOnly = true)
    public Shipment findShipmentEntity(Long id) {
        return shipmentRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Shipment not found: " + id));
    }

    @Transactional(readOnly = true)
    public Trip findTripEntity(Long id) {
        return tripRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Trip not found: " + id));
    }

    @Transactional(readOnly = true)
    public Optional<Trip> findActiveTripForVehicle(Long vehicleId) {
        return tripRepository.findFirstByVehicleIdAndStatusInOrderByIdDesc(
                vehicleId, List.of(TripStatus.DISPATCHED, TripStatus.IN_TRANSIT));
    }

    @Transactional(readOnly = true)
    public long countActiveShipments() {
        return shipmentRepository.countByStatusIn(List.of(
                ShipmentStatus.CREATED, ShipmentStatus.PLANNED, ShipmentStatus.ASSIGNED,
                ShipmentStatus.PICKED_UP, ShipmentStatus.IN_TRANSIT));
    }

    @Transactional(readOnly = true)
    public long countDeliveredShipments() {
        return shipmentRepository.countByStatus(ShipmentStatus.DELIVERED);
    }

    @Transactional(readOnly = true)
    public long countActiveTrips() {
        return tripRepository.countByStatusIn(List.of(TripStatus.PLANNED, TripStatus.DISPATCHED, TripStatus.IN_TRANSIT));
    }
}
