# EcoMart — Database Migrations

Migration versioned cho PostgreSQL (engine **duy nhất được deploy-support**;
SQL Server dưới `ecomart-database/sqlserver/` chỉ là reference/legacy).

## Quy ước

- File: `V{n}__{mô_tả}.sql`, đánh số tăng dần, **không sửa file đã áp dụng**.
- Mỗi file bọc trong `BEGIN; ... COMMIT;` và chạy được nhiều lần an toàn
  (`IF EXISTS`, `ON CONFLICT DO NOTHING`, guard `WHERE` cho backfill).
- Sửa enum (thêm/bớt giá trị ReturnReason, RefundMethod, ShippingProvider…)
  phải đi kèm migration versioned, không sửa trực tiếp constraint cũ.
- Mỗi file **tự ghi nhận** mình vào bảng `schema_migrations`
  (`version` PK, `checksum`, `applied_at`) ở phần bookkeeping cuối file.

### Quy ước checksum

- Dòng đầu file: `-- checksum: <md5>`.
- Checksum = md5 của **vùng DDL** giữa hai marker
  `-- ============ BEGIN HASHED ============` và
  `-- ============ END HASHED ============` (phần bookkeeping
  `schema_migrations` và dòng checksum nằm ngoài vùng này nên hash ổn định).
- Kiểm tra script chưa bị sửa so với checksum:

```bash
awk '/BEGIN HASHED/,/END HASHED/' ecomart-database/migrations/V1__baseline.sql | md5sum
# so khớp với dòng `-- checksum:` ở đầu file
```

- Sau khi áp dụng, đối chiếu `checksum` trong `schema_migrations` với giá trị
  trên: khác nhau nghĩa là script trên disk khác với script đã chạy trên DB.

## Cách chạy

### DB MỚI (chưa có bảng nào)

```bash
# Tạo database mới (nếu chưa có)
docker compose exec postgres psql -U postgres -d postgres -c "CREATE DATABASE ecomart_db;"

# Áp dụng lần lượt V1 → V2 → V3 → V4 (ON_ERROR_STOP dừng ngay khi gặp lỗi)
docker compose exec -T postgres psql -U postgres -d ecomart_db -v ON_ERROR_STOP=1 < ecomart-database/migrations/V1__baseline.sql
docker compose exec -T postgres psql -U postgres -d ecomart_db -v ON_ERROR_STOP=1 < ecomart-database/migrations/V2__return_warranty_shipping.sql
docker compose exec -T postgres psql -U postgres -d ecomart_db -v ON_ERROR_STOP=1 < ecomart-database/migrations/V3__relax_shipping_timestamp_constraints.sql
docker compose exec -T postgres psql -U postgres -d ecomart_db -v ON_ERROR_STOP=1 < ecomart-database/migrations/V4__enforce_shipping_timestamp_constraints.sql
docker compose exec -T postgres psql -U postgres -d ecomart_db -v ON_ERROR_STOP=1 < ecomart-database/migrations/V5__evidence_uploads.sql
```

### DB HIỆN HỮU (tạo bởi ddl-auto=update cũ hoặc DDL cũ)

> ⚠️ **CHECKLIST BẮT BUỘC — KHÔNG chạy V1 trên DB hiện hữu.**
> V1 là baseline cho DB mới; chạy nó lên DB đã có bảng sẽ fail hoặc làm hỏng
> dữ liệu. DB hiện hữu chạy **V2 → V3 → V4**:

```bash
# 1. Xác nhận DB hiện hữu chưa có bảng schema_migrations
docker compose exec postgres psql -U postgres -d ecomart_db -c "SELECT to_regclass('public.schema_migrations');"
# 2. Backup trước khi migrate
pg_dump -h localhost -U postgres -d ecomart_db -F c -f ecomart_db_backup.dump
# 3. Chạy V2 → V3 → V4
docker compose exec -T postgres psql -U postgres -d ecomart_db -v ON_ERROR_STOP=1 < ecomart-database/migrations/V2__return_warranty_shipping.sql
docker compose exec -T postgres psql -U postgres -d ecomart_db -v ON_ERROR_STOP=1 < ecomart-database/migrations/V3__relax_shipping_timestamp_constraints.sql
docker compose exec -T postgres psql -U postgres -d ecomart_db -v ON_ERROR_STOP=1 < ecomart-database/migrations/V4__enforce_shipping_timestamp_constraints.sql
docker compose exec -T postgres psql -U postgres -d ecomart_db -v ON_ERROR_STOP=1 < ecomart-database/migrations/V5__evidence_uploads.sql
```

V2 tự thực hiện: tạo `schema_migrations` (nếu chưa có), **stamp V1 baseline**
với checksum `baseline-stamp` (đánh dấu "schema cũ chưa chạy V1 thật"), rồi ghi
nhận V2. V3 gỡ hai CHECK timestamp shipping được thêm quá sớm trong V2 để
giữ tương thích flow `CONFIRMED → COMPLETED` hiện có. **V4 (Phase 2)** thêm lại
hai CHECK đó sau khi service chỉ cho phép `DELIVERED → COMPLETED`; đơn
`COMPLETED` cũ thiếu `shipped_at`/`delivered_at` được backfill từ `completed_at`.
**V5 (Phase 3)** thêm bảng registry `evidence_uploads` — ghi nhận ảnh bằng
chứng đã upload bởi user nào (ownership) trước khi attach vào return/warranty
request; storage_key unique toàn hệ thống chống reuse.

### Kiểm tra sau khi chạy (cả hai trường hợp)

```sql
SELECT version, checksum, applied_at FROM schema_migrations ORDER BY version;
-- DB mới:   V1, V2, V3, V4, V5 đều <checksum thật>
-- DB hiện hữu: V1 'baseline-stamp', V2, V3, V4, V5 <checksum thật>
```

## Mối quan hệ với ddl-auto

- **Dev:** vẫn dùng `spring.jpa.hibernate.ddl-auto: update` (bảng tự sinh từ
  entity). Nếu DB dev đã có dữ liệu đơn cũ, chạy thủ công phần backfill trong
  `V2` (hoặc xóa volume khởi tạo lại) để `subtotal_amount` khớp `total_amount`.
- **Production/Deploy:** chạy migration versioned; không dựa vào `ddl-auto`
  thay đổi schema trên dữ liệu thật.

## Smoke test bắt buộc

H2 (dùng trong `@DataJpaTest`) **không kiểm chứng được** cú pháp PostgreSQL
của migration. Trước mỗi thay đổi migration, chạy:

```bash
docker compose up -d postgres
docker compose exec postgres psql -U postgres -d postgres -c "DROP DATABASE IF EXISTS ecomart_migration_test;"
docker compose exec postgres psql -U postgres -d postgres -c "CREATE DATABASE ecomart_migration_test;"
docker compose exec -T postgres psql -U postgres -d ecomart_migration_test -v ON_ERROR_STOP=1 < ecomart-database/migrations/V1__baseline.sql
docker compose exec -T postgres psql -U postgres -d ecomart_migration_test -v ON_ERROR_STOP=1 < ecomart-database/migrations/V2__return_warranty_shipping.sql
docker compose exec -T postgres psql -U postgres -d ecomart_migration_test -v ON_ERROR_STOP=1 < ecomart-database/migrations/V3__relax_shipping_timestamp_constraints.sql
docker compose exec -T postgres psql -U postgres -d ecomart_migration_test -v ON_ERROR_STOP=1 < ecomart-database/migrations/V4__enforce_shipping_timestamp_constraints.sql
docker compose exec -T postgres psql -U postgres -d ecomart_migration_test -v ON_ERROR_STOP=1 < ecomart-database/migrations/V5__evidence_uploads.sql
```

Kiểm tra thêm bằng truy vấn (script dưới đã setup đủ FK: role → user → order):

```sql
-- Setup tối thiểu
INSERT INTO roles (name) VALUES ('CUSTOMER') ON CONFLICT (name) DO NOTHING;
INSERT INTO users (full_name, email, password_hash, role_id)
SELECT 'Khách Test', 'smoke@ecomart.local', 'x', id FROM roles WHERE name = 'CUSTOMER'
ON CONFLICT (email) DO NOTHING;

-- 1) Backfill đúng (phải = 0 dòng)
SELECT COUNT(*) FROM orders WHERE subtotal_amount <> total_amount;

-- 2) Backfill V4: đơn COMPLETED cũ thiếu timestamp được gán bằng completed_at
--    (phải = 0 dòng còn null)
SELECT COUNT(*) FROM orders WHERE status = 'COMPLETED' AND shipped_at IS NULL;

-- 3) Sau V4, COMPLETED thiếu shipped_at/delivered_at phải bị CHECK chặn:
--    INSERT sau sẽ FAIL — đây là điều mong đợi, chỉ kiểm tra lệnh báo lỗi.
INSERT INTO orders (user_id, order_code, status, payment_method, payment_status,
    total_amount, subtotal_amount, shipping_fee, recipient_name, recipient_phone,
    delivery_address, confirmed_at, completed_at)
SELECT id, 'EM-SMOKE-BAD', 'COMPLETED', 'COD', 'PAID', 100, 100, 0,
       'A', '0900000000', 'HCM', now(), now()
FROM users WHERE email = 'smoke@ecomart.local';
-- => FAIL với lỗi ck_orders_shipped_data / ck_orders_delivered_data (mong đợi)

-- 4) Migration bookkeeping (phải có V1 + V2 + V3 + V4 + V5)
SELECT version, checksum FROM schema_migrations ORDER BY version;
```
