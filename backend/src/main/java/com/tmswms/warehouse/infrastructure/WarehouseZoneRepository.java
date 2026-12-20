package com.tmswms.warehouse.infrastructure;

import com.tmswms.warehouse.domain.WarehouseZone;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface WarehouseZoneRepository extends JpaRepository<WarehouseZone, Long> {
    List<WarehouseZone> findByWarehouseId(Long warehouseId);
    Optional<WarehouseZone> findByWarehouseIdAndCode(Long warehouseId, String code);
    boolean existsByWarehouseIdAndCode(Long warehouseId, String code);
}
