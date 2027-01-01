package com.tmswms;

import com.tmswms.fleet.api.FleetDtos.*;
import com.tmswms.fleet.application.FleetService;
import com.tmswms.fleet.domain.FleetEnums.DriverStatus;
import com.tmswms.fleet.domain.FleetEnums.VehicleStatus;
import com.tmswms.fleet.domain.FleetEnums.VehicleType;
import com.tmswms.inventory.api.InventoryDtos.CreateProductRequest;
import com.tmswms.inventory.application.InventoryService;
import com.tmswms.iot.api.IotDtos.*;
import com.tmswms.iot.application.IotService;
import com.tmswms.iot.domain.IotEnums.DeviceStatus;
import com.tmswms.iot.domain.IotEnums.DeviceType;
import com.tmswms.iot.domain.IotEnums.ScanDirection;
import com.tmswms.reporting.application.ReportingService;
import com.tmswms.tracking.application.TrackingService;
import com.tmswms.transport.api.TransportDtos.*;
import com.tmswms.transport.application.TransportService;
import com.tmswms.transport.domain.TransportEnums.*;
import com.tmswms.warehouse.api.WarehouseDtos.CreateWarehouseRequest;
import com.tmswms.warehouse.application.WarehouseService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class TmsAndIotWorkflowTest {

    @Autowired WarehouseService warehouseService;
    @Autowired InventoryService inventoryService;
    @Autowired FleetService fleetService;
    @Autowired TransportService transportService;
    @Autowired TrackingService trackingService;
    @Autowired IotService iotService;
    @Autowired ReportingService reportingService;

    @Test
    void fullTmsTripPodGpsRfidAlertsAndReportingFlow() {
        var wh = warehouseService.createWarehouse(
                new CreateWarehouseRequest("WH-TMS-1", "TMS Hub", "100 Port Rd",
                        new BigDecimal("10.8105"), new BigDecimal("106.6305"), "Asia/Ho_Chi_Minh"));

        inventoryService.createProduct(new CreateProductRequest(
                "SKU-IOT-1", "Sensor Box", "Demo", "IoT", "BOX",
                "893888111", "TAG-IOT-KNOWN", new BigDecimal("1.0"), new BigDecimal("0.01"), new BigDecimal("5")));

        VehicleResponse vehicle = fleetService.createVehicle(new CreateVehicleRequest(
                "51C-999.88", VehicleType.TRUCK, "Hino", "300",
                new BigDecimal("3000"), new BigDecimal("15")));
        DriverResponse driver = fleetService.createDriver(new CreateDriverRequest(
                "DRV-TMS-1", null, "Le Van Driver", "0905556666",
                "LIC-999888", "C", LocalDate.of(2030, 12, 31)));

        ShipmentResponse shp = transportService.createShipment(new CreateShipmentRequest(
                null, wh.id(), wh.address(), "Client A", "456 District 1",
                new BigDecimal("10.7769"), new BigDecimal("106.7008"),
                new BigDecimal("120"), new BigDecimal("1.2"), Priority.HIGH, null, "Fragile"));
        final Long newShipmentId = shp.id();
        org.junit.jupiter.api.Assertions.assertThrows(com.tmswms.common.exception.ApiException.class,
                () -> transportService.updateShipmentStatus(newShipmentId, ShipmentStatus.DELIVERED, null));
        TripResponse trip = transportService.createTrip(new CreateTripRequest(
                null, null, Instant.now(), Instant.now().plusSeconds(7200),
                new BigDecimal("14.5"), null, "Morning route"));

        trip = transportService.addStop(trip.id(), new AddTripStopRequest(
                shp.id(), 1, StopType.DROPOFF, "456 District 1",
                new BigDecimal("10.7769"), new BigDecimal("106.7008"), Instant.now().plusSeconds(3600)));
        trip = transportService.assignTrip(trip.id(), new AssignTripRequest(vehicle.id(), driver.id()));
        trip = transportService.dispatchTrip(trip.id());
        trip = transportService.startTrip(trip.id());
        assertEquals(TripStatus.IN_TRANSIT, trip.status());
        assertEquals(VehicleStatus.IN_TRANSIT, fleetService.getVehicle(vehicle.id()).status());

        // IoT devices + RFID scan (matched + duplicate + unmatched alert)
        iotService.registerDevice(new RegisterDeviceRequest(
                "rfid-test-01", DeviceType.ESP32_RFID, "Gate RFID", "HCM01", wh.id(), null, "1.0.0"));
        iotService.registerDevice(new RegisterDeviceRequest(
                "gps-test-01", DeviceType.ESP32_GPS, "Truck GPS", "HCM01", null, vehicle.id(), "1.0.0"));

        var rfid1 = iotService.ingestRfid(new RfidIngestRequest(
                "rfid-msg-1", "rfid-test-01", "TAG-IOT-KNOWN", "RCV", "RCV-01", ScanDirection.IN, -45, Instant.now()));
        var rfidDup = iotService.ingestRfid(new RfidIngestRequest(
                "rfid-msg-1", "rfid-test-01", "TAG-IOT-KNOWN", "RCV", "RCV-01", ScanDirection.IN, -45, Instant.now()));
        var rfidUnknown = iotService.ingestRfid(new RfidIngestRequest(
                "rfid-msg-2", "rfid-test-01", "TAG-UNKNOWN-999", "RCV", "RCV-01", ScanDirection.CHECK, -52, Instant.now()));
        assertEquals("PROCESSED", rfid1.status());
        assertEquals("DUPLICATE", rfidDup.status());
        assertEquals("UNMATCHED", rfidUnknown.status());

        // GPS telemetry (normal + duplicate + overspeed alert)
        var gps1 = iotService.ingestGps(new GpsIngestRequest(
                "gps-msg-1", "gps-test-01", "51C-999.88",
                new BigDecimal("10.8000"), new BigDecimal("106.6500"),
                new BigDecimal("50"), new BigDecimal("120"), new BigDecimal("10"),
                new BigDecimal("3"), 90, Instant.now()));
        var gpsDup = iotService.ingestGps(new GpsIngestRequest(
                "gps-msg-1", "gps-test-01", "51C-999.88",
                new BigDecimal("10.8000"), new BigDecimal("106.6500"),
                new BigDecimal("50"), new BigDecimal("120"), new BigDecimal("10"),
                new BigDecimal("3"), 90, Instant.now()));
        var gpsSpeed = iotService.ingestGps(new GpsIngestRequest(
                "gps-msg-2", "gps-test-01", "51C-999.88",
                new BigDecimal("10.7800"), new BigDecimal("106.6900"),
                new BigDecimal("96"), new BigDecimal("130"), new BigDecimal("10"),
                new BigDecimal("3"), 88, Instant.now().plusSeconds(10)));
        assertEquals("PROCESSED", gps1.status());
        assertEquals("DUPLICATE", gpsDup.status());
        assertEquals("PROCESSED", gpsSpeed.status());
        assertEquals(2, trackingService.tripRoute(trip.id()).size());

        // LWT offline triggers alert
        iotService.handleHeartbeat(new DeviceHeartbeatRequest("gps-test-01", DeviceStatus.OFFLINE, "1.0.0", "10.0.0.2", Instant.now()));
        var openAlerts = iotService.listAlerts(false, PageRequest.of(0, 20));
        assertTrue(openAlerts.totalElements() >= 3, "Expected UNMATCHED_RFID + OVERSPEED + DEVICE_OFFLINE alerts");

        // POD + complete trip frees vehicle & driver
        PodResponse pod = transportService.recordPod(shp.id(), new CreatePodRequest(
                trip.id(), "Receiver Name", "0908887777", "sig-ref-01", "photo-ref-01", "All intact", Instant.now()));
        assertNotNull(pod.id());
        assertEquals(ShipmentStatus.DELIVERED, transportService.getShipment(shp.id()).status());

        trip = transportService.completeTrip(trip.id());
        assertEquals(TripStatus.COMPLETED, trip.status());
        assertEquals(VehicleStatus.AVAILABLE, fleetService.getVehicle(vehicle.id()).status());
        assertEquals(DriverStatus.AVAILABLE, fleetService.getDriver(driver.id()).status());

        var summary = reportingService.dashboardSummary();
        assertTrue(summary.deliveredShipments() >= 1);
        assertTrue(summary.openAlerts() >= 3);
    }
}
