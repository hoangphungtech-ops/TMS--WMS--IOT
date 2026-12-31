-- Track ownership of a reservation per outbound order line.
-- Existing PICKING/PACKED orders have no reservation under the old implementation.
-- Leave them at zero so they may be cancelled and recreated, never consume another order's hold.
ALTER TABLE warehouse_order_lines
    ADD COLUMN reserved_qty DECIMAL(15, 3) NOT NULL DEFAULT 0.000,
    ADD CONSTRAINT chk_order_line_reserved_range
        CHECK (reserved_qty >= 0 AND reserved_qty <= expected_qty);
