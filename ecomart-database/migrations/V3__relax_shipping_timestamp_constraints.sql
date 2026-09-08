-- checksum: e7cc071e250724dea8d102bd1e15ca9c
-- ============================================================================
-- EcoMart — V3__relax_shipping_timestamp_constraints.sql
--
-- Compatibility migration for Phase 1. V2 introduced shipment timestamps, but
-- the current service still supports CONFIRMED -> COMPLETED. Enforcing
-- shipped_at/delivered_at before Phase 2 would break that production flow.
--
-- Phase 2 must re-add the timestamp constraints in a new immutable migration
-- only after it implements SHIPPING -> DELIVERED -> COMPLETED transitions.
-- ============================================================================

BEGIN;

-- ============ BEGIN HASHED ============

ALTER TABLE orders DROP CONSTRAINT IF EXISTS ck_orders_shipped_data;
ALTER TABLE orders DROP CONSTRAINT IF EXISTS ck_orders_delivered_data;

-- ============ END HASHED ============

CREATE TABLE IF NOT EXISTS schema_migrations (
    version VARCHAR(50) PRIMARY KEY,
    checksum VARCHAR(64),
    applied_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

INSERT INTO schema_migrations (version, checksum)
VALUES ('V3', 'e7cc071e250724dea8d102bd1e15ca9c')
ON CONFLICT (version) DO NOTHING;

COMMIT;
