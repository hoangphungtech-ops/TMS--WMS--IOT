package com.tmswms.transport.infrastructure;

import com.tmswms.transport.domain.TransportEnums.TripStatus;
import com.tmswms.transport.domain.Trip;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.Optional;

public interface TripRepository extends JpaRepository<Trip, Long> {
    Page<Trip> findByStatus(TripStatus status, Pageable pageable);
    Optional<Trip> findFirstByVehicleIdAndStatusInOrderByIdDesc(Long vehicleId, Collection<TripStatus> statuses);
    long countByStatusIn(Collection<TripStatus> statuses);
}
