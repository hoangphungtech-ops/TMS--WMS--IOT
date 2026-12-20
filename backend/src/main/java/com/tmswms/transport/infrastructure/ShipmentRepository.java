package com.tmswms.transport.infrastructure;

import com.tmswms.transport.domain.Shipment;
import com.tmswms.transport.domain.TransportEnums.ShipmentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;

public interface ShipmentRepository extends JpaRepository<Shipment, Long> {
    Page<Shipment> findByStatus(ShipmentStatus status, Pageable pageable);
    long countByStatusIn(Collection<ShipmentStatus> statuses);
    long countByStatus(ShipmentStatus status);
}
