package com.tmswms.inventory.infrastructure;

import com.tmswms.inventory.domain.InventoryEnums.OrderStatus;
import com.tmswms.inventory.domain.InventoryEnums.OrderType;
import com.tmswms.inventory.domain.WarehouseOrder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WarehouseOrderRepository extends JpaRepository<WarehouseOrder, Long> {
    Page<WarehouseOrder> findByOrderTypeAndStatus(OrderType type, OrderStatus status, Pageable pageable);
    Page<WarehouseOrder> findByOrderType(OrderType type, Pageable pageable);
    long countByStatusIn(java.util.Collection<OrderStatus> statuses);
}
