package com.tmswms.transport.infrastructure;

import com.tmswms.transport.domain.TripStop;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TripStopRepository extends JpaRepository<TripStop, Long> {}
