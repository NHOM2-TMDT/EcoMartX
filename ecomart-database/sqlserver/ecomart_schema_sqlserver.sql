-- ============================================================================
-- EcoMart - Database schema for Microsoft SQL Server 2019+ (T-SQL)
--
-- ⚠️ LEGACY / REFERENCE ONLY — KHÔNG deploy-supported.
-- Engine deploy-support duy nhất của dự án là PostgreSQL (docker-compose).
-- File này giữ làm tài liệu tham chiếu, đồng bộ với schema canonical
-- (nguồn chân lý: JPA entities trong ecomart-backend) nhưng KHÔNG có bản
-- migration versioned cho SQL Server.
-- ============================================================================

IF NOT EXISTS (SELECT 1 FROM sys.schemas WHERE name = N'ecomart')
    EXEC(N'CREATE SCHEMA ecomart');
GO

-- ----------------------------------------------------------------------------
-- 1. Identity & accounts
-- ----------------------------------------------------------------------------

CREATE TABLE ecomart.roles (
    id BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT PK_roles PRIMARY KEY,
    name VARCHAR(50) NOT NULL CONSTRAINT UQ_roles_name UNIQUE,
    description NVARCHAR(255) NULL,
    CONSTRAINT CK_roles_name CHECK (LEN(LTRIM(RTRIM(name))) > 0)
);
GO

CREATE TABLE ecomart.users (
    id BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT PK_users PRIMARY KEY,
    full_name NVARCHAR(100) NOT NULL,
    email VARCHAR(100) NOT NULL CONSTRAINT UQ_users_email UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    phone_number VARCHAR(20) NULL,
    is_active BIT NOT NULL CONSTRAINT DF_users_is_active DEFAULT (1),
    is_email_verified BIT NOT NULL CONSTRAINT DF_users_is_email_verified DEFAULT (0),
    role_id BIGINT NOT NULL,
    auth_provider VARCHAR(20) NOT NULL CONSTRAINT DF_users_auth_provider DEFAULT ('LOCAL'),
    provider_id VARCHAR(100) NULL,
    avatar_url VARCHAR(500) NULL,
    created_at DATETIME2(0) NOT NULL CONSTRAINT DF_users_created_at DEFAULT (SYSUTCDATETIME()),
    updated_at DATETIME2(0) NOT NULL CONSTRAINT DF_users_updated_at DEFAULT (SYSUTCDATETIME()),
    CONSTRAINT FK_users_roles FOREIGN KEY (role_id) REFERENCES ecomart.roles(id),
    CONSTRAINT CK_users_full_name CHECK (LEN(LTRIM(RTRIM(full_name))) > 0),
    CONSTRAINT CK_users_email CHECK (LEN(LTRIM(RTRIM(email))) > 0),
    CONSTRAINT CK_users_auth_provider CHECK (auth_provider IN ('LOCAL', 'GOOGLE', 'FACEBOOK'))
);
GO

CREATE INDEX IX_users_role_id ON ecomart.users (role_id);
GO

CREATE TABLE ecomart.email_verification_tokens (
    id BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT PK_email_verification_tokens PRIMARY KEY,
    email VARCHAR(100) NOT NULL,
    otp_code VARCHAR(6) NOT NULL,
    expires_at DATETIME2(0) NOT NULL,
    is_used BIT NOT NULL CONSTRAINT DF_email_verification_tokens_is_used DEFAULT (0),
    failed_attempts INT NOT NULL CONSTRAINT DF_email_verification_tokens_failed_attempts DEFAULT (0),
    created_at DATETIME2(0) NOT NULL CONSTRAINT DF_email_verification_tokens_created_at DEFAULT (SYSUTCDATETIME())
);
GO

CREATE INDEX IX_email_verification_tokens_email ON ecomart.email_verification_tokens (email);
CREATE INDEX IX_email_verification_tokens_expires_at ON ecomart.email_verification_tokens (expires_at);
GO

CREATE TABLE ecomart.password_reset_tokens (
    id BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT PK_password_reset_tokens PRIMARY KEY,
    user_id BIGINT NOT NULL,
    token VARCHAR(255) NOT NULL CONSTRAINT UQ_password_reset_tokens_token UNIQUE,
    expires_at DATETIME2(0) NOT NULL,
    is_used BIT NOT NULL CONSTRAINT DF_password_reset_tokens_is_used DEFAULT (0),
    failed_attempts INT NOT NULL CONSTRAINT DF_password_reset_tokens_failed_attempts DEFAULT (0),
    created_at DATETIME2(0) NOT NULL CONSTRAINT DF_password_reset_tokens_created_at DEFAULT (SYSUTCDATETIME()),
    CONSTRAINT FK_password_reset_tokens_users FOREIGN KEY (user_id) REFERENCES ecomart.users(id)
);
GO

CREATE INDEX IX_password_reset_tokens_user_id ON ecomart.password_reset_tokens (user_id);
CREATE INDEX IX_password_reset_tokens_expires_at ON ecomart.password_reset_tokens (expires_at);
GO

-- ----------------------------------------------------------------------------
-- 2. Addresses & catalog
-- ----------------------------------------------------------------------------

CREATE TABLE ecomart.addresses (
    id BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT PK_addresses PRIMARY KEY,
    user_id BIGINT NOT NULL,
    recipient_name NVARCHAR(100) NOT NULL,
    recipient_phone VARCHAR(20) NOT NULL,
    address_detail NVARCHAR(255) NOT NULL,
    ward NVARCHAR(100) NULL,
    district NVARCHAR(100) NULL,
    province NVARCHAR(100) NULL,
    is_default BIT NOT NULL CONSTRAINT DF_addresses_is_default DEFAULT (0),
    created_at DATETIME2(0) NOT NULL CONSTRAINT DF_addresses_created_at DEFAULT (SYSUTCDATETIME()),
    updated_at DATETIME2(0) NOT NULL CONSTRAINT DF_addresses_updated_at DEFAULT (SYSUTCDATETIME()),
    CONSTRAINT FK_addresses_users FOREIGN KEY (user_id) REFERENCES ecomart.users(id)
);
GO

CREATE INDEX IX_addresses_user_id ON ecomart.addresses (user_id);
CREATE UNIQUE INDEX UX_addresses_one_default_per_user ON ecomart.addresses (user_id) WHERE is_default = 1;
GO

CREATE TABLE ecomart.categories (
    id BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT PK_categories PRIMARY KEY,
    name NVARCHAR(100) NOT NULL CONSTRAINT UQ_categories_name UNIQUE,
    description NVARCHAR(255) NULL,
    is_active BIT NOT NULL CONSTRAINT DF_categories_is_active DEFAULT (1),
    created_at DATETIME2(0) NOT NULL CONSTRAINT DF_categories_created_at DEFAULT (SYSUTCDATETIME()),
    updated_at DATETIME2(0) NOT NULL CONSTRAINT DF_categories_updated_at DEFAULT (SYSUTCDATETIME())
);
GO

CREATE TABLE ecomart.brands (
    id BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT PK_brands PRIMARY KEY,
    name NVARCHAR(100) NOT NULL CONSTRAINT UQ_brands_name UNIQUE,
    description NVARCHAR(255) NULL,
    is_active BIT NOT NULL CONSTRAINT DF_brands_is_active DEFAULT (1),
    created_at DATETIME2(0) NOT NULL CONSTRAINT DF_brands_created_at DEFAULT (SYSUTCDATETIME()),
    updated_at DATETIME2(0) NOT NULL CONSTRAINT DF_brands_updated_at DEFAULT (SYSUTCDATETIME())
);
GO

CREATE TABLE ecomart.certifications (
    id BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT PK_certifications PRIMARY KEY,
    name NVARCHAR(100) NOT NULL CONSTRAINT UQ_certifications_name UNIQUE,
    description NVARCHAR(255) NULL,
    icon_url VARCHAR(255) NULL,
    is_active BIT NOT NULL CONSTRAINT DF_certifications_is_active DEFAULT (1),
    created_at DATETIME2(0) NOT NULL CONSTRAINT DF_certifications_created_at DEFAULT (SYSUTCDATETIME()),
    updated_at DATETIME2(0) NOT NULL CONSTRAINT DF_certifications_updated_at DEFAULT (SYSUTCDATETIME())
);
GO

CREATE TABLE ecomart.products (
    id BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT PK_products PRIMARY KEY,
    category_id BIGINT NOT NULL,
    brand_id BIGINT NOT NULL,
    name NVARCHAR(255) NOT NULL,
    description NVARCHAR(MAX) NULL,
    selling_price DECIMAL(14,2) NOT NULL,
    original_price DECIMAL(14,2) NULL,
    eco_score INT NULL,
    material_info NVARCHAR(255) NULL,
    is_visible BIT NOT NULL CONSTRAINT DF_products_is_visible DEFAULT (1),
    warranty_enabled BIT NOT NULL CONSTRAINT DF_products_warranty_enabled DEFAULT (0),
    warranty_period_days INT NULL,
    created_at DATETIME2(0) NOT NULL CONSTRAINT DF_products_created_at DEFAULT (SYSUTCDATETIME()),
    updated_at DATETIME2(0) NOT NULL CONSTRAINT DF_products_updated_at DEFAULT (SYSUTCDATETIME()),
    CONSTRAINT FK_products_categories FOREIGN KEY (category_id) REFERENCES ecomart.categories(id),
    CONSTRAINT FK_products_brands FOREIGN KEY (brand_id) REFERENCES ecomart.brands(id),
    CONSTRAINT CK_products_selling_price CHECK (selling_price >= 0),
    CONSTRAINT CK_products_eco_score CHECK (eco_score IS NULL OR eco_score BETWEEN 1 AND 5),
    CONSTRAINT CK_products_warranty_period CHECK (warranty_enabled = 0 OR (warranty_period_days IS NOT NULL AND warranty_period_days > 0))
);
GO

CREATE INDEX IX_products_category_visible ON ecomart.products (category_id, is_visible);
CREATE INDEX IX_products_brand_visible ON ecomart.products (brand_id, is_visible);
GO

CREATE TABLE ecomart.product_images (
    id BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT PK_product_images PRIMARY KEY,
    product_id BIGINT NOT NULL,
    image_url VARCHAR(255) NOT NULL,
    is_primary BIT NOT NULL CONSTRAINT DF_product_images_is_primary DEFAULT (0),
    display_order INT NOT NULL CONSTRAINT DF_product_images_display_order DEFAULT (0),
    created_at DATETIME2(0) NOT NULL CONSTRAINT DF_product_images_created_at DEFAULT (SYSUTCDATETIME()),
    CONSTRAINT FK_product_images_products FOREIGN KEY (product_id) REFERENCES ecomart.products(id),
    CONSTRAINT CK_product_images_display_order CHECK (display_order >= 0)
);
GO

CREATE INDEX IX_product_images_product_order ON ecomart.product_images (product_id, display_order);
CREATE UNIQUE INDEX UX_product_images_one_primary_per_product ON ecomart.product_images (product_id) WHERE is_primary = 1;
GO

CREATE TABLE ecomart.product_certifications (
    product_id BIGINT NOT NULL,
    certification_id BIGINT NOT NULL,
    CONSTRAINT PK_product_certifications PRIMARY KEY (product_id, certification_id),
    CONSTRAINT FK_product_certifications_products FOREIGN KEY (product_id) REFERENCES ecomart.products(id),
    CONSTRAINT FK_product_certifications_certifications FOREIGN KEY (certification_id) REFERENCES ecomart.certifications(id)
);
GO

CREATE INDEX IX_product_certifications_certification_id ON ecomart.product_certifications (certification_id);
GO

CREATE TABLE ecomart.inventories (
    id BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT PK_inventories PRIMARY KEY,
    product_id BIGINT NOT NULL CONSTRAINT UQ_inventories_product_id UNIQUE,
    quantity INT NOT NULL CONSTRAINT DF_inventories_quantity DEFAULT (0),
    updated_at DATETIME2(0) NOT NULL CONSTRAINT DF_inventories_updated_at DEFAULT (SYSUTCDATETIME()),
    CONSTRAINT FK_inventories_products FOREIGN KEY (product_id) REFERENCES ecomart.products(id),
    CONSTRAINT CK_inventories_quantity CHECK (quantity >= 0)
);
GO

-- ----------------------------------------------------------------------------
-- 3. Cart & orders
-- ----------------------------------------------------------------------------

CREATE TABLE ecomart.carts (
    id BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT PK_carts PRIMARY KEY,
    user_id BIGINT NOT NULL CONSTRAINT UQ_carts_user_id UNIQUE,
    created_at DATETIME2(0) NOT NULL CONSTRAINT DF_carts_created_at DEFAULT (SYSUTCDATETIME()),
    updated_at DATETIME2(0) NOT NULL CONSTRAINT DF_carts_updated_at DEFAULT (SYSUTCDATETIME()),
    CONSTRAINT FK_carts_users FOREIGN KEY (user_id) REFERENCES ecomart.users(id)
);
GO

CREATE TABLE ecomart.cart_items (
    id BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT PK_cart_items PRIMARY KEY,
    cart_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    quantity INT NOT NULL,
    created_at DATETIME2(0) NOT NULL CONSTRAINT DF_cart_items_created_at DEFAULT (SYSUTCDATETIME()),
    updated_at DATETIME2(0) NOT NULL CONSTRAINT DF_cart_items_updated_at DEFAULT (SYSUTCDATETIME()),
    CONSTRAINT FK_cart_items_carts FOREIGN KEY (cart_id) REFERENCES ecomart.carts(id) ON DELETE CASCADE,
    CONSTRAINT FK_cart_items_products FOREIGN KEY (product_id) REFERENCES ecomart.products(id),
    CONSTRAINT UQ_cart_items_cart_product UNIQUE (cart_id, product_id),
    CONSTRAINT CK_cart_items_quantity CHECK (quantity > 0)
);
GO

CREATE INDEX IX_cart_items_cart_id ON ecomart.cart_items (cart_id);
CREATE INDEX IX_cart_items_product_id ON ecomart.cart_items (product_id);
GO

CREATE TABLE ecomart.orders (
    id BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT PK_orders PRIMARY KEY,
    user_id BIGINT NOT NULL,
    order_code VARCHAR(50) NOT NULL CONSTRAINT UQ_orders_order_code UNIQUE,
    status VARCHAR(20) NOT NULL,
    payment_method VARCHAR(20) NOT NULL,
    payment_status VARCHAR(20) NOT NULL,
    total_amount DECIMAL(14,2) NOT NULL,
    subtotal_amount DECIMAL(14,2) NOT NULL CONSTRAINT DF_orders_subtotal_amount DEFAULT (0),
    shipping_fee DECIMAL(14,2) NOT NULL CONSTRAINT DF_orders_shipping_fee DEFAULT (0),
    estimated_delivery_at DATETIME2(0) NULL,
    shipped_at DATETIME2(0) NULL,
    delivered_at DATETIME2(0) NULL,
    recipient_name NVARCHAR(255) NOT NULL,
    recipient_phone VARCHAR(20) NOT NULL,
    delivery_address NVARCHAR(500) NOT NULL,
    cancellation_reason NVARCHAR(MAX) NULL,
    ordered_at DATETIME2(0) NOT NULL CONSTRAINT DF_orders_ordered_at DEFAULT (SYSUTCDATETIME()),
    confirmed_at DATETIME2(0) NULL,
    completed_at DATETIME2(0) NULL,
    cancelled_at DATETIME2(0) NULL,
    paid_at DATETIME2(0) NULL,
    CONSTRAINT FK_orders_users FOREIGN KEY (user_id) REFERENCES ecomart.users(id),
    CONSTRAINT CK_orders_status CHECK (status IN ('PENDING', 'CONFIRMED', 'SHIPPING', 'DELIVERED', 'DELIVERY_FAILED', 'COMPLETED', 'CANCELLED')),
    CONSTRAINT CK_orders_payment_method CHECK (payment_method IN ('COD', 'VNPAY', 'SEPAY')),
    CONSTRAINT CK_orders_payment_status CHECK (payment_status IN ('UNPAID', 'PAID', 'FAILED', 'REFUNDED')),
    CONSTRAINT CK_orders_cancelled_data CHECK (
        (status = 'CANCELLED' AND cancelled_at IS NOT NULL AND cancellation_reason IS NOT NULL)
        OR (status <> 'CANCELLED' AND cancelled_at IS NULL AND cancellation_reason IS NULL)
    ),
    CONSTRAINT CK_orders_confirmed_data CHECK (
        (status IN ('CONFIRMED', 'SHIPPING', 'DELIVERED', 'DELIVERY_FAILED', 'COMPLETED') AND confirmed_at IS NOT NULL)
        OR (status NOT IN ('CONFIRMED', 'SHIPPING', 'DELIVERED', 'DELIVERY_FAILED', 'COMPLETED') AND confirmed_at IS NULL)
    ),
    CONSTRAINT CK_orders_completed_data CHECK (
        (status = 'COMPLETED' AND completed_at IS NOT NULL)
        OR (status <> 'COMPLETED' AND completed_at IS NULL)
    ),
    -- Phase 2 (V4): shipped_at bắt buộc kể từ bàn giao vận chuyển và GIỮ
    -- NGUYÊN khi đơn chuyển qua DELIVERED/COMPLETED.
    CONSTRAINT CK_orders_shipped_data CHECK (
        (status IN ('SHIPPING', 'DELIVERED', 'DELIVERY_FAILED', 'COMPLETED') AND shipped_at IS NOT NULL)
        OR (status NOT IN ('SHIPPING', 'DELIVERED', 'DELIVERY_FAILED', 'COMPLETED') AND shipped_at IS NULL)
    ),
    CONSTRAINT CK_orders_delivered_data CHECK (
        (status IN ('DELIVERED', 'COMPLETED') AND delivered_at IS NOT NULL)
        OR (status NOT IN ('DELIVERED', 'COMPLETED') AND delivered_at IS NULL)
    )
);
GO

CREATE INDEX IX_orders_user_id_ordered_at ON ecomart.orders (user_id, ordered_at DESC);
CREATE INDEX IX_orders_status_ordered_at ON ecomart.orders (status, ordered_at DESC);
CREATE INDEX IX_orders_order_code ON ecomart.orders (order_code);
GO

CREATE TABLE ecomart.order_items (
    id BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT PK_order_items PRIMARY KEY,
    order_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    product_name NVARCHAR(255) NOT NULL,
    unit_price DECIMAL(14,2) NOT NULL,
    quantity INT NOT NULL,
    line_total DECIMAL(14,2) NOT NULL,
    CONSTRAINT FK_order_items_orders FOREIGN KEY (order_id) REFERENCES ecomart.orders(id),
    CONSTRAINT FK_order_items_products FOREIGN KEY (product_id) REFERENCES ecomart.products(id),
    CONSTRAINT CK_order_items_unit_price CHECK (unit_price >= 0),
    CONSTRAINT CK_order_items_quantity CHECK (quantity > 0)
);
GO

CREATE INDEX IX_order_items_order_id ON ecomart.order_items (order_id);
CREATE INDEX IX_order_items_product_id ON ecomart.order_items (product_id);
GO

CREATE TABLE ecomart.payment_transactions (
    id BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT PK_payment_transactions PRIMARY KEY,
    order_id BIGINT NOT NULL,
    payment_ref VARCHAR(64) NOT NULL CONSTRAINT UQ_payment_transactions_payment_ref UNIQUE,
    gateway VARCHAR(20) NOT NULL,
    amount DECIMAL(14,2) NOT NULL,
    gateway_transaction_no VARCHAR(100) NULL,
    status VARCHAR(20) NOT NULL,
    raw_response NVARCHAR(MAX) NULL,
    created_at DATETIME2(0) NOT NULL CONSTRAINT DF_payment_transactions_created_at DEFAULT (SYSUTCDATETIME()),
    updated_at DATETIME2(0) NOT NULL CONSTRAINT DF_payment_transactions_updated_at DEFAULT (SYSUTCDATETIME()),
    CONSTRAINT FK_payment_transactions_orders FOREIGN KEY (order_id) REFERENCES ecomart.orders(id),
    CONSTRAINT UQ_payment_tx_gateway_no UNIQUE (gateway, gateway_transaction_no),
    CONSTRAINT CK_payment_transactions_gateway CHECK (gateway IN ('VNPAY', 'SEPAY')),
    CONSTRAINT CK_payment_transactions_status CHECK (status IN ('PENDING', 'SUCCESS', 'FAILED'))
);
GO

CREATE INDEX IX_payment_tx_order_id ON ecomart.payment_transactions (order_id);
CREATE INDEX IX_payment_tx_payment_ref ON ecomart.payment_transactions (payment_ref);
CREATE INDEX IX_payment_tx_gateway_no ON ecomart.payment_transactions (gateway, gateway_transaction_no);
GO

-- ----------------------------------------------------------------------------
-- 4. Shipping / Return / Warranty / Refund (Phase 1 — doc 08)
-- ----------------------------------------------------------------------------

CREATE TABLE ecomart.shipments (
    id BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT PK_shipments PRIMARY KEY,
    order_id BIGINT NOT NULL,
    shipment_type VARCHAR(20) NOT NULL CONSTRAINT DF_shipments_shipment_type DEFAULT ('DELIVERY'),
    provider VARCHAR(20) NOT NULL,
    tracking_code VARCHAR(100) NULL,
    shipping_fee DECIMAL(14,2) NOT NULL CONSTRAINT DF_shipments_shipping_fee DEFAULT (0),
    status VARCHAR(20) NOT NULL,
    estimated_delivery_at DATETIME2(0) NULL,
    shipped_at DATETIME2(0) NULL,
    delivered_at DATETIME2(0) NULL,
    created_at DATETIME2(0) NOT NULL CONSTRAINT DF_shipments_created_at DEFAULT (SYSUTCDATETIME()),
    updated_at DATETIME2(0) NOT NULL CONSTRAINT DF_shipments_updated_at DEFAULT (SYSUTCDATETIME()),
    CONSTRAINT FK_shipments_orders FOREIGN KEY (order_id) REFERENCES ecomart.orders(id),
    CONSTRAINT CK_shipments_shipment_type CHECK (shipment_type IN ('DELIVERY', 'REPLACEMENT')),
    CONSTRAINT CK_shipments_provider CHECK (provider IN ('MOCK')),
    CONSTRAINT CK_shipments_status CHECK (status IN ('CREATED', 'SHIPPED', 'DELIVERED', 'DELIVERY_FAILED', 'CANCELLED')),
    -- Lưu ý: SQL Server coi NULL bằng nhau trong unique index nên chỉ cho 1
    -- shipment/provider chưa có tracking — chấp nhận được ở mức reference.
    CONSTRAINT UQ_shipments_provider_tracking UNIQUE (provider, tracking_code)
);
GO

CREATE INDEX IX_shipments_order_status ON ecomart.shipments (order_id, status);
CREATE INDEX IX_shipments_provider_tracking ON ecomart.shipments (provider, tracking_code);
GO

CREATE TABLE ecomart.return_requests (
    id BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT PK_return_requests PRIMARY KEY,
    order_item_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    requested_quantity INT NOT NULL,
    reason VARCHAR(30) NOT NULL,
    description NVARCHAR(MAX) NULL,
    status VARCHAR(20) NOT NULL,
    decision_note NVARCHAR(MAX) NULL,
    return_tracking_code VARCHAR(100) NULL,
    requested_at DATETIME2(0) NOT NULL,
    approved_at DATETIME2(0) NULL,
    received_at DATETIME2(0) NULL,
    resolved_at DATETIME2(0) NULL,
    stock_restored_at DATETIME2(0) NULL,
    replacement_shipment_id BIGINT NULL,
    created_at DATETIME2(0) NOT NULL CONSTRAINT DF_return_requests_created_at DEFAULT (SYSUTCDATETIME()),
    updated_at DATETIME2(0) NOT NULL CONSTRAINT DF_return_requests_updated_at DEFAULT (SYSUTCDATETIME()),
    CONSTRAINT FK_return_requests_order_items FOREIGN KEY (order_item_id) REFERENCES ecomart.order_items(id),
    CONSTRAINT FK_return_requests_users FOREIGN KEY (user_id) REFERENCES ecomart.users(id),
    CONSTRAINT FK_return_requests_shipments FOREIGN KEY (replacement_shipment_id) REFERENCES ecomart.shipments(id),
    CONSTRAINT CK_return_requests_quantity CHECK (requested_quantity > 0),
    CONSTRAINT CK_return_requests_reason CHECK (reason IN ('WRONG_ITEM', 'DAMAGED', 'DEFECTIVE', 'NOT_AS_DESCRIBED', 'CHANGE_MIND', 'OTHER')),
    CONSTRAINT CK_return_requests_status CHECK (status IN ('REQUESTED', 'APPROVED', 'REJECTED', 'RETURNING', 'RECEIVED', 'REFUNDED', 'REPLACED'))
);
GO

CREATE INDEX IX_return_requests_order_item_status ON ecomart.return_requests (order_item_id, status);
CREATE INDEX IX_return_requests_user_requested_at ON ecomart.return_requests (user_id, requested_at);
GO

CREATE TABLE ecomart.warranty_requests (
    id BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT PK_warranty_requests PRIMARY KEY,
    order_item_id BIGINT NOT NULL,
    user_id BIGINT NOT NULL,
    description NVARCHAR(MAX) NOT NULL,
    status VARCHAR(20) NOT NULL,
    outcome VARCHAR(20) NULL,
    decision_note NVARCHAR(MAX) NULL,
    processing_note NVARCHAR(MAX) NULL,
    requested_at DATETIME2(0) NOT NULL,
    approved_at DATETIME2(0) NULL,
    received_at DATETIME2(0) NULL,
    resolved_at DATETIME2(0) NULL,
    replacement_shipment_id BIGINT NULL,
    created_at DATETIME2(0) NOT NULL CONSTRAINT DF_warranty_requests_created_at DEFAULT (SYSUTCDATETIME()),
    updated_at DATETIME2(0) NOT NULL CONSTRAINT DF_warranty_requests_updated_at DEFAULT (SYSUTCDATETIME()),
    CONSTRAINT FK_warranty_requests_order_items FOREIGN KEY (order_item_id) REFERENCES ecomart.order_items(id),
    CONSTRAINT FK_warranty_requests_users FOREIGN KEY (user_id) REFERENCES ecomart.users(id),
    CONSTRAINT FK_warranty_requests_shipments FOREIGN KEY (replacement_shipment_id) REFERENCES ecomart.shipments(id),
    CONSTRAINT CK_warranty_requests_status CHECK (status IN ('REQUESTED', 'APPROVED', 'REJECTED', 'RECEIVED', 'PROCESSING', 'COMPLETED')),
    CONSTRAINT CK_warranty_requests_outcome CHECK (outcome IS NULL OR outcome IN ('REPAIR', 'REPLACE', 'REJECT'))
);
GO

CREATE INDEX IX_warranty_requests_order_item_status ON ecomart.warranty_requests (order_item_id, status);
CREATE INDEX IX_warranty_requests_user_requested_at ON ecomart.warranty_requests (user_id, requested_at);
CREATE UNIQUE INDEX UX_warranty_requests_one_open_per_item
    ON ecomart.warranty_requests (order_item_id)
    WHERE status IN ('REQUESTED', 'APPROVED', 'RECEIVED', 'PROCESSING');
GO

CREATE TABLE ecomart.evidence_images (
    id BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT PK_evidence_images PRIMARY KEY,
    storage_key VARCHAR(255) NOT NULL CONSTRAINT UQ_evidence_images_storage_key UNIQUE,
    url VARCHAR(2048) NOT NULL,
    request_type VARCHAR(20) NOT NULL,
    return_request_id BIGINT NULL,
    warranty_request_id BIGINT NULL,
    display_order INT NOT NULL CONSTRAINT DF_evidence_images_display_order DEFAULT (0),
    created_at DATETIME2(0) NOT NULL CONSTRAINT DF_evidence_images_created_at DEFAULT (SYSUTCDATETIME()),
    CONSTRAINT FK_evidence_images_return_requests FOREIGN KEY (return_request_id) REFERENCES ecomart.return_requests(id),
    CONSTRAINT FK_evidence_images_warranty_requests FOREIGN KEY (warranty_request_id) REFERENCES ecomart.warranty_requests(id),
    CONSTRAINT CK_evidence_images_request_type CHECK (request_type IN ('RETURN', 'WARRANTY')),
    CONSTRAINT CK_evidence_images_parent CHECK (
        (request_type = 'RETURN' AND return_request_id IS NOT NULL AND warranty_request_id IS NULL)
        OR (request_type = 'WARRANTY' AND warranty_request_id IS NOT NULL AND return_request_id IS NULL)
    )
);
GO

CREATE INDEX IX_evidence_images_return_request ON ecomart.evidence_images (return_request_id);
CREATE INDEX IX_evidence_images_warranty_request ON ecomart.evidence_images (warranty_request_id);
GO

CREATE TABLE ecomart.refunds (
    id BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT PK_refunds PRIMARY KEY,
    return_request_id BIGINT NOT NULL CONSTRAINT UQ_refunds_return_request_id UNIQUE,
    amount DECIMAL(14,2) NOT NULL,
    status VARCHAR(20) NOT NULL,
    method VARCHAR(20) NOT NULL,
    external_reference VARCHAR(100) NULL,
    note NVARCHAR(MAX) NULL,
    processed_by_user_id BIGINT NULL,
    processed_at DATETIME2(0) NULL,
    created_at DATETIME2(0) NOT NULL CONSTRAINT DF_refunds_created_at DEFAULT (SYSUTCDATETIME()),
    updated_at DATETIME2(0) NOT NULL CONSTRAINT DF_refunds_updated_at DEFAULT (SYSUTCDATETIME()),
    CONSTRAINT FK_refunds_return_requests FOREIGN KEY (return_request_id) REFERENCES ecomart.return_requests(id),
    CONSTRAINT FK_refunds_users FOREIGN KEY (processed_by_user_id) REFERENCES ecomart.users(id),
    CONSTRAINT CK_refunds_amount CHECK (amount > 0),
    CONSTRAINT CK_refunds_status CHECK (status IN ('PENDING', 'COMPLETED', 'FAILED')),
    CONSTRAINT CK_refunds_method CHECK (method IN ('CASH', 'BANK_TRANSFER'))
);
GO

CREATE INDEX IX_refunds_return_request_id ON ecomart.refunds (return_request_id);
GO

-- ----------------------------------------------------------------------------
-- 5. Reviews, contact, content, settings
-- ----------------------------------------------------------------------------

CREATE TABLE ecomart.reviews (
    id BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT PK_reviews PRIMARY KEY,
    user_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    order_item_id BIGINT NOT NULL CONSTRAINT UQ_reviews_order_item_id UNIQUE,
    rating INT NOT NULL,
    comment NVARCHAR(MAX) NULL,
    is_visible BIT NOT NULL CONSTRAINT DF_reviews_is_visible DEFAULT (1),
    created_at DATETIME2(0) NOT NULL CONSTRAINT DF_reviews_created_at DEFAULT (SYSUTCDATETIME()),
    updated_at DATETIME2(0) NOT NULL CONSTRAINT DF_reviews_updated_at DEFAULT (SYSUTCDATETIME()),
    CONSTRAINT FK_reviews_users FOREIGN KEY (user_id) REFERENCES ecomart.users(id),
    CONSTRAINT FK_reviews_products FOREIGN KEY (product_id) REFERENCES ecomart.products(id),
    CONSTRAINT FK_reviews_order_items FOREIGN KEY (order_item_id) REFERENCES ecomart.order_items(id),
    CONSTRAINT CK_reviews_rating CHECK (rating BETWEEN 1 AND 5)
);
GO

CREATE INDEX IX_reviews_product_visible ON ecomart.reviews (product_id, is_visible);
CREATE INDEX IX_reviews_user_id ON ecomart.reviews (user_id);
GO

-- Guard: review chỉ cho sản phẩm thuộc đơn COMPLETED của chính reviewer
CREATE OR ALTER TRIGGER ecomart.trg_reviews_validate_eligibility
ON ecomart.reviews
AFTER INSERT, UPDATE
AS
BEGIN
    SET NOCOUNT ON;
    IF EXISTS (
        SELECT 1
        FROM inserted i
        WHERE NOT EXISTS (
            SELECT 1
            FROM ecomart.order_items oi
            JOIN ecomart.orders o ON o.id = oi.order_id
            WHERE oi.id = i.order_item_id
              AND oi.product_id = i.product_id
              AND o.user_id = i.user_id
              AND o.status = 'COMPLETED'
        )
    )
    BEGIN
        ROLLBACK TRANSACTION;
        RAISERROR('Review is allowed only for a product in the reviewer''s completed order', 16, 1);
    END
END;
GO

CREATE TABLE ecomart.contact_messages (
    id BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT PK_contact_messages PRIMARY KEY,
    full_name NVARCHAR(100) NOT NULL,
    email VARCHAR(100) NOT NULL,
    phone VARCHAR(20) NULL,
    subject NVARCHAR(200) NOT NULL,
    content NVARCHAR(MAX) NOT NULL,
    status VARCHAR(20) NOT NULL CONSTRAINT DF_contact_messages_status DEFAULT ('NEW'),
    created_at DATETIME2(0) NOT NULL CONSTRAINT DF_contact_messages_created_at DEFAULT (SYSUTCDATETIME()),
    resolved_at DATETIME2(0) NULL,
    CONSTRAINT CK_contact_messages_status CHECK (status IN ('NEW', 'RESOLVED')),
    CONSTRAINT CK_contact_messages_resolved_data CHECK (
        (status = 'RESOLVED' AND resolved_at IS NOT NULL)
        OR (status = 'NEW' AND resolved_at IS NULL)
    )
);
GO

CREATE INDEX IX_contact_status ON ecomart.contact_messages (status);
CREATE INDEX IX_contact_created_at ON ecomart.contact_messages (created_at);
GO

CREATE TABLE ecomart.content_pages (
    id BIGINT IDENTITY(1,1) NOT NULL CONSTRAINT PK_content_pages PRIMARY KEY,
    slug VARCHAR(100) NOT NULL CONSTRAINT UQ_content_pages_slug UNIQUE,
    title NVARCHAR(255) NOT NULL,
    content NVARCHAR(MAX) NOT NULL,
    updated_at DATETIME2(0) NOT NULL CONSTRAINT DF_content_pages_updated_at DEFAULT (SYSUTCDATETIME())
);
GO

CREATE TABLE ecomart.store_settings (
    setting_key VARCHAR(100) NOT NULL CONSTRAINT PK_store_settings PRIMARY KEY,
    setting_value NVARCHAR(MAX) NULL,
    updated_at DATETIME2(0) NOT NULL CONSTRAINT DF_store_settings_updated_at DEFAULT (SYSUTCDATETIME())
);
GO

-- ----------------------------------------------------------------------------
-- 6. Seed data (idempotent)
-- ----------------------------------------------------------------------------

INSERT INTO ecomart.roles (name, description)
VALUES
    (N'CUSTOMER', N'Khách hàng mua sản phẩm'),
    (N'MANAGER', N'Quản lý vận hành và kinh doanh'),
    (N'ADMIN', N'Quản trị viên hệ thống');
GO

INSERT INTO ecomart.content_pages (slug, title, content)
VALUES
    (N'return-policy', N'Chính sách đổi trả', N'Nội dung chính sách đổi trả — Admin cập nhật.'),
    (N'warranty-policy', N'Chính sách bảo hành', N'Nội dung chính sách bảo hành — Admin cập nhật.'),
    (N'shipping-policy', N'Chính sách vận chuyển', N'Nội dung chính sách vận chuyển — Admin cập nhật.');
GO

INSERT INTO ecomart.store_settings (setting_key, setting_value)
VALUES
    (N'storePhone', N''),
    (N'storeEmail', N''),
    (N'storeAddress', N''),
    (N'mapEmbedUrl', N''),
    (N'shippingFixedFee', N'0'),
    (N'shippingEtaDays', N'3');
GO
