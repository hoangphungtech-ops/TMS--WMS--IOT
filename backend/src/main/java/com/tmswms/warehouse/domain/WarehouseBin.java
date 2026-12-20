package com.tmswms.warehouse.domain;

import com.tmswms.common.domain.BaseAuditableEntity;
import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "warehouse_bins", uniqueConstraints = @UniqueConstraint(columnNames = {"zone_id", "code"}))
public class WarehouseBin extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "zone_id", nullable = false)
    private WarehouseZone zone;

    @Column(nullable = false, length = 50)
    private String code;

    @Column(length = 20)
    private String aisle;

    @Column(length = 20)
    private String rack;

    @Column(length = 20)
    private String level;

    @Column(name = "max_weight_kg", precision = 12, scale = 3)
    private BigDecimal maxWeightKg;

    @Column(name = "max_volume_m3", precision = 12, scale = 4)
    private BigDecimal maxVolumeM3;

    @Enumerated(EnumType.STRING)
    @Column(name = "bin_status", nullable = false, length = 25)
    private BinStatus binStatus = BinStatus.AVAILABLE;

    @Column(nullable = false)
    private boolean active = true;

    public Long getId() { return id; }
    public WarehouseZone getZone() { return zone; }
    public void setZone(WarehouseZone zone) { this.zone = zone; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getAisle() { return aisle; }
    public void setAisle(String aisle) { this.aisle = aisle; }
    public String getRack() { return rack; }
    public void setRack(String rack) { this.rack = rack; }
    public String getLevel() { return level; }
    public void setLevel(String level) { this.level = level; }
    public BigDecimal getMaxWeightKg() { return maxWeightKg; }
    public void setMaxWeightKg(BigDecimal maxWeightKg) { this.maxWeightKg = maxWeightKg; }
    public BigDecimal getMaxVolumeM3() { return maxVolumeM3; }
    public void setMaxVolumeM3(BigDecimal maxVolumeM3) { this.maxVolumeM3 = maxVolumeM3; }
    public BinStatus getBinStatus() { return binStatus; }
    public void setBinStatus(BinStatus binStatus) { this.binStatus = binStatus; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
