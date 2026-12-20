package com.tmswms.inventory.infrastructure;

import com.tmswms.inventory.domain.StockBalance;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface StockBalanceRepository extends JpaRepository<StockBalance, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM StockBalance s WHERE s.bin.id = :binId AND s.product.id = :productId AND s.lotNumber = :lotNumber")
    Optional<StockBalance> findForUpdate(
            @Param("binId") Long binId,
            @Param("productId") Long productId,
            @Param("lotNumber") String lotNumber
    );

    List<StockBalance> findByWarehouseId(Long warehouseId);
    List<StockBalance> findByProductId(Long productId);
    List<StockBalance> findByBinId(Long binId);

    @Query("SELECT s FROM StockBalance s JOIN FETCH s.product p JOIN FETCH s.bin b JOIN FETCH b.zone z JOIN FETCH s.warehouse w " +
           "WHERE (:warehouseId IS NULL OR w.id = :warehouseId) " +
           "AND (:productId IS NULL OR p.id = :productId) " +
           "AND (:binId IS NULL OR b.id = :binId)")
    List<StockBalance> search(
            @Param("warehouseId") Long warehouseId,
            @Param("productId") Long productId,
            @Param("binId") Long binId
    );
}
