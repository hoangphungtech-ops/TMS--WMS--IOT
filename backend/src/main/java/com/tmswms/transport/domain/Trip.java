package com.tmswms.transport.domain;

import com.tmswms.common.domain.BaseAuditableEntity;
import com.tmswms.fleet.domain.Driver;
import com.tmswms.fleet.domain.Vehicle;
import com.tmswms.transport.domain.TransportEnums.TripStatus;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "trips")
public class Trip extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "trip_code", nullable = false, unique = true, length = 50)
    private String tripCode;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "vehicle_id")
    private Vehicle vehicle;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "driver_id")
    private Driver driver;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 25)
    private TripStatus status = TripStatus.PLANNED;

    @Column(name = "planned_departure_at")
    private Instant plannedDepartureAt;

    @Column(name = "actual_departure_at")
    private Instant actualDepartureAt;

    @Column(name = "planned_arrival_at")
    private Instant plannedArrivalAt;

    @Column(name = "actual_arrival_at")
    private Instant actualArrivalAt;

    @Column(name = "total_distance_km", precision = 10, scale = 2)
    private BigDecimal totalDistanceKm;

    @Column(name = "route_polyline", columnDefinition = "TEXT")
    private String routePolyline;

    @Column(length = 500)
    private String notes;

    @OneToMany(mappedBy = "trip", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("stopSequence ASC")
    private List<TripStop> stops = new ArrayList<>();

    public Long getId() { return id; }
    public String getTripCode() { return tripCode; }
    public void setTripCode(String tripCode) { this.tripCode = tripCode; }
    public Vehicle getVehicle() { return vehicle; }
    public void setVehicle(Vehicle vehicle) { this.vehicle = vehicle; }
    public Driver getDriver() { return driver; }
    public void setDriver(Driver driver) { this.driver = driver; }
    public TripStatus getStatus() { return status; }
    public void setStatus(TripStatus status) { this.status = status; }
    public Instant getPlannedDepartureAt() { return plannedDepartureAt; }
    public void setPlannedDepartureAt(Instant plannedDepartureAt) { this.plannedDepartureAt = plannedDepartureAt; }
    public Instant getActualDepartureAt() { return actualDepartureAt; }
    public void setActualDepartureAt(Instant actualDepartureAt) { this.actualDepartureAt = actualDepartureAt; }
    public Instant getPlannedArrivalAt() { return plannedArrivalAt; }
    public void setPlannedArrivalAt(Instant plannedArrivalAt) { this.plannedArrivalAt = plannedArrivalAt; }
    public Instant getActualArrivalAt() { return actualArrivalAt; }
    public void setActualArrivalAt(Instant actualArrivalAt) { this.actualArrivalAt = actualArrivalAt; }
    public BigDecimal getTotalDistanceKm() { return totalDistanceKm; }
    public void setTotalDistanceKm(BigDecimal totalDistanceKm) { this.totalDistanceKm = totalDistanceKm; }
    public String getRoutePolyline() { return routePolyline; }
    public void setRoutePolyline(String routePolyline) { this.routePolyline = routePolyline; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public List<TripStop> getStops() { return stops; }
}
