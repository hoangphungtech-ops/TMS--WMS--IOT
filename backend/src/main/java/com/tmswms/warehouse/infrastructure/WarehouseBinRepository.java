package com.tmswms.warehouse.infrastructure;

import com.tmswms.warehouse.domain.WarehouseBin;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface WarehouseBinRepository extends JpaRepository<WarehouseBin, Long> {
    List<WarehouseBin> findByZoneId(Long zoneId);
    List<WarehouseBin> findByZoneWarehouseId(Long warehouseId);
    Optional<WarehouseBin> findByZoneWarehouseIdAndCode(Long warehouseId, String code);
    boolean existsByZoneIdAndCode(Long zoneId, String code);
}
