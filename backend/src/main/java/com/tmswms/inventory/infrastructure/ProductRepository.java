package com.tmswms.inventory.infrastructure;

import com.tmswms.inventory.domain.Product;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {
    Optional<Product> findBySku(String sku);
    Optional<Product> findByRfidTag(String rfidTag);
    boolean existsBySku(String sku);
    boolean existsByRfidTag(String rfidTag);
    boolean existsByBarcode(String barcode);
}
