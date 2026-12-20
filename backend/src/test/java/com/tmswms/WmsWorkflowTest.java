package com.tmswms;

import com.tmswms.common.exception.ApiException;
import com.tmswms.inventory.api.InventoryDtos.*;
import com.tmswms.inventory.application.InventoryService;
import com.tmswms.inventory.application.WarehouseOrderService;
import com.tmswms.inventory.domain.InventoryEnums.OrderStatus;
import com.tmswms.inventory.domain.InventoryEnums.OrderType;
import com.tmswms.warehouse.api.WarehouseDtos.*;
import com.tmswms.warehouse.application.WarehouseService;
import com.tmswms.warehouse.domain.ZoneType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class WmsWorkflowTest {

    @Autowired WarehouseService warehouseService;
    @Autowired InventoryService inventoryService;
    @Autowired WarehouseOrderService orderService;

    @Test
    void fullInboundAndOutboundOrderFlowAndAntiNegativeStock() {
        WarehouseResponse wh = warehouseService.createWarehouse(
                new CreateWarehouseRequest("WH-TEST-1", "Test DC", "123 Test St", null, null, "Asia/Ho_Chi_Minh"));
        ZoneResponse rcvZone = warehouseService.createZone(wh.id(), new CreateZoneRequest("RCV", "Receiving", ZoneType.RECEIVING));
        ZoneResponse strZone = warehouseService.createZone(wh.id(), new CreateZoneRequest("STR", "Storage", ZoneType.STORAGE));
        BinResponse rcvBin = warehouseService.createBin(rcvZone.id(), new CreateBinRequest("RCV-01", "R1", "01", "01", null, null));
        BinResponse strBin = warehouseService.createBin(strZone.id(), new CreateBinRequest("STR-01", "A", "01", "01", null, null));

        ProductResponse sku = inventoryService.createProduct(new CreateProductRequest(
                "SKU-WMT-1", "Scanner", "Test scanner", "Tech", "PCS",
                "893999001", "TAG-WMT-1", new BigDecimal("0.5"), new BigDecimal("0.01"), new BigDecimal("5")));

        // Inbound order: DRAFT -> RECEIVED -> PUTAWAY
        WarehouseOrderResponse inb = orderService.create(new CreateWarehouseOrderRequest(
                OrderType.INBOUND, wh.id(), "Supplier A", "PO-01", "Inbound test", null,
                List.of(new OrderLineRequest(sku.id(), "LOT-1", new BigDecimal("20"), null))));
        inb = orderService.receiveOrder(inb.id(), new OrderActionRequest(rcvBin.id(), "recv"));
        assertEquals(OrderStatus.RECEIVED, inb.status());
        inb = orderService.putawayOrder(inb.id(), new OrderActionRequest(strBin.id(), "put"));
        assertEquals(OrderStatus.PUTAWAY, inb.status());

        // Verify idempotency on duplicate receive key
        TransactionResponse r1 = inventoryService.receive(new ReceiveStockRequest(
                wh.id(), strBin.id(), sku.id(), "LOT-1", new BigDecimal("5"), null, null, "IDEM", "test", "idem-key-001"));
        TransactionResponse r2 = inventoryService.receive(new ReceiveStockRequest(
                wh.id(), strBin.id(), sku.id(), "LOT-1", new BigDecimal("5"), null, null, "IDEM", "test", "idem-key-001"));
        assertEquals(r1.transactionCode(), r2.transactionCode());

        // Outbound order: DRAFT -> PICKING -> PACKED -> DISPATCHED (leaves 10)
        WarehouseOrderResponse out = orderService.create(new CreateWarehouseOrderRequest(
                OrderType.OUTBOUND, wh.id(), "Customer X", "SO-01", "Outbound test", null,
                List.of(new OrderLineRequest(sku.id(), "LOT-1", new BigDecimal("15"), strBin.id()))));
        out = orderService.pickOrder(out.id(), new OrderActionRequest(strBin.id(), "pick"));
        out = orderService.packOrder(out.id());
        out = orderService.dispatchOrder(out.id(), new OrderActionRequest(strBin.id(), "dsp"));
        assertEquals(OrderStatus.DISPATCHED, out.status());

        List<StockBalanceResponse> balances = inventoryService.listBalances(wh.id(), sku.id(), strBin.id(), false);
        assertEquals(1, balances.size());
        assertEquals(0, new BigDecimal("10.000").compareTo(balances.get(0).quantityOnHand()));

        // Negative stock prevented
        ApiException ex = assertThrows(ApiException.class, () -> inventoryService.dispatch(
                new DispatchStockRequest(wh.id(), strBin.id(), sku.id(), "LOT-1", new BigDecimal("11"), "OVER", "should fail", null)));
        assertEquals("INSUFFICIENT_STOCK", ex.getErrorCode());

        // Concurrent dispatch guard: 5 threads try to dispatch 4 each from 10 -> at most 2 succeed
        ExecutorService pool = Executors.newFixedThreadPool(5);
        CountDownLatch latch = new CountDownLatch(1);
        AtomicInteger succeeded = new AtomicInteger();
        AtomicInteger failed = new AtomicInteger();
        List<Future<?>> futures = new java.util.ArrayList<>();
        for (int i = 0; i < 5; i++) {
            int idx = i;
            futures.add(pool.submit(() -> {
                try {
                    latch.await();
                    inventoryService.dispatch(new DispatchStockRequest(
                            wh.id(), strBin.id(), sku.id(), "LOT-1", new BigDecimal("4"),
                            "CONC-" + idx, "concurrency test", null));
                    succeeded.incrementAndGet();
                } catch (Exception e) {
                    failed.incrementAndGet();
                }
            }));
        }
        latch.countDown();
        for (Future<?> f : futures) {
            try { f.get(15, TimeUnit.SECONDS); } catch (Exception e) { fail(e); }
        }
        pool.shutdown();

        StockBalanceResponse after = inventoryService.listBalances(wh.id(), sku.id(), strBin.id(), false).get(0);
        assertTrue(after.quantityOnHand().compareTo(BigDecimal.ZERO) >= 0, "Stock must never go negative");
        assertEquals(2, succeeded.get(), "Exactly 2 dispatches of 4 should succeed from stock 10");
        assertEquals(0, new BigDecimal("2.000").compareTo(after.quantityOnHand()));
    }
}
