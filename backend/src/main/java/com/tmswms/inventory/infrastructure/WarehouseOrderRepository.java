package com.tmswms.inventory.infrastructure;

import com.tmswms.inventory.domain.InventoryEnums.OrderStatus;
import com.tmswms.inventory.domain.InventoryEnums.OrderType;
import com.tmswms.inventory.domain.WarehouseOrder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface WarehouseOrderRepository extends JpaRepository<WarehouseOrder, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM WarehouseOrder o WHERE o.id = :id")
    Optional<WarehouseOrder> findForUpdate(@Param("id") Long id);

    Page<WarehouseOrder> findByOrderTypeAndStatus(OrderType type, OrderStatus status, Pageable pageable);
    Page<WarehouseOrder> findByOrderType(OrderType type, Pageable pageable);
    long countByStatusIn(java.util.Collection<OrderStatus> statuses);
}
