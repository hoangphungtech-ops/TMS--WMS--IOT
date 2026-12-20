package com.tmswms.reporting.api;

import java.math.BigDecimal;

public record DashboardSummaryResponse(
        long totalWarehouses,
        long totalBins,
        long totalProducts,
        BigDecimal totalQuantityOnHand,
        long lowStockItems,
        long openWarehouseOrders,
        long totalVehicles,
        long vehiclesInTransit,
        long totalDrivers,
        long activeShipments,
        long deliveredShipments,
        long activeTrips,
        long totalDevices,
        long onlineDevices,
        long openAlerts
) {}
