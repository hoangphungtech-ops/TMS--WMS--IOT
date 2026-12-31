package com.tmswms.inventory.application;

import com.tmswms.common.api.PageResponse;
import com.tmswms.common.event.AuditEvent;
import com.tmswms.common.exception.ApiException;
import com.tmswms.common.util.CodeGenerator;
import com.tmswms.inventory.api.InventoryDtos.*;
import com.tmswms.inventory.domain.InventoryEnums.*;
import com.tmswms.inventory.domain.Product;
import com.tmswms.inventory.domain.WarehouseOrder;
import com.tmswms.inventory.domain.WarehouseOrderLine;
import com.tmswms.inventory.infrastructure.WarehouseOrderRepository;
import com.tmswms.warehouse.application.WarehouseService;
import com.tmswms.warehouse.domain.Warehouse;
import com.tmswms.warehouse.domain.WarehouseBin;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;

@Service
public class WarehouseOrderService {

    private final WarehouseOrderRepository orderRepository;
    private final WarehouseService warehouseService;
    private final InventoryService inventoryService;
    private final ApplicationEventPublisher events;

    public WarehouseOrderService(
            WarehouseOrderRepository orderRepository,
            WarehouseService warehouseService,
            InventoryService inventoryService,
            ApplicationEventPublisher events
    ) {
        this.orderRepository = orderRepository;
        this.warehouseService = warehouseService;
        this.inventoryService = inventoryService;
        this.events = events;
    }

    @Transactional(readOnly = true)
    public PageResponse<WarehouseOrderResponse> list(OrderType orderType, OrderStatus status, Pageable pageable) {
        var page = (orderType != null && status != null)
                ? orderRepository.findByOrderTypeAndStatus(orderType, status, pageable)
                : orderType != null
                    ? orderRepository.findByOrderType(orderType, pageable)
                    : orderRepository.findAll(pageable);
        return PageResponse.from(page.map(WarehouseOrderResponse::from));
    }

    @Transactional(readOnly = true)
    public WarehouseOrderResponse get(Long id) {
        return WarehouseOrderResponse.from(findOrderEntity(id));
    }

    @Transactional
    public WarehouseOrderResponse create(CreateWarehouseOrderRequest req) {
        Warehouse wh = warehouseService.findWarehouseEntity(req.warehouseId());
        WarehouseOrder order = new WarehouseOrder();
        order.setOrderCode(CodeGenerator.generate(req.orderType() == OrderType.INBOUND ? "INB" : "OUT"));
        order.setOrderType(req.orderType());
        order.setStatus(OrderStatus.DRAFT);
        order.setWarehouse(wh);
        order.setPartnerName(req.partnerName());
        order.setExternalRef(req.externalRef());
        order.setNotes(req.notes());
        order.setScheduledAt(req.scheduledAt());

        for (OrderLineRequest lr : req.lines()) {
            Product product = inventoryService.findProductEntity(lr.productId());
            WarehouseOrderLine line = new WarehouseOrderLine();
            line.setOrder(order);
            line.setProduct(product);
            line.setLotNumber(lr.lotNumber());
            line.setExpectedQty(lr.expectedQty());
            if (lr.targetBinId() != null) {
                WarehouseBin bin = warehouseService.findBinEntity(lr.targetBinId());
                line.setTargetBin(bin);
            }
            order.getLines().add(line);
        }
        WarehouseOrder saved = orderRepository.save(order);
        events.publishEvent(AuditEvent.of("inventory", "CREATE_ORDER", "WarehouseOrder",
                String.valueOf(saved.getId()), "{\"code\":\"" + saved.getOrderCode() + "\"}"));
        return WarehouseOrderResponse.from(saved);
    }

    @Transactional
    public WarehouseOrderResponse receiveOrder(Long id, OrderActionRequest req) {
        WarehouseOrder order = findOrderForUpdate(id);
        requireType(order, OrderType.INBOUND);
        requireStatus(order, OrderStatus.DRAFT);
        if (req == null || req.binId() == null) {
            throw ApiException.badRequest("Receiving binId is required");
        }
        for (WarehouseOrderLine line : order.getLines()) {
            inventoryService.receive(new ReceiveStockRequest(
                    order.getWarehouse().getId(), req.binId(), line.getProduct().getId(),
                    line.getLotNumber(), line.getExpectedQty(), null, null,
                    order.getOrderCode(), "Order receive", order.getOrderCode() + "-RCV-" + line.getId()
            ));
            line.setProcessedQty(line.getExpectedQty());
            line.setTargetBin(warehouseService.findBinEntity(req.binId()));
            line.setStatus(OrderLineStatus.COMPLETED);
        }
        order.setStatus(OrderStatus.RECEIVED);
        return WarehouseOrderResponse.from(orderRepository.save(order));
    }

    @Transactional
    public WarehouseOrderResponse putawayOrder(Long id, OrderActionRequest req) {
        WarehouseOrder order = findOrderForUpdate(id);
        requireType(order, OrderType.INBOUND);
        requireStatus(order, OrderStatus.RECEIVED);
        if (req == null || req.binId() == null) {
            throw ApiException.badRequest("Destination storage binId is required");
        }
        for (WarehouseOrderLine line : order.getLines()) {
            Long fromBinId = line.getTargetBin() != null ? line.getTargetBin().getId() : null;
            if (fromBinId == null) {
                throw ApiException.badRequest("Source receiving bin missing for line " + line.getId());
            }
            if (!fromBinId.equals(req.binId())) {
                inventoryService.putaway(new TransferStockRequest(
                        order.getWarehouse().getId(), fromBinId, req.binId(), line.getProduct().getId(),
                        line.getLotNumber(), line.getExpectedQty(),
                        order.getOrderCode(), "Order putaway", order.getOrderCode() + "-PUT-" + line.getId()
                ));
                line.setTargetBin(warehouseService.findBinEntity(req.binId()));
            }
        }
        order.setStatus(OrderStatus.PUTAWAY);
        order.setCompletedAt(Instant.now());
        return WarehouseOrderResponse.from(orderRepository.save(order));
    }

    @Transactional
    public WarehouseOrderResponse pickOrder(Long id, OrderActionRequest req) {
        WarehouseOrder order = findOrderForUpdate(id);
        requireType(order, OrderType.OUTBOUND);
        requireStatus(order, OrderStatus.DRAFT);
        // Resolve and persist the actual reservation bin before acquiring stock locks.
        for (WarehouseOrderLine line : order.getLines()) {
            Long binId = req != null && req.binId() != null ? req.binId()
                    : (line.getTargetBin() != null ? line.getTargetBin().getId() : null);
            if (binId == null) {
                throw ApiException.badRequest("Source binId is required to pick line " + line.getId());
            }
            line.setTargetBin(warehouseService.findBinEntity(binId));
            if (line.getReservedQty().signum() != 0) {
                throw ApiException.conflict("Order line already has a reservation: " + line.getId());
            }
        }
        // Stable lock order across multi-line orders limits deadlocks.
        for (WarehouseOrderLine line : sortedLines(order)) {
            inventoryService.reserveForOrder(order.getWarehouse().getId(), line.getTargetBin().getId(),
                    line.getProduct().getId(), line.getLotNumber(), line.getExpectedQty());
            line.setReservedQty(line.getExpectedQty());
        }
        order.setStatus(OrderStatus.PICKING);
        return WarehouseOrderResponse.from(orderRepository.save(order));
    }

    @Transactional
    public WarehouseOrderResponse packOrder(Long id) {
        WarehouseOrder order = findOrderForUpdate(id);
        requireType(order, OrderType.OUTBOUND);
        requireStatus(order, OrderStatus.PICKING);
        for (WarehouseOrderLine line : order.getLines()) {
            requireFullReservation(line);
        }
        order.setStatus(OrderStatus.PACKED);
        return WarehouseOrderResponse.from(orderRepository.save(order));
    }

    @Transactional
    public WarehouseOrderResponse dispatchOrder(Long id, OrderActionRequest req) {
        WarehouseOrder order = findOrderForUpdate(id);
        requireType(order, OrderType.OUTBOUND);
        requireStatus(order, OrderStatus.PACKED);
        for (WarehouseOrderLine line : order.getLines()) {
            requireFullReservation(line);
            if (req != null && req.binId() != null && !req.binId().equals(line.getTargetBin().getId())) {
                throw ApiException.conflict("Dispatch bin differs from reserved bin for line " + line.getId());
            }
        }
        for (WarehouseOrderLine line : sortedLines(order)) {
            inventoryService.dispatchForOrder(new DispatchStockRequest(
                    order.getWarehouse().getId(), line.getTargetBin().getId(), line.getProduct().getId(),
                    line.getLotNumber(), line.getReservedQty(),
                    order.getOrderCode(), "Order dispatch", order.getOrderCode() + "-DSP-" + line.getId()
            ));
            line.setReservedQty(BigDecimal.ZERO);
            line.setProcessedQty(line.getExpectedQty());
            line.setStatus(OrderLineStatus.COMPLETED);
        }
        order.setStatus(OrderStatus.DISPATCHED);
        order.setCompletedAt(Instant.now());
        return WarehouseOrderResponse.from(orderRepository.save(order));
    }

    @Transactional
    public WarehouseOrderResponse cancelOrder(Long id) {
        WarehouseOrder order = findOrderForUpdate(id);
        if (order.getStatus() == OrderStatus.DISPATCHED || order.getStatus() == OrderStatus.PUTAWAY) {
            throw ApiException.conflict("Cannot cancel a completed order");
        }
        if (order.getStatus() == OrderStatus.CANCELLED) {
            return WarehouseOrderResponse.from(order);
        }
        if (order.getOrderType() == OrderType.OUTBOUND
                && (order.getStatus() == OrderStatus.PICKING || order.getStatus() == OrderStatus.PACKED)) {
            // Old pre-migration orders have no owned reservation; cancel without releasing
            // another order's stock. They must be recreated and picked again.
            var reservedLines = order.getLines().stream()
                    .filter(line -> line.getReservedQty().signum() > 0).toList();
            for (WarehouseOrderLine line : reservedLines) {
                if (line.getTargetBin() == null) {
                    throw ApiException.conflict("Reserved bin missing for line " + line.getId());
                }
            }
            reservedLines = reservedLines.stream().sorted(lineLockOrder()).toList();
            for (WarehouseOrderLine line : reservedLines) {
                inventoryService.releaseForOrder(order.getWarehouse().getId(), line.getTargetBin().getId(),
                        line.getProduct().getId(), line.getLotNumber(), line.getReservedQty());
                line.setReservedQty(BigDecimal.ZERO);
            }
        }
        order.setStatus(OrderStatus.CANCELLED);
        return WarehouseOrderResponse.from(orderRepository.save(order));
    }

    @Transactional(readOnly = true)
    public WarehouseOrder findOrderEntity(Long id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Warehouse order not found: " + id));
    }

    @Transactional(readOnly = true)
    public long countOpenOrders() {
        return orderRepository.countByStatusIn(List.of(
                OrderStatus.DRAFT, OrderStatus.RECEIVED, OrderStatus.PICKING, OrderStatus.PACKED
        ));
    }

    private WarehouseOrder findOrderForUpdate(Long id) {
        return orderRepository.findForUpdate(id)
                .orElseThrow(() -> ApiException.notFound("Warehouse order not found: " + id));
    }

    private static void requireFullReservation(WarehouseOrderLine line) {
        if (line.getTargetBin() == null || line.getReservedQty().signum() <= 0
                || line.getReservedQty().compareTo(line.getExpectedQty()) != 0) {
            throw ApiException.conflict("Line has no full reservation; cancel and pick a new order: " + line.getId());
        }
    }

    private static Comparator<WarehouseOrderLine> lineLockOrder() {
        return Comparator.comparing((WarehouseOrderLine line) -> line.getTargetBin().getId())
                .thenComparing(line -> line.getProduct().getId())
                .thenComparing(line -> line.getLotNumber().trim().toUpperCase(java.util.Locale.ROOT))
                .thenComparing(WarehouseOrderLine::getId);
    }

    private static List<WarehouseOrderLine> sortedLines(WarehouseOrder order) {
        return order.getLines().stream().sorted(lineLockOrder()).toList();
    }

    private void requireType(WarehouseOrder order, OrderType expected) {
        if (order.getOrderType() != expected) {
            throw ApiException.badRequest("Order " + order.getOrderCode() + " must be of type " + expected);
        }
    }

    private void requireStatus(WarehouseOrder order, OrderStatus expected) {
        if (order.getStatus() != expected) {
            throw ApiException.conflict("Order " + order.getOrderCode()
                    + " must be in status " + expected + ", current: " + order.getStatus());
        }
    }
}
