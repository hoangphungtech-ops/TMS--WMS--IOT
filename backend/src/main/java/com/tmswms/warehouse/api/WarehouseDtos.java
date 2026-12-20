package com.tmswms.warehouse.api;

import com.tmswms.warehouse.domain.BinStatus;
import com.tmswms.warehouse.domain.Warehouse;
import com.tmswms.warehouse.domain.WarehouseBin;
import com.tmswms.warehouse.domain.WarehouseZone;
import com.tmswms.warehouse.domain.ZoneType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public final class WarehouseDtos {
    private WarehouseDtos() {}

    public record CreateWarehouseRequest(
            @NotBlank @Size(max = 40) String code,
            @NotBlank @Size(max = 120) String name,
            @NotBlank @Size(max = 255) String address,
            BigDecimal latitude,
            BigDecimal longitude,
            @Size(max = 50) String timezone
    ) {}

    public record UpdateWarehouseRequest(
            @NotBlank @Size(max = 120) String name,
            @NotBlank @Size(max = 255) String address,
            BigDecimal latitude,
            BigDecimal longitude,
            boolean active
    ) {}

    public record WarehouseResponse(
            Long id, String code, String name, String address,
            BigDecimal latitude, BigDecimal longitude, String timezone, boolean active
    ) {
        public static WarehouseResponse from(Warehouse w) {
            return new WarehouseResponse(w.getId(), w.getCode(), w.getName(), w.getAddress(),
                    w.getLatitude(), w.getLongitude(), w.getTimezone(), w.isActive());
        }
    }

    public record CreateZoneRequest(
            @NotBlank @Size(max = 40) String code,
            @NotBlank @Size(max = 120) String name,
            @NotNull ZoneType zoneType
    ) {}

    public record UpdateZoneRequest(
            @NotBlank @Size(max = 120) String name,
            @NotNull ZoneType zoneType,
            boolean active
    ) {}

    public record ZoneResponse(
            Long id, Long warehouseId, String warehouseCode, String code, String name, ZoneType zoneType, boolean active
    ) {
        public static ZoneResponse from(WarehouseZone z) {
            return new ZoneResponse(z.getId(), z.getWarehouse().getId(), z.getWarehouse().getCode(),
                    z.getCode(), z.getName(), z.getZoneType(), z.isActive());
        }
    }

    public record CreateBinRequest(
            @NotBlank @Size(max = 50) String code,
            @Size(max = 20) String aisle,
            @Size(max = 20) String rack,
            @Size(max = 20) String level,
            BigDecimal maxWeightKg,
            BigDecimal maxVolumeM3
    ) {}

    public record UpdateBinRequest(
            @NotNull BinStatus binStatus,
            BigDecimal maxWeightKg,
            BigDecimal maxVolumeM3,
            boolean active
    ) {}

    public record BinResponse(
            Long id, Long zoneId, String zoneCode, Long warehouseId, String warehouseCode,
            String code, String aisle, String rack, String level,
            BigDecimal maxWeightKg, BigDecimal maxVolumeM3, BinStatus binStatus, boolean active
    ) {
        public static BinResponse from(WarehouseBin b) {
            WarehouseZone z = b.getZone();
            Warehouse w = z.getWarehouse();
            return new BinResponse(b.getId(), z.getId(), z.getCode(), w.getId(), w.getCode(),
                    b.getCode(), b.getAisle(), b.getRack(), b.getLevel(),
                    b.getMaxWeightKg(), b.getMaxVolumeM3(), b.getBinStatus(), b.isActive());
        }
    }
}
