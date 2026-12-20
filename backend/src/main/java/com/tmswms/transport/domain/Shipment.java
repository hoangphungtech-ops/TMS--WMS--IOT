package com.tmswms.transport.domain;

import com.tmswms.common.domain.BaseAuditableEntity;
import com.tmswms.inventory.domain.WarehouseOrder;
import com.tmswms.transport.domain.TransportEnums.Priority;
import com.tmswms.transport.domain.TransportEnums.ShipmentStatus;
import com.tmswms.warehouse.domain.Warehouse;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "shipments")
public class Shipment extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "shipment_code", nullable = false, unique = true, length = 50)
    private String shipmentCode;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "warehouse_order_id")
    private WarehouseOrder warehouseOrder;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "origin_warehouse_id")
    private Warehouse originWarehouse;

    @Column(name = "origin_address", nullable = false, length = 255)
    private String originAddress;

    @Column(name = "destination_name", nullable = false, length = 150)
    private String destinationName;

    @Column(name = "destination_address", nullable = false, length = 255)
    private String destinationAddress;

    @Column(name = "destination_lat", precision = 10, scale = 7)
    private BigDecimal destinationLat;

    @Column(name = "destination_lng", precision = 10, scale = 7)
    private BigDecimal destinationLng;

    @Column(name = "cargo_weight_kg", nullable = false, precision = 12, scale = 3)
    private BigDecimal cargoWeightKg = BigDecimal.ZERO;

    @Column(name = "cargo_volume_m3", nullable = false, precision = 12, scale = 4)
    private BigDecimal cargoVolumeM3 = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Priority priority = Priority.NORMAL;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private ShipmentStatus status = ShipmentStatus.CREATED;

    @Column(name = "requested_delivery_at")
    private Instant requestedDeliveryAt;

    @Column(name = "delivered_at")
    private Instant deliveredAt;

    @Column(length = 500)
    private String notes;

    public Long getId() { return id; }
    public String getShipmentCode() { return shipmentCode; }
    public void setShipmentCode(String shipmentCode) { this.shipmentCode = shipmentCode; }
    public WarehouseOrder getWarehouseOrder() { return warehouseOrder; }
    public void setWarehouseOrder(WarehouseOrder warehouseOrder) { this.warehouseOrder = warehouseOrder; }
    public Warehouse getOriginWarehouse() { return originWarehouse; }
    public void setOriginWarehouse(Warehouse originWarehouse) { this.originWarehouse = originWarehouse; }
    public String getOriginAddress() { return originAddress; }
    public void setOriginAddress(String originAddress) { this.originAddress = originAddress; }
    public String getDestinationName() { return destinationName; }
    public void setDestinationName(String destinationName) { this.destinationName = destinationName; }
    public String getDestinationAddress() { return destinationAddress; }
    public void setDestinationAddress(String destinationAddress) { this.destinationAddress = destinationAddress; }
    public BigDecimal getDestinationLat() { return destinationLat; }
    public void setDestinationLat(BigDecimal destinationLat) { this.destinationLat = destinationLat; }
    public BigDecimal getDestinationLng() { return destinationLng; }
    public void setDestinationLng(BigDecimal destinationLng) { this.destinationLng = destinationLng; }
    public BigDecimal getCargoWeightKg() { return cargoWeightKg; }
    public void setCargoWeightKg(BigDecimal cargoWeightKg) { this.cargoWeightKg = cargoWeightKg; }
    public BigDecimal getCargoVolumeM3() { return cargoVolumeM3; }
    public void setCargoVolumeM3(BigDecimal cargoVolumeM3) { this.cargoVolumeM3 = cargoVolumeM3; }
    public Priority getPriority() { return priority; }
    public void setPriority(Priority priority) { this.priority = priority; }
    public ShipmentStatus getStatus() { return status; }
    public void setStatus(ShipmentStatus status) { this.status = status; }
    public Instant getRequestedDeliveryAt() { return requestedDeliveryAt; }
    public void setRequestedDeliveryAt(Instant requestedDeliveryAt) { this.requestedDeliveryAt = requestedDeliveryAt; }
    public Instant getDeliveredAt() { return deliveredAt; }
    public void setDeliveredAt(Instant deliveredAt) { this.deliveredAt = deliveredAt; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
