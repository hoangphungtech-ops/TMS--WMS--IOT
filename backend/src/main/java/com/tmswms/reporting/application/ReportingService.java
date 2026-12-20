package com.tmswms.reporting.application;

import com.tmswms.fleet.application.FleetService;
import com.tmswms.fleet.domain.FleetEnums.VehicleStatus;
import com.tmswms.inventory.application.InventoryService;
import com.tmswms.inventory.application.WarehouseOrderService;
import com.tmswms.iot.application.IotService;
import com.tmswms.reporting.api.DashboardSummaryResponse;
import com.tmswms.transport.application.TransportService;
import com.tmswms.warehouse.application.WarehouseService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReportingService {

    private final WarehouseService warehouseService;
    private final InventoryService inventoryService;
    private final WarehouseOrderService orderService;
    private final FleetService fleetService;
    private final TransportService transportService;
    private final IotService iotService;

    public ReportingService(
            WarehouseService warehouseService,
            InventoryService inventoryService,
            WarehouseOrderService orderService,
            FleetService fleetService,
            TransportService transportService,
            IotService iotService
    ) {
        this.warehouseService = warehouseService;
        this.inventoryService = inventoryService;
        this.orderService = orderService;
        this.fleetService = fleetService;
        this.transportService = transportService;
        this.iotService = iotService;
    }

    @Transactional(readOnly = true)
    public DashboardSummaryResponse dashboardSummary() {
        return new DashboardSummaryResponse(
                warehouseService.countWarehouses(),
                warehouseService.countBins(),
                inventoryService.countProducts(),
                inventoryService.totalQuantityOnHand(),
                inventoryService.countLowStockBalances(),
                orderService.countOpenOrders(),
                fleetService.countVehicles(),
                fleetService.countVehiclesByStatus(VehicleStatus.IN_TRANSIT),
                fleetService.countDrivers(),
                transportService.countActiveShipments(),
                transportService.countDeliveredShipments(),
                transportService.countActiveTrips(),
                iotService.countDevices(),
                iotService.countOnlineDevices(),
                iotService.countOpenAlerts()
        );
    }
}
