package com.tmswms.inventory.domain;

import com.tmswms.common.domain.BaseAuditableEntity;
import com.tmswms.inventory.domain.InventoryEnums.OrderLineStatus;
import com.tmswms.warehouse.domain.WarehouseBin;
import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "warehouse_order_lines")
public class WarehouseOrderLine extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private WarehouseOrder order;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(name = "lot_number", nullable = false, length = 60)
    private String lotNumber = "";

    @Column(name = "expected_qty", nullable = false, precision = 15, scale = 3)
    private BigDecimal expectedQty;

    @Column(name = "processed_qty", nullable = false, precision = 15, scale = 3)
    private BigDecimal processedQty = BigDecimal.ZERO;

    @Column(name = "reserved_qty", nullable = false, precision = 15, scale = 3)
    private BigDecimal reservedQty = BigDecimal.ZERO;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "target_bin_id")
    private WarehouseBin targetBin;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OrderLineStatus status = OrderLineStatus.PENDING;

    public Long getId() { return id; }
    public WarehouseOrder getOrder() { return order; }
    public void setOrder(WarehouseOrder order) { this.order = order; }
    public Product getProduct() { return product; }
    public void setProduct(Product product) { this.product = product; }
    public String getLotNumber() { return lotNumber; }
    public void setLotNumber(String lotNumber) { this.lotNumber = lotNumber == null ? "" : lotNumber.trim(); }
    public BigDecimal getExpectedQty() { return expectedQty; }
    public void setExpectedQty(BigDecimal expectedQty) { this.expectedQty = expectedQty; }
    public BigDecimal getProcessedQty() { return processedQty; }
    public void setProcessedQty(BigDecimal processedQty) { this.processedQty = processedQty; }
    public BigDecimal getReservedQty() { return reservedQty; }
    public void setReservedQty(BigDecimal reservedQty) { this.reservedQty = reservedQty; }
    public WarehouseBin getTargetBin() { return targetBin; }
    public void setTargetBin(WarehouseBin targetBin) { this.targetBin = targetBin; }
    public OrderLineStatus getStatus() { return status; }
    public void setStatus(OrderLineStatus status) { this.status = status; }
}
