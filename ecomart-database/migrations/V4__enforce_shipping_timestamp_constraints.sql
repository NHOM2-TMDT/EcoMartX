-- checksum: 993c207002b9c17649b771d4db9df557
-- ============================================================================
-- EcoMart — V4__enforce_shipping_timestamp_constraints.sql
--
-- Phase 2 (Shipping): service đã chỉ cho phép DELIVERED -> COMPLETED
-- (OrderStatus: PENDING -> CONFIRMED -> SHIPPING -> DELIVERED -> COMPLETED,
--  nhánh DELIVERY_FAILED -> SHIPPING giao lại). V3 đã drop 2 CHECK này vì
-- Phase 1 vẫn còn flow CONFIRMED -> COMPLETED; giờ thêm lại để đảm bảo đơn
-- hoàn tất luôn có đủ shipped_at/delivered_at (timeline/audit).
--
-- Backfill + preflight (P0 fix): migration phải deploy-safe cho dữ liệu cũ.
-- Đơn COMPLETED có completed_at (flow CONFIRMED -> COMPLETED trước Phase 2)
-- được gán mốc completed_at; mọi trạng thái vận chuyển còn thiếu timestamp sẽ
-- bị preflight báo rõ số lượng và rollback — không để ADD CONSTRAINT fail mù mờ.
--
-- Cách chạy: psql -v ON_ERROR_STOP=1 -d <db> -f V4__enforce_shipping_timestamp_constraints.sql
-- ============================================================================

BEGIN;

-- ============ BEGIN HASHED ============

-- 1) Backfill hợp lệ: đơn COMPLETED cũ thiếu timestamp giao vận được gán mốc
--    completed_at (giữ shipped_at/delivered_at hiện có nếu đã được set).
UPDATE orders
SET shipped_at = COALESCE(shipped_at, completed_at),
    delivered_at = COALESCE(delivered_at, completed_at)
WHERE status = 'COMPLETED'
  AND completed_at IS NOT NULL
  AND (shipped_at IS NULL OR delivered_at IS NULL);

-- 2) Preflight: các trạng thái vận chuyển không thể tự suy mốc timestamp
--    (SHIPPING/DELIVERED/DELIVERY_FAILED thiếu shipped_at, DELIVERED/COMPLETED
--    thiếu delivered_at — dữ liệu lỗi từ dev/manual). Báo rõ số lượng từng
--    nhóm rồi rollback toàn bộ; operator sửa dữ liệu và chạy lại V4.
DO $$
DECLARE
    n_shipping_missing_shipped     INTEGER;
    n_delivered_missing_shipped    INTEGER;
    n_failed_missing_shipped       INTEGER;
    n_delivered_missing_delivered  INTEGER;
    n_completed_missing_delivered  INTEGER;
BEGIN
    SELECT count(*) INTO n_shipping_missing_shipped
    FROM orders WHERE status = 'SHIPPING' AND shipped_at IS NULL;

    SELECT count(*) INTO n_delivered_missing_shipped
    FROM orders WHERE status = 'DELIVERED' AND shipped_at IS NULL;

    SELECT count(*) INTO n_failed_missing_shipped
    FROM orders WHERE status = 'DELIVERY_FAILED' AND shipped_at IS NULL;

    SELECT count(*) INTO n_delivered_missing_delivered
    FROM orders WHERE status = 'DELIVERED' AND delivered_at IS NULL;

    SELECT count(*) INTO n_completed_missing_delivered
    FROM orders WHERE status = 'COMPLETED' AND delivered_at IS NULL;

    IF n_shipping_missing_shipped > 0
       OR n_delivered_missing_shipped > 0
       OR n_failed_missing_shipped > 0
       OR n_delivered_missing_delivered > 0
       OR n_completed_missing_delivered > 0 THEN
        RAISE EXCEPTION
            'V4 preflight fail: % đơn SHIPPING, % đơn DELIVERED, % đơn DELIVERY_FAILED thiếu shipped_at; % đơn DELIVERED, % đơn COMPLETED thiếu delivered_at (COMPLETED thiếu completed_at thì không thể backfill). Sửa dữ liệu rồi chạy lại V4.',
            n_shipping_missing_shipped,
            n_delivered_missing_shipped,
            n_failed_missing_shipped,
            n_delivered_missing_delivered,
            n_completed_missing_delivered;
    END IF;
END $$;

-- 3) Thêm lại 2 CHECK — preflight phía trên đảm bảo dữ liệu đã đủ timestamp
--    nên ADD CONSTRAINT không thể fail vì dữ liệu cũ.
-- shipped_at bắt buộc kể từ khi bàn giao nhà vận chuyển và GIỮ NGUYÊN khi đơn
-- chuyển qua DELIVERED/COMPLETED (không xóa timestamp khi hoàn tất).
ALTER TABLE orders DROP CONSTRAINT IF EXISTS ck_orders_shipped_data;
ALTER TABLE orders
    ADD CONSTRAINT ck_orders_shipped_data CHECK (
        (status IN ('SHIPPING', 'DELIVERED', 'DELIVERY_FAILED', 'COMPLETED') AND shipped_at IS NOT NULL)
        OR (status NOT IN ('SHIPPING', 'DELIVERED', 'DELIVERY_FAILED', 'COMPLETED') AND shipped_at IS NULL)
    );

-- delivered_at bắt buộc khi DELIVERED và GIỮ NGUYÊN khi chuyển sang COMPLETED
ALTER TABLE orders DROP CONSTRAINT IF EXISTS ck_orders_delivered_data;
ALTER TABLE orders
    ADD CONSTRAINT ck_orders_delivered_data CHECK (
        (status IN ('DELIVERED', 'COMPLETED') AND delivered_at IS NOT NULL)
        OR (status NOT IN ('DELIVERED', 'COMPLETED') AND delivered_at IS NULL)
    );

-- ============ END HASHED ============

CREATE TABLE IF NOT EXISTS schema_migrations (
    version VARCHAR(50) PRIMARY KEY,
    checksum VARCHAR(64),
    applied_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

INSERT INTO schema_migrations (version, checksum)
VALUES ('V4', '993c207002b9c17649b771d4db9df557')
ON CONFLICT (version) DO NOTHING;

COMMIT;