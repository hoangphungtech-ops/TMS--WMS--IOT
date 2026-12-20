package com.tmswms.inventory.infrastructure;

import com.tmswms.inventory.domain.InventoryMovement;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface InventoryMovementRepository extends JpaRepository<InventoryMovement, Long> {
    Optional<InventoryMovement> findByIdempotencyKey(String idempotencyKey);
    Page<InventoryMovement> findByProductId(Long productId, Pageable pageable);
}
