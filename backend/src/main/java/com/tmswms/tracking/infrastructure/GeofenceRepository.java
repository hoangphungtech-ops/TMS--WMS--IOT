package com.tmswms.tracking.infrastructure;

import com.tmswms.tracking.domain.Geofence;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface GeofenceRepository extends JpaRepository<Geofence, Long> {
    boolean existsByCode(String code);
    List<Geofence> findByActiveTrue();
}
