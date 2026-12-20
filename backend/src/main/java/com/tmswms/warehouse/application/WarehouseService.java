package com.tmswms.warehouse.application;

import com.tmswms.common.event.AuditEvent;
import com.tmswms.common.exception.ApiException;
import com.tmswms.warehouse.api.WarehouseDtos.*;
import com.tmswms.warehouse.domain.Warehouse;
import com.tmswms.warehouse.domain.WarehouseBin;
import com.tmswms.warehouse.domain.WarehouseZone;
import com.tmswms.warehouse.infrastructure.WarehouseBinRepository;
import com.tmswms.warehouse.infrastructure.WarehouseRepository;
import com.tmswms.warehouse.infrastructure.WarehouseZoneRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class WarehouseService {

    private final WarehouseRepository warehouseRepository;
    private final WarehouseZoneRepository zoneRepository;
    private final WarehouseBinRepository binRepository;
    private final ApplicationEventPublisher events;

    public WarehouseService(
            WarehouseRepository warehouseRepository,
            WarehouseZoneRepository zoneRepository,
            WarehouseBinRepository binRepository,
            ApplicationEventPublisher events
    ) {
        this.warehouseRepository = warehouseRepository;
        this.zoneRepository = zoneRepository;
        this.binRepository = binRepository;
        this.events = events;
    }

    @Transactional(readOnly = true)
    public List<WarehouseResponse> listWarehouses() {
        return warehouseRepository.findAll().stream().map(WarehouseResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public WarehouseResponse getWarehouse(Long id) {
        return WarehouseResponse.from(findWarehouseEntity(id));
    }

    @Transactional
    public WarehouseResponse createWarehouse(CreateWarehouseRequest req) {
        String code = req.code().trim().toUpperCase();
        if (warehouseRepository.existsByCode(code)) {
            throw ApiException.conflict("Warehouse code already exists: " + code);
        }
        Warehouse w = new Warehouse();
        w.setCode(code);
        w.setName(req.name().trim());
        w.setAddress(req.address().trim());
        w.setLatitude(req.latitude());
        w.setLongitude(req.longitude());
        w.setTimezone(req.timezone() != null && !req.timezone().isBlank() ? req.timezone().trim() : "Asia/Ho_Chi_Minh");
        Warehouse saved = warehouseRepository.save(w);
        events.publishEvent(AuditEvent.of("warehouse", "CREATE_WAREHOUSE", "Warehouse",
                String.valueOf(saved.getId()), "{\"code\":\"" + code + "\"}"));
        return WarehouseResponse.from(saved);
    }

    @Transactional
    public WarehouseResponse updateWarehouse(Long id, UpdateWarehouseRequest req) {
        Warehouse w = findWarehouseEntity(id);
        w.setName(req.name().trim());
        w.setAddress(req.address().trim());
        w.setLatitude(req.latitude());
        w.setLongitude(req.longitude());
        w.setActive(req.active());
        return WarehouseResponse.from(warehouseRepository.save(w));
    }

    @Transactional(readOnly = true)
    public List<ZoneResponse> listZones(Long warehouseId) {
        findWarehouseEntity(warehouseId);
        return zoneRepository.findByWarehouseId(warehouseId).stream().map(ZoneResponse::from).toList();
    }

    @Transactional
    public ZoneResponse createZone(Long warehouseId, CreateZoneRequest req) {
        Warehouse wh = findWarehouseEntity(warehouseId);
        String code = req.code().trim().toUpperCase();
        if (zoneRepository.existsByWarehouseIdAndCode(warehouseId, code)) {
            throw ApiException.conflict("Zone code already exists in warehouse: " + code);
        }
        WarehouseZone z = new WarehouseZone();
        z.setWarehouse(wh);
        z.setCode(code);
        z.setName(req.name().trim());
        z.setZoneType(req.zoneType());
        return ZoneResponse.from(zoneRepository.save(z));
    }

    @Transactional
    public ZoneResponse updateZone(Long zoneId, UpdateZoneRequest req) {
        WarehouseZone z = zoneRepository.findById(zoneId)
                .orElseThrow(() -> ApiException.notFound("Zone not found: " + zoneId));
        z.setName(req.name().trim());
        z.setZoneType(req.zoneType());
        z.setActive(req.active());
        return ZoneResponse.from(zoneRepository.save(z));
    }

    @Transactional(readOnly = true)
    public List<BinResponse> listBinsByZone(Long zoneId) {
        return binRepository.findByZoneId(zoneId).stream().map(BinResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<BinResponse> listBinsByWarehouse(Long warehouseId) {
        return binRepository.findByZoneWarehouseId(warehouseId).stream().map(BinResponse::from).toList();
    }

    @Transactional
    public BinResponse createBin(Long zoneId, CreateBinRequest req) {
        WarehouseZone z = zoneRepository.findById(zoneId)
                .orElseThrow(() -> ApiException.notFound("Zone not found: " + zoneId));
        String code = req.code().trim().toUpperCase();
        if (binRepository.existsByZoneIdAndCode(zoneId, code)) {
            throw ApiException.conflict("Bin code already exists in zone: " + code);
        }
        WarehouseBin b = new WarehouseBin();
        b.setZone(z);
        b.setCode(code);
        b.setAisle(req.aisle());
        b.setRack(req.rack());
        b.setLevel(req.level());
        b.setMaxWeightKg(req.maxWeightKg());
        b.setMaxVolumeM3(req.maxVolumeM3());
        return BinResponse.from(binRepository.save(b));
    }

    @Transactional
    public BinResponse updateBin(Long binId, UpdateBinRequest req) {
        WarehouseBin b = findBinEntity(binId);
        b.setBinStatus(req.binStatus());
        b.setMaxWeightKg(req.maxWeightKg());
        b.setMaxVolumeM3(req.maxVolumeM3());
        b.setActive(req.active());
        return BinResponse.from(binRepository.save(b));
    }

    @Transactional(readOnly = true)
    public Warehouse findWarehouseEntity(Long id) {
        return warehouseRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Warehouse not found: " + id));
    }

    @Transactional(readOnly = true)
    public Optional<Warehouse> findWarehouseByCode(String code) {
        return warehouseRepository.findByCode(code);
    }

    @Transactional(readOnly = true)
    public WarehouseBin findBinEntity(Long id) {
        return binRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Bin not found: " + id));
    }

    @Transactional(readOnly = true)
    public Optional<WarehouseBin> findBinByWarehouseAndCode(Long warehouseId, String code) {
        return binRepository.findByZoneWarehouseIdAndCode(warehouseId, code);
    }

    @Transactional(readOnly = true)
    public long countWarehouses() {
        return warehouseRepository.count();
    }

    @Transactional(readOnly = true)
    public long countBins() {
        return binRepository.count();
    }
}
