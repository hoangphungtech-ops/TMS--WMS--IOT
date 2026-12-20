package com.tmswms.inventory.api;

import com.tmswms.inventory.domain.*;
import com.tmswms.inventory.domain.InventoryEnums.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class InventoryDtos {
    private InventoryDtos() {}

    public record CreateProductRequest(
            @NotBlank @Size(max = 60) String sku,
            @NotBlank @Size(max = 150) String name,
            @Size(max = 500) String description,
            @Size(max = 80) String category,
            @NotBlank @Size(max = 30) String unitOfMeasure,
            @Size(max = 80) String barcode,
            @Size(max = 100) String rfidTag,
            @DecimalMin("0.0") BigDecimal weightKg,
            @DecimalMin("0.0") BigDecimal volumeM3,
            @DecimalMin("0.0") BigDecimal minStockThreshold
    ) {}

    public record UpdateProductRequest(
            @NotBlank @Size(max = 150) String name,
            @Size(max = 500) String description,
            @Size(max = 80) String category,
            @NotBlank @Size(max = 30) String unitOfMeasure,
            @Size(max = 80) String barcode,
            @Size(max = 100) String rfidTag,
            @DecimalMin("0.0") BigDecimal weightKg,
            @DecimalMin("0.0") BigDecimal volumeM3,
            @DecimalMin("0.0") BigDecimal minStockThreshold,
            boolean active
    ) {}

    public record ProductResponse(
            Long id, String sku, String name, String description, String category,
            String unitOfMeasure, String barcode, String rfidTag,
            BigDecimal weightKg, BigDecimal volumeM3, BigDecimal minStockThreshold, boolean active
    ) {
        public static ProductResponse from(Product p) {
            return new ProductResponse(p.getId(), p.getSku(), p.getName(), p.getDescription(),
                    p.getCategory(), p.getUnitOfMeasure(), p.getBarcode(), p.getRfidTag(),
                    p.getWeightKg(), p.getVolumeM3(), p.getMinStockThreshold(), p.isActive());
        }
    }

    public record StockBalanceResponse(
            Long id, Long warehouseId, String warehouseCode,
            Long zoneId, String zoneCode, Long binId, String binCode,
            Long productId, String sku, String productName, String lotNumber,
            BigDecimal quantityOnHand, BigDecimal quantityReserved, BigDecimal availableQuantity,
            BigDecimal minStockThreshold, boolean lowStock
    ) {
        public static StockBalanceResponse from(StockBalance s) {
            boolean low = s.getProduct().getMinStockThreshold().compareTo(BigDecimal.ZERO) > 0
                    && s.availableQuantity().compareTo(s.getProduct().getMinStockThreshold()) <= 0;
            return new StockBalanceResponse(
                    s.getId(), s.getWarehouse().getId(), s.getWarehouse().getCode(),
                    s.getBin().getZone().getId(), s.getBin().getZone().getCode(),
                    s.getBin().getId(), s.getBin().getCode(),
                    s.getProduct().getId(), s.getProduct().getSku(), s.getProduct().getName(),
                    s.getLotNumber(), s.getQuantityOnHand(), s.getQuantityReserved(),
                    s.availableQuantity(), s.getProduct().getMinStockThreshold(), low
            );
        }
    }

    public record ReceiveStockRequest(
            @NotNull Long warehouseId,
            @NotNull Long toBinId,
            @NotNull Long productId,
            String lotNumber,
            @NotNull @DecimalMin("0.001") BigDecimal quantity,
            BigDecimal unitCost,
            String rfidTag,
            String referenceCode,
            String notes,
            String idempotencyKey
    ) {}

    public record TransferStockRequest(
            @NotNull Long warehouseId,
            @NotNull Long fromBinId,
            @NotNull Long toBinId,
            @NotNull Long productId,
            String lotNumber,
            @NotNull @DecimalMin("0.001") BigDecimal quantity,
            String referenceCode,
            String notes,
            String idempotencyKey
    ) {}

    public record DispatchStockRequest(
            @NotNull Long warehouseId,
            @NotNull Long fromBinId,
            @NotNull Long productId,
            String lotNumber,
            @NotNull @DecimalMin("0.001") BigDecimal quantity,
            String referenceCode,
            String notes,
            String idempotencyKey
    ) {}

    public record AdjustStockRequest(
            @NotNull Long warehouseId,
            @NotNull Long binId,
            @NotNull Long productId,
            String lotNumber,
            @NotNull BigDecimal quantityDelta,
            @NotBlank @Size(max = 500) String reason,
            String idempotencyKey
    ) {}

    public record MovementResponse(
            Long id, Long transactionId, String transactionCode, TransactionType transactionType,
            Long productId, String sku, Long fromBinId, String fromBinCode,
            Long toBinId, String toBinCode, String lotNumber, BigDecimal quantity,
            String rfidTag, Instant createdAt
    ) {
        public static MovementResponse from(InventoryMovement m) {
            return new MovementResponse(
                    m.getId(), m.getTransaction().getId(), m.getTransaction().getTransactionCode(),
                    m.getTransaction().getTransactionType(),
                    m.getProduct().getId(), m.getProduct().getSku(),
                    m.getFromBin() != null ? m.getFromBin().getId() : null,
                    m.getFromBin() != null ? m.getFromBin().getCode() : null,
                    m.getToBin() != null ? m.getToBin().getId() : null,
                    m.getToBin() != null ? m.getToBin().getCode() : null,
                    m.getLotNumber(), m.getQuantity(), m.getRfidTag(), m.getCreatedAt()
            );
        }
    }

    public record TransactionResponse(
            Long id, String transactionCode, TransactionType transactionType,
            TransactionStatus status, Long warehouseId, String referenceType,
            String referenceCode, String notes, Instant performedAt, List<MovementResponse> movements
    ) {
        public static TransactionResponse from(InventoryTransaction tx) {
            return new TransactionResponse(
                    tx.getId(), tx.getTransactionCode(), tx.getTransactionType(), tx.getStatus(),
                    tx.getWarehouse().getId(), tx.getReferenceType(), tx.getReferenceCode(),
                    tx.getNotes(), tx.getPerformedAt(),
                    tx.getMovements().stream().map(MovementResponse::from).toList()
            );
        }
    }

    public record OrderLineRequest(
            @NotNull Long productId,
            String lotNumber,
            @NotNull @DecimalMin("0.001") BigDecimal expectedQty,
            Long targetBinId
    ) {}

    public record CreateWarehouseOrderRequest(
            @NotNull OrderType orderType,
            @NotNull Long warehouseId,
            @Size(max = 150) String partnerName,
            @Size(max = 100) String externalRef,
            @Size(max = 500) String notes,
            Instant scheduledAt,
            @NotEmpty @Valid List<OrderLineRequest> lines
    ) {}

    public record OrderActionRequest(Long binId, String notes) {}

    public record OrderLineResponse(
            Long id, Long productId, String sku, String productName, String lotNumber,
            BigDecimal expectedQty, BigDecimal processedQty, Long targetBinId, OrderLineStatus status
    ) {
        public static OrderLineResponse from(WarehouseOrderLine l) {
            return new OrderLineResponse(
                    l.getId(), l.getProduct().getId(), l.getProduct().getSku(), l.getProduct().getName(),
                    l.getLotNumber(), l.getExpectedQty(), l.getProcessedQty(),
                    l.getTargetBin() != null ? l.getTargetBin().getId() : null, l.getStatus()
            );
        }
    }

    public record WarehouseOrderResponse(
            Long id, String orderCode, OrderType orderType, OrderStatus status,
            Long warehouseId, String warehouseCode, String partnerName, String externalRef,
            String notes, Instant scheduledAt, Instant completedAt, List<OrderLineResponse> lines
    ) {
        public static WarehouseOrderResponse from(WarehouseOrder o) {
            return new WarehouseOrderResponse(
                    o.getId(), o.getOrderCode(), o.getOrderType(), o.getStatus(),
                    o.getWarehouse().getId(), o.getWarehouse().getCode(),
                    o.getPartnerName(), o.getExternalRef(), o.getNotes(),
                    o.getScheduledAt(), o.getCompletedAt(),
                    o.getLines().stream().map(OrderLineResponse::from).toList()
            );
        }
    }
}
