package com.tmswms;

import com.tmswms.common.exception.ApiException;
import com.tmswms.inventory.api.InventoryDtos.*;
import com.tmswms.inventory.application.InventoryService;
import com.tmswms.inventory.application.WarehouseOrderService;
import com.tmswms.inventory.domain.InventoryEnums.OrderStatus;
import com.tmswms.inventory.domain.InventoryEnums.OrderType;
import com.tmswms.inventory.domain.InventoryEnums.TransactionType;
import com.tmswms.warehouse.api.WarehouseDtos.*;
import com.tmswms.warehouse.application.WarehouseService;
import com.tmswms.warehouse.domain.ZoneType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class OrderReservationWorkflowTest {

    @Autowired WarehouseService warehouses;
    @Autowired InventoryService inventory;
    @Autowired WarehouseOrderService orders;

    private record Fixture(long warehouse, long bin, long otherBin, long product) {}

    private BigDecimal qty(String value) { return new BigDecimal(value); }

    private Fixture fixture() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        var warehouse = warehouses.createWarehouse(new CreateWarehouseRequest(
                "WH-R-" + suffix, "Reservation test", "Test address", null, null, "Asia/Ho_Chi_Minh"));
        var zone = warehouses.createZone(warehouse.id(),
                new CreateZoneRequest("ST", "Storage", ZoneType.STORAGE));
        var bin = warehouses.createBin(zone.id(),
                new CreateBinRequest("A", "A", "01", "01", null, null));
        var other = warehouses.createBin(zone.id(),
                new CreateBinRequest("B", "B", "01", "01", null, null));
        var product = inventory.createProduct(new CreateProductRequest(
                "SKU-R-" + suffix, "Reservation product", null, null, "PCS",
                null, null, null, null, BigDecimal.ZERO));
        inventory.receive(new ReceiveStockRequest(warehouse.id(), bin.id(), product.id(),
                "LOT-R", qty("10"), null, null, null, null, null));
        return new Fixture(warehouse.id(), bin.id(), other.id(), product.id());
    }

    private long order(Fixture f, String quantity) {
        return order(f, List.of(new OrderLineRequest(f.product(), "LOT-R", qty(quantity), f.bin())));
    }

    private long order(Fixture f, List<OrderLineRequest> lines) {
        return orders.create(new CreateWarehouseOrderRequest(OrderType.OUTBOUND, f.warehouse(),
                "Customer", null, null, null, lines)).id();
    }

    private void assertBalance(Fixture f, String onHand, String reserved, String available) {
        var balance = inventory.listBalances(f.warehouse(), f.product(), f.bin(), false).getFirst();
        assertEquals(0, qty(onHand).compareTo(balance.quantityOnHand()), "on hand");
        assertEquals(0, qty(reserved).compareTo(balance.quantityReserved()), "reserved");
        assertEquals(0, qty(available).compareTo(balance.availableQuantity()), "available");
    }

    @Test
    void pickingReservesAndCancellationReleasesOnlyItsOwnHold() {
        var f = fixture();
        long first = order(f, "4");
        long second = order(f, "3");
        orders.pickOrder(first, null);
        orders.pickOrder(second, null);
        assertBalance(f, "10", "7", "3");

        // Ordinary dispatch cannot take another order's reservation.
        ApiException ex = assertThrows(ApiException.class, () -> inventory.dispatch(new DispatchStockRequest(
                f.warehouse(), f.bin(), f.product(), "LOT-R", qty("4"), null, null, null)));
        assertEquals("INSUFFICIENT_STOCK", ex.getErrorCode());

        orders.packOrder(first);
        orders.cancelOrder(first);
        orders.cancelOrder(first); // repeat cancellation must not release the second order
        assertBalance(f, "10", "3", "7");
        orders.cancelOrder(second);
        assertBalance(f, "10", "0", "10");
        orders.cancelOrder(order(f, "2")); // draft had no reservation
        assertBalance(f, "10", "0", "10");
    }

    @Test
    void dispatchConsumesReservationExactlyOnceAndRejectsDifferentBin() {
        var f = fixture();
        long first = order(f, "6");
        long second = order(f, "4");
        orders.pickOrder(first, null);
        orders.pickOrder(second, null);
        orders.packOrder(first);
        assertBalance(f, "10", "10", "0");
        assertThrows(ApiException.class, () ->
                orders.dispatchOrder(first, new OrderActionRequest(f.otherBin(), null)));
        assertBalance(f, "10", "10", "0");
        orders.dispatchOrder(first, null);
        assertEquals(OrderStatus.DISPATCHED, orders.get(first).status());
        assertBalance(f, "4", "4", "0");
        assertThrows(ApiException.class, () -> orders.dispatchOrder(first, null));
        assertThrows(ApiException.class, () -> orders.cancelOrder(first));
        assertBalance(f, "4", "4", "0");
        long dispatchMovements = inventory.listMovements(f.product(), PageRequest.of(0, 100))
                .content().stream().filter(m -> m.transactionType() == TransactionType.DISPATCH).count();
        assertEquals(1, dispatchMovements);
        orders.packOrder(second);
        orders.dispatchOrder(second, null);
        assertBalance(f, "0", "0", "0");
    }

    @Test
    void failedMultiLinePickingRollsBackEveryReservation() {
        var f = fixture();
        long id = order(f, List.of(
                new OrderLineRequest(f.product(), "LOT-R", qty("6"), f.bin()),
                new OrderLineRequest(f.product(), "LOT-R", qty("6"), f.bin())));
        assertThrows(ApiException.class, () -> orders.pickOrder(id, null));
        assertEquals(OrderStatus.DRAFT, orders.get(id).status());
        assertBalance(f, "10", "0", "10");
    }

    @Test
    void concurrentPickingSameOrderSucceedsOnlyOnce() throws Exception {
        var f = fixture();
        long id = order(f, "4");
        assertEquals(1, race(() -> orders.pickOrder(id, null), () -> orders.pickOrder(id, null)));
        assertEquals(OrderStatus.PICKING, orders.get(id).status());
        assertBalance(f, "10", "4", "6");
    }

    @Test
    void competingOrdersCannotOverReserveAndConcurrentDispatchIsOnceOnly() throws Exception {
        var f = fixture();
        long first = order(f, "6");
        long second = order(f, "6");
        assertEquals(1, race(() -> orders.pickOrder(first, null), () -> orders.pickOrder(second, null)));
        assertBalance(f, "10", "6", "4");
        long winner = orders.get(first).status() == OrderStatus.PICKING ? first : second;
        long loser = winner == first ? second : first;
        assertEquals(OrderStatus.DRAFT, orders.get(loser).status());
        orders.packOrder(winner);
        assertEquals(1, race(() -> orders.dispatchOrder(winner, null), () -> orders.dispatchOrder(winner, null)));
        assertBalance(f, "4", "0", "4");
    }

    private int race(Runnable a, Runnable b) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        Callable<Boolean> first = contender(start, a);
        Callable<Boolean> second = contender(start, b);
        try {
            Future<Boolean> fa = pool.submit(first);
            Future<Boolean> fb = pool.submit(second);
            start.countDown();
            return (fa.get(15, TimeUnit.SECONDS) ? 1 : 0) + (fb.get(15, TimeUnit.SECONDS) ? 1 : 0);
        } finally {
            pool.shutdownNow();
        }
    }

    private Callable<Boolean> contender(CountDownLatch start, Runnable task) {
        return () -> {
            start.await();
            try {
                task.run();
                return true;
            } catch (ApiException expected) {
                return false;
            }
        };
    }
}
