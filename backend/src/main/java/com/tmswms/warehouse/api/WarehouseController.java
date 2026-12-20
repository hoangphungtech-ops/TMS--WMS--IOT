package com.tmswms.warehouse.api;

import com.tmswms.warehouse.api.WarehouseDtos.*;
import com.tmswms.warehouse.application.WarehouseService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class WarehouseController {

    private final WarehouseService warehouseService;

    public WarehouseController(WarehouseService warehouseService) {
        this.warehouseService = warehouseService;
    }

    @GetMapping("/warehouses")
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF','DISPATCHER','IOT_VIEWER')")
    public List<WarehouseResponse> listWarehouses() {
        return warehouseService.listWarehouses();
    }

    @GetMapping("/warehouses/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF','DISPATCHER','IOT_VIEWER')")
    public WarehouseResponse getWarehouse(@PathVariable Long id) {
        return warehouseService.getWarehouse(id);
    }

    @PostMapping("/warehouses")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE_MANAGER')")
    public WarehouseResponse createWarehouse(@Valid @RequestBody CreateWarehouseRequest req) {
        return warehouseService.createWarehouse(req);
    }

    @PutMapping("/warehouses/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE_MANAGER')")
    public WarehouseResponse updateWarehouse(@PathVariable Long id, @Valid @RequestBody UpdateWarehouseRequest req) {
        return warehouseService.updateWarehouse(id, req);
    }

    @GetMapping("/warehouses/{warehouseId}/zones")
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF','DISPATCHER','IOT_VIEWER')")
    public List<ZoneResponse> listZones(@PathVariable Long warehouseId) {
        return warehouseService.listZones(warehouseId);
    }

    @PostMapping("/warehouses/{warehouseId}/zones")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE_MANAGER')")
    public ZoneResponse createZone(@PathVariable Long warehouseId, @Valid @RequestBody CreateZoneRequest req) {
        return warehouseService.createZone(warehouseId, req);
    }

    @PutMapping("/zones/{zoneId}")
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE_MANAGER')")
    public ZoneResponse updateZone(@PathVariable Long zoneId, @Valid @RequestBody UpdateZoneRequest req) {
        return warehouseService.updateZone(zoneId, req);
    }

    @GetMapping("/zones/{zoneId}/bins")
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF','DISPATCHER','IOT_VIEWER')")
    public List<BinResponse> listBinsByZone(@PathVariable Long zoneId) {
        return warehouseService.listBinsByZone(zoneId);
    }

    @GetMapping("/warehouses/{warehouseId}/bins")
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF','DISPATCHER','IOT_VIEWER')")
    public List<BinResponse> listBinsByWarehouse(@PathVariable Long warehouseId) {
        return warehouseService.listBinsByWarehouse(warehouseId);
    }

    @PostMapping("/zones/{zoneId}/bins")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE_MANAGER')")
    public BinResponse createBin(@PathVariable Long zoneId, @Valid @RequestBody CreateBinRequest req) {
        return warehouseService.createBin(zoneId, req);
    }

    @PutMapping("/bins/{binId}")
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE_MANAGER')")
    public BinResponse updateBin(@PathVariable Long binId, @Valid @RequestBody UpdateBinRequest req) {
        return warehouseService.updateBin(binId, req);
    }
}
