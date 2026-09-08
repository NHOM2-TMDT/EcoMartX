-- checksum: fa612c1b64e0fd886107adcfd50edbf1
-- ============================================================================
-- EcoMart — V2__return_warranty_shipping.sql
-- Mở rộng data model cho Return / Warranty / Shipping theo
-- docs/08_Return_Warranty_Shipping_Specification.md (Phase 1).
--
-- CHẠY DUY NHẤT trên:
--   * DB mới đã chạy V1 (V1 -> V2)
--   * DB hiện hữu tạo bởi ddl-auto=update / DDL cũ — CHỈ chạy V2, KHÔNG bao
--     giờ chạy V1 (V1 là baseline cho DB mới; V2 sẽ tự stamp V1 vào
--     schema_migrations với checksum 'baseline-stamp').
--
-- Script dùng DROP CONSTRAINT IF EXISTS để chạy an toàn và tự ghi nhận
-- version đã áp dụng vào bảng schema_migrations (version/checksum/applied_at).
--
-- Cách chạy: psql -v ON_ERROR_STOP=1 -d <db> -f V2__return_warranty_shipping.sql
-- ============================================================================

-- ============ BEGIN HASHED ============

BEGIN;

-- Bảng ghi nhận migration đã áp dụng (tạo trước, IF NOT EXISTS cho DB hiện
-- hữu chưa từng chạy V1). Mục đích: đối chiếu checksum script với DB thật và
-- phân biệt DB mới (V1 = checksum thật) với DB cũ (V1 = 'baseline-stamp' —
-- chạy nhầm V1 lên DB cũ bị chặn bởi checklist trong migrations/README.md).
CREATE TABLE IF NOT EXISTS schema_migrations (
    version VARCHAR(50) PRIMARY KEY,
    checksum VARCHAR(64),
    applied_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- ----------------------------------------------------------------------------
-- 1. Products: cấu hình bảo hành (WAR-01, doc 08 §5.2)
-- ----------------------------------------------------------------------------

ALTER TABLE products ADD COLUMN warranty_enabled BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE products ADD COLUMN warranty_period_days INTEGER;

-- period bắt buộc > 0 khi enabled; khi disabled để NULL (service chuẩn hóa)
ALTER TABLE products
    ADD CONSTRAINT ck_products_warranty_period
    CHECK (NOT warranty_enabled OR (warranty_period_days IS NOT NULL AND warranty_period_days > 0));

-- ----------------------------------------------------------------------------
-- 2. Orders: subtotal/shipping fee/ETA + timestamps vận chuyển (SHIP-07)
-- ----------------------------------------------------------------------------

ALTER TABLE orders ADD COLUMN subtotal_amount NUMERIC(14, 2) NOT NULL DEFAULT 0;
ALTER TABLE orders ADD COLUMN shipping_fee NUMERIC(14, 2) NOT NULL DEFAULT 0;
ALTER TABLE orders ADD COLUMN estimated_delivery_at TIMESTAMPTZ;
ALTER TABLE orders ADD COLUMN shipped_at TIMESTAMPTZ;
ALTER TABLE orders ADD COLUMN delivered_at TIMESTAMPTZ;

-- Backfill dữ liệu cũ: subtotal = total cũ, shipping_fee = 0 (doc 08 §5.2).
-- Guard WHERE giúp script idempotent nếu chạy lại.
UPDATE orders
SET subtotal_amount = total_amount, shipping_fee = 0
WHERE subtotal_amount = 0 AND shipping_fee = 0;

-- ----------------------------------------------------------------------------
-- 3. Orders: cập nhật CHECK constraints theo 7 trạng thái (doc 08 §4.1)
-- ----------------------------------------------------------------------------

ALTER TABLE orders DROP CONSTRAINT IF EXISTS ck_orders_status;
ALTER TABLE orders
    ADD CONSTRAINT ck_orders_status
    CHECK (status IN ('PENDING', 'CONFIRMED', 'SHIPPING', 'DELIVERED', 'DELIVERY_FAILED', 'COMPLETED', 'CANCELLED'));

-- P0 fix: constraint cũ chỉ cho phép confirmed_at với CONFIRMED/COMPLETED.
-- Phải drop và tạo lại để SHIPPING/DELIVERED/DELIVERY_FAILED/COMPLETED đều
-- hợp lệ với confirmed_at (đơn đã xác nhận thì vẫn giữ confirmed_at khi
-- chuyển qua vận chuyển).
ALTER TABLE orders DROP CONSTRAINT IF EXISTS ck_orders_confirmed_data;
ALTER TABLE orders
    ADD CONSTRAINT ck_orders_confirmed_data CHECK (
        (status IN ('CONFIRMED', 'SHIPPING', 'DELIVERED', 'DELIVERY_FAILED', 'COMPLETED') AND confirmed_at IS NOT NULL)
        OR (status NOT IN ('CONFIRMED', 'SHIPPING', 'DELIVERED', 'DELIVERY_FAILED', 'COMPLETED') AND confirmed_at IS NULL)
    );

-- shipped_at bắt buộc kể từ khi bàn giao nhà vận chuyển và GIỮ NGUYÊN khi đơn
-- chuyển qua DELIVERED/COMPLETED (P0 fix: không được xóa timestamp khi hoàn tất
-- — timeline/audit frontend cần shipped_at/delivered_at còn nguyên).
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

-- ----------------------------------------------------------------------------
-- 4. Bảng mới: shipments (thuộc Order, có shipment_type — nguồn chân lý
--    replacement nằm ở return_requests/warranty_requests.replacement_shipment_id)
-- ----------------------------------------------------------------------------

CREATE TABLE shipments (
    id BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    order_id BIGINT NOT NULL REFERENCES orders(id),
    shipment_type VARCHAR(20) NOT NULL DEFAULT 'DELIVERY',
    provider VARCHAR(20) NOT NULL,
    tracking_code VARCHAR(100),
    shipping_fee NUMERIC(14, 2) NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL,
    estimated_delivery_at TIMESTAMPTZ,
    shipped_at TIMESTAMPTZ,
    delivered_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_shipments_shipment_type CHECK (shipment_type IN ('DELIVERY', 'REPLACEMENT')),
    CONSTRAINT ck_shipments_provider CHECK (provider IN ('MOCK')),
    CONSTRAINT ck_shipments_status CHECK (status IN ('CREATED', 'SHIPPED', 'DELIVERED', 'DELIVERY_FAILED', 'CANCELLED')),
    -- PostgreSQL coi NULL là khác nhau trong UNIQUE, nên nhiều shipment chưa
    -- có tracking vẫn được phép; khi tracking_code có giá trị thì unique.
    CONSTRAINT uq_shipments_provider_tracking UNIQUE (provider, tracking_code)
);
CREATE INDEX ix_shipments_order_status ON shipments (order_id, status);
CREATE INDEX ix_shipments_provider_tracking ON shipments (provider, tracking_code);

-- ----------------------------------------------------------------------------
-- 5. return_requests & warranty_requests
-- ----------------------------------------------------------------------------

CREATE TABLE return_requests (
    id BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    order_item_id BIGINT NOT NULL REFERENCES order_items(id),
    user_id BIGINT NOT NULL REFERENCES users(id),
    requested_quantity INTEGER NOT NULL,
    reason VARCHAR(30) NOT NULL,
    description TEXT,
    status VARCHAR(20) NOT NULL,
    decision_note TEXT,
    return_tracking_code VARCHAR(100),
    requested_at TIMESTAMPTZ NOT NULL,
    approved_at TIMESTAMPTZ,
    received_at TIMESTAMPTZ,
    resolved_at TIMESTAMPTZ,
    stock_restored_at TIMESTAMPTZ,
    replacement_shipment_id BIGINT REFERENCES shipments(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_return_requests_quantity CHECK (requested_quantity > 0),
    -- PROVISIONAL enum (doc 08 §10.1) — thay đổi qua migration versioned
    CONSTRAINT ck_return_requests_reason CHECK (
        reason IN ('WRONG_ITEM', 'DAMAGED', 'DEFECTIVE', 'NOT_AS_DESCRIBED', 'CHANGE_MIND', 'OTHER')
    ),
    CONSTRAINT ck_return_requests_status CHECK (
        status IN ('REQUESTED', 'APPROVED', 'REJECTED', 'RETURNING', 'RECEIVED', 'REFUNDED', 'REPLACED')
    )
);
CREATE INDEX ix_return_requests_order_item_status ON return_requests (order_item_id, status);
CREATE INDEX ix_return_requests_user_requested_at ON return_requests (user_id, requested_at);

CREATE TABLE warranty_requests (
    id BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    order_item_id BIGINT NOT NULL REFERENCES order_items(id),
    user_id BIGINT NOT NULL REFERENCES users(id),
    description TEXT NOT NULL,
    status VARCHAR(20) NOT NULL,
    outcome VARCHAR(20),
    decision_note TEXT,
    processing_note TEXT,
    requested_at TIMESTAMPTZ NOT NULL,
    approved_at TIMESTAMPTZ,
    received_at TIMESTAMPTZ,
    resolved_at TIMESTAMPTZ,
    replacement_shipment_id BIGINT REFERENCES shipments(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_warranty_requests_status CHECK (
        status IN ('REQUESTED', 'APPROVED', 'REJECTED', 'RECEIVED', 'PROCESSING', 'COMPLETED')
    ),
    CONSTRAINT ck_warranty_requests_outcome CHECK (outcome IS NULL OR outcome IN ('REPAIR', 'REPLACE', 'REJECT'))
);
CREATE INDEX ix_warranty_requests_order_item_status ON warranty_requests (order_item_id, status);
CREATE INDEX ix_warranty_requests_user_requested_at ON warranty_requests (user_id, requested_at);
-- WAR-05: tối đa 1 warranty request ĐANG MỞ cho mỗi order_item
CREATE UNIQUE INDEX ux_warranty_requests_one_open_per_item
    ON warranty_requests (order_item_id)
    WHERE status IN ('REQUESTED', 'APPROVED', 'RECEIVED', 'PROCESSING');

-- ----------------------------------------------------------------------------
-- 6. evidence_images (dùng chung Return/Warranty, storage_key unique toàn
--    hệ thống — media service Phase 3 cấp key)
-- ----------------------------------------------------------------------------

CREATE TABLE evidence_images (
    id BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    storage_key VARCHAR(255) NOT NULL UNIQUE,
    url VARCHAR(2048) NOT NULL,
    request_type VARCHAR(20) NOT NULL,
    return_request_id BIGINT REFERENCES return_requests(id),
    warranty_request_id BIGINT REFERENCES warranty_requests(id),
    display_order INTEGER NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_evidence_images_request_type CHECK (request_type IN ('RETURN', 'WARRANTY')),
    -- Đúng một parent theo request_type (portable, không dùng num_nonnulls)
    CONSTRAINT ck_evidence_images_parent CHECK (
        (request_type = 'RETURN' AND return_request_id IS NOT NULL AND warranty_request_id IS NULL)
        OR (request_type = 'WARRANTY' AND warranty_request_id IS NOT NULL AND return_request_id IS NULL)
    )
);
CREATE INDEX ix_evidence_images_return_request ON evidence_images (return_request_id);
CREATE INDEX ix_evidence_images_warranty_request ON evidence_images (warranty_request_id);

-- ----------------------------------------------------------------------------
-- 7. refunds (manual refund, tách khỏi payment_transactions — doc 08 §1.2)
-- ----------------------------------------------------------------------------

CREATE TABLE refunds (
    id BIGINT GENERATED BY DEFAULT AS IDENTITY PRIMARY KEY,
    return_request_id BIGINT NOT NULL UNIQUE REFERENCES return_requests(id),
    amount NUMERIC(14, 2) NOT NULL,
    status VARCHAR(20) NOT NULL,
    method VARCHAR(20) NOT NULL,
    external_reference VARCHAR(100),
    note TEXT,
    processed_by_user_id BIGINT REFERENCES users(id),
    processed_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_refunds_amount CHECK (amount > 0),
    CONSTRAINT ck_refunds_status CHECK (status IN ('PENDING', 'COMPLETED', 'FAILED')),
    -- PROVISIONAL enum (doc 08 §10.3)
    CONSTRAINT ck_refunds_method CHECK (method IN ('CASH', 'BANK_TRANSFER'))
);
CREATE INDEX ix_refunds_return_request_id ON refunds (return_request_id);

-- ----------------------------------------------------------------------------
-- 8. Chuẩn hóa kiểu tiền về NUMERIC(14,2) cho các cột đã chốt (Phase 1)
--
-- DB tạo bởi ddl-auto cũ có thể vẫn là NUMERIC(12,2) (orders.total_amount,
-- order_items.unit_price/line_total, payment_transactions.amount) hoặc
-- NUMERIC(15,2) (products.selling_price/original_price). Preflight kiểm tra
-- không có giá trị vượt giới hạn NUMERIC(14,2) rồi mới ALTER; cột đã đúng
-- kiểu (14,2) sẽ bị bỏ qua nên script idempotent.
-- ----------------------------------------------------------------------------

DO $$
DECLARE
    r record;
    bad_count BIGINT;
BEGIN
    FOR r IN
        SELECT table_name, column_name
        FROM information_schema.columns
        WHERE table_schema = current_schema()
          AND data_type = 'numeric'
          AND (table_name, column_name) IN (
              ('orders', 'total_amount'),
              ('order_items', 'unit_price'),
              ('order_items', 'line_total'),
              ('payment_transactions', 'amount'),
              ('products', 'selling_price'),
              ('products', 'original_price')
          )
          AND NOT (numeric_precision = 14 AND numeric_scale = 2)
    LOOP
        -- Giới hạn NUMERIC(14,2): tối đa 999999999999.99 và tối đa 2 số thập phân
        EXECUTE format(
            'SELECT COUNT(*) FROM %I WHERE %I IS NOT NULL AND (ABS(%I) >= 1000000000000 OR ROUND(%I, 2) <> %I)',
            r.table_name, r.column_name, r.column_name, r.column_name, r.column_name
        ) INTO bad_count;
        IF bad_count > 0 THEN
            RAISE EXCEPTION 'Preflight thất bại: %.% có % giá trị vượt giới hạn NUMERIC(14,2) (tối đa 999999999999.99, tối đa 2 số thập phân)',
                r.table_name, r.column_name, bad_count;
        END IF;
        EXECUTE format('ALTER TABLE %I ALTER COLUMN %I TYPE NUMERIC(14, 2)', r.table_name, r.column_name);
    END LOOP;
END
$$;

-- ============ END HASHED ============

-- Bookkeeping (ngoài vùng checksum): ghi nhận version đã áp dụng.
--   * DB mới: V1 đã được V1__baseline.sql ghi với checksum thật → ON CONFLICT
--     DO NOTHING giữ nguyên bản ghi đó.
--   * DB hiện hữu (chưa từng chạy V1): stamp V1 baseline với checksum
--     'baseline-stamp' để đánh dấu schema cũ tạo bởi ddl-auto/Hibernate.
INSERT INTO schema_migrations (version, checksum)
VALUES
    ('V1', 'baseline-stamp'),
    ('V2', 'fa612c1b64e0fd886107adcfd50edbf1')
ON CONFLICT (version) DO NOTHING;

COMMIT;