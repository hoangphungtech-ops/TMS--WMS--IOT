package com.tmswms.inventory.domain;

import com.tmswms.common.domain.BaseAuditableEntity;
import com.tmswms.common.exception.ApiException;
import com.tmswms.warehouse.domain.Warehouse;
import com.tmswms.warehouse.domain.WarehouseBin;
import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "stock_balances", uniqueConstraints = @UniqueConstraint(columnNames = {"bin_id", "product_id", "lot_number"}))
public class StockBalance extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "warehouse_id", nullable = false)
    private Warehouse warehouse;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "bin_id", nullable = false)
    private WarehouseBin bin;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(name = "lot_number", nullable = false, length = 60)
    private String lotNumber = "";

    @Column(name = "quantity_on_hand", nullable = false, precision = 15, scale = 3)
    private BigDecimal quantityOnHand = BigDecimal.ZERO;

    @Column(name = "quantity_reserved", nullable = false, precision = 15, scale = 3)
    private BigDecimal quantityReserved = BigDecimal.ZERO;

    @Version
    @Column(nullable = false)
    private Long version = 0L;

    public BigDecimal availableQuantity() {
        return quantityOnHand.subtract(quantityReserved);
    }

    public void increase(BigDecimal delta) {
        if (delta == null || delta.compareTo(BigDecimal.ZERO) <= 0) {
            throw ApiException.badRequest("Quantity must be positive");
        }
        this.quantityOnHand = this.quantityOnHand.add(delta);
    }

    public void decrease(BigDecimal delta) {
        if (delta == null || delta.compareTo(BigDecimal.ZERO) <= 0) {
            throw ApiException.badRequest("Quantity must be positive");
        }
        if (availableQuantity().compareTo(delta) < 0) {
            throw ApiException.unprocessable("INSUFFICIENT_STOCK",
                    "Insufficient available stock for SKU " + product.getSku()
                            + " in bin " + bin.getCode()
                            + ": available=" + availableQuantity() + ", requested=" + delta);
        }
        this.quantityOnHand = this.quantityOnHand.subtract(delta);
    }

    public void reserve(BigDecimal delta) {
        requirePositive(delta);
        if (availableQuantity().compareTo(delta) < 0) {
            throw ApiException.unprocessable("INSUFFICIENT_STOCK",
                    "Insufficient available stock for SKU " + product.getSku()
                            + " in bin " + bin.getCode());
        }
        quantityReserved = quantityReserved.add(delta);
    }

    public void releaseReservation(BigDecimal delta) {
        requirePositive(delta);
        if (quantityReserved.compareTo(delta) < 0) {
            throw ApiException.conflict("Insufficient reserved stock");
        }
        quantityReserved = quantityReserved.subtract(delta);
    }

    public void dispatchReserved(BigDecimal delta) {
        requirePositive(delta);
        if (quantityOnHand.compareTo(delta) < 0 || quantityReserved.compareTo(delta) < 0) {
            throw ApiException.conflict("Reserved stock no longer available");
        }
        releaseReservation(delta);
        quantityOnHand = quantityOnHand.subtract(delta);
    }

    private static void requirePositive(BigDecimal delta) {
        if (delta == null || delta.compareTo(BigDecimal.ZERO) <= 0) {
            throw ApiException.badRequest("Quantity must be positive");
        }
    }

    public Long getId() { return id; }
    public Warehouse getWarehouse() { return warehouse; }
    public void setWarehouse(Warehouse warehouse) { this.warehouse = warehouse; }
    public WarehouseBin getBin() { return bin; }
    public void setBin(WarehouseBin bin) { this.bin = bin; }
    public Product getProduct() { return product; }
    public void setProduct(Product product) { this.product = product; }
    public String getLotNumber() { return lotNumber; }
    public void setLotNumber(String lotNumber) { this.lotNumber = lotNumber == null ? "" : lotNumber.trim(); }
    public BigDecimal getQuantityOnHand() { return quantityOnHand; }
    public void setQuantityOnHand(BigDecimal quantityOnHand) { this.quantityOnHand = quantityOnHand; }
    public BigDecimal getQuantityReserved() { return quantityReserved; }
    public void setQuantityReserved(BigDecimal quantityReserved) { this.quantityReserved = quantityReserved; }
    public Long getVersion() { return version; }
}
