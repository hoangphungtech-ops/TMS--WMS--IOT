package com.tmswms.fleet.domain;

public final class FleetEnums {
    private FleetEnums() {}
    public enum VehicleType { TRUCK, VAN, CONTAINER, MOTORBIKE }
    public enum VehicleStatus { AVAILABLE, ASSIGNED, IN_TRANSIT, MAINTENANCE, INACTIVE }
    public enum DriverStatus { AVAILABLE, ON_TRIP, OFF_DUTY, INACTIVE }
}
