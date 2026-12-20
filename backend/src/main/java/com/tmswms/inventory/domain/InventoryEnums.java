package com.tmswms.inventory.domain;

public final class InventoryEnums {
    private InventoryEnums() {}

    public enum OrderType { INBOUND, OUTBOUND }
    public enum OrderStatus { DRAFT, RECEIVED, PUTAWAY, PICKING, PACKED, DISPATCHED, CANCELLED }
    public enum OrderLineStatus { PENDING, PARTIAL, COMPLETED }
    public enum TransactionType { RECEIPT, PUTAWAY, PICK, PACK, DISPATCH, TRANSFER, ADJUSTMENT, RETURN }
    public enum TransactionStatus { DRAFT, CONFIRMED, CANCELLED }
}
