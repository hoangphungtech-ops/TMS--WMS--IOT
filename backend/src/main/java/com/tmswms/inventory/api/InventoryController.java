package com.tmswms.inventory.api;

import com.tmswms.common.api.PageResponse;
import com.tmswms.inventory.api.InventoryDtos.*;
import com.tmswms.inventory.application.InventoryService;
import com.tmswms.inventory.application.WarehouseOrderService;
import com.tmswms.inventory.domain.InventoryEnums.OrderStatus;
import com.tmswms.inventory.domain.InventoryEnums.OrderType;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
public class InventoryController {

    private final InventoryService inventoryService;
    private final WarehouseOrderService orderService;

    public InventoryController(InventoryService inventoryService, WarehouseOrderService orderService) {
        this.inventoryService = inventoryService;
        this.orderService = orderService;
    }

    @GetMapping("/products")
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF','DISPATCHER','IOT_VIEWER')")
    public List<ProductResponse> listProducts() {
        return inventoryService.listProducts();
    }

    @GetMapping("/products/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF','DISPATCHER','IOT_VIEWER')")
    public ProductResponse getProduct(@PathVariable Long id) {
        return inventoryService.getProduct(id);
    }

    @PostMapping("/products")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE_MANAGER')")
    public ProductResponse createProduct(@Valid @RequestBody CreateProductRequest req) {
        return inventoryService.createProduct(req);
    }

    @PutMapping("/products/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE_MANAGER')")
    public ProductResponse updateProduct(@PathVariable Long id, @Valid @RequestBody UpdateProductRequest req) {
        return inventoryService.updateProduct(id, req);
    }

    @GetMapping("/inventory/balances")
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF','DISPATCHER','IOT_VIEWER')")
    public List<StockBalanceResponse> listBalances(
            @RequestParam(required = false) Long warehouseId,
            @RequestParam(required = false) Long productId,
            @RequestParam(required = false) Long binId,
            @RequestParam(defaultValue = "false") boolean lowStockOnly
    ) {
        return inventoryService.listBalances(warehouseId, productId, binId, lowStockOnly);
    }

    @GetMapping("/inventory/transactions")
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF','IOT_VIEWER')")
    public PageResponse<TransactionResponse> listTransactions(
            @RequestParam(required = false) Long warehouseId,
            @PageableDefault(size = 20, sort = "id", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return inventoryService.listTransactions(warehouseId, pageable);
    }

    @GetMapping("/inventory/movements")
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF','IOT_VIEWER')")
    public PageResponse<MovementResponse> listMovements(
            @RequestParam(required = false) Long productId,
            @PageableDefault(size = 20, sort = "id", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return inventoryService.listMovements(productId, pageable);
    }

    @PostMapping("/inventory/receive")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public TransactionResponse receive(@Valid @RequestBody ReceiveStockRequest req) {
        return inventoryService.receive(req);
    }

    @PostMapping("/inventory/putaway")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public TransactionResponse putaway(@Valid @RequestBody TransferStockRequest req) {
        return inventoryService.putaway(req);
    }

    @PostMapping("/inventory/transfer")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public TransactionResponse transfer(@Valid @RequestBody TransferStockRequest req) {
        return inventoryService.transfer(req);
    }

    @PostMapping("/inventory/dispatch")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public TransactionResponse dispatch(@Valid @RequestBody DispatchStockRequest req) {
        return inventoryService.dispatch(req);
    }

    @PostMapping("/inventory/adjust")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE_MANAGER')")
    public TransactionResponse adjust(@Valid @RequestBody AdjustStockRequest req) {
        return inventoryService.adjust(req);
    }

    @GetMapping("/warehouse-orders")
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF','DISPATCHER')")
    public PageResponse<WarehouseOrderResponse> listOrders(
            @RequestParam(required = false) OrderType orderType,
            @RequestParam(required = false) OrderStatus status,
            @PageableDefault(size = 20, sort = "id", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return orderService.list(orderType, status, pageable);
    }

    @GetMapping("/warehouse-orders/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF','DISPATCHER')")
    public WarehouseOrderResponse getOrder(@PathVariable Long id) {
        return orderService.get(id);
    }

    @PostMapping("/warehouse-orders")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public WarehouseOrderResponse createOrder(@Valid @RequestBody CreateWarehouseOrderRequest req) {
        return orderService.create(req);
    }

    @PostMapping("/warehouse-orders/{id}/receive")
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public WarehouseOrderResponse receiveOrder(@PathVariable Long id, @RequestBody OrderActionRequest req) {
        return orderService.receiveOrder(id, req);
    }

    @PostMapping("/warehouse-orders/{id}/putaway")
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public WarehouseOrderResponse putawayOrder(@PathVariable Long id, @RequestBody OrderActionRequest req) {
        return orderService.putawayOrder(id, req);
    }

    @PostMapping("/warehouse-orders/{id}/pick")
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public WarehouseOrderResponse pickOrder(@PathVariable Long id, @RequestBody(required = false) OrderActionRequest req) {
        return orderService.pickOrder(id, req);
    }

    @PostMapping("/warehouse-orders/{id}/pack")
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public WarehouseOrderResponse packOrder(@PathVariable Long id) {
        return orderService.packOrder(id);
    }

    @PostMapping("/warehouse-orders/{id}/dispatch")
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE_MANAGER','WAREHOUSE_STAFF')")
    public WarehouseOrderResponse dispatchOrder(@PathVariable Long id, @RequestBody(required = false) OrderActionRequest req) {
        return orderService.dispatchOrder(id, req);
    }

    @PostMapping("/warehouse-orders/{id}/cancel")
    @PreAuthorize("hasAnyRole('ADMIN','WAREHOUSE_MANAGER')")
    public WarehouseOrderResponse cancelOrder(@PathVariable Long id) {
        return orderService.cancelOrder(id);
    }
}
