package com.tmswms.transport.domain;

public final class TransportEnums {
    private TransportEnums() {}
    public enum Priority { LOW, NORMAL, HIGH, URGENT }
    public enum ShipmentStatus { CREATED, PLANNED, ASSIGNED, PICKED_UP, IN_TRANSIT, DELIVERED, FAILED, CANCELLED }
    public enum TripStatus { PLANNED, DISPATCHED, IN_TRANSIT, COMPLETED, CANCELLED }
    public enum StopType { PICKUP, DROPOFF }
    public enum StopStatus { PENDING, ARRIVED, COMPLETED, SKIPPED, FAILED }
}
