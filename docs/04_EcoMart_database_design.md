# Thiết kế Cơ sở dữ liệu – EcoMart

## 1. Tổng quan

Tài liệu này mô tả cấu trúc cơ sở dữ liệu EcoMart, bao gồm vị trí file DDL, bảng danh sách các bảng dữ liệu, quy tắc naming convention, ràng buộc toàn vẹn và hướng dẫn khởi tạo. Schema được xây dựng trực tiếp từ JPA Entities trong Backend (`ecomart-backend`) và phản ánh trạng thái triển khai thực tế.

---

## 2. Vị trí File DDL Schema

> **Lưu ý (đã sửa hiện trạng 08/09/2026):** File PostgreSQL nằm đúng trong `ecomart-database/postgresql/`, file SQL Server nằm đúng trong `ecomart-database/sqlserver/` (ghi chú "đặt tên ngược" ở các phiên bản tài liệu cũ không còn đúng).

| Thư mục | Tên file | Cú pháp | Vai trò |
|---|---|---|---|
| `ecomart-database/migrations/` | `V1__baseline.sql`, `V2__return_warranty_shipping.sql` | **PostgreSQL** | **Migration versioned — đường đi deploy chuẩn** |
| `ecomart-database/postgresql/` | `ecomart_schema_postgresql.sql` | **PostgreSQL 15+** | DDL tham chiếu tổng hợp (baseline + Phase 1), khởi tạo 1 phát |
| `ecomart-database/sqlserver/` | `ecomart_schema_sqlserver.sql` | **T-SQL (SQL Server 2019+)** | ⚠️ **Legacy/reference only — KHÔNG deploy-supported** (PostgreSQL là engine duy nhất được hỗ trợ deploy, xem docker-compose) |

---

## 3. Triển khai thực tế

Hệ thống Backend sử dụng **Spring Data JPA** với **Hibernate**. Schema được quản lý theo 2 cách:

| Môi trường | Cơ chế | Ghi chú |
|---|---|---|
| Development local | `spring.jpa.hibernate.ddl-auto: update` | Hibernate tự cập nhật schema từ JPA Entities. Không cần chạy DDL thủ công. |
| Production / Deploy | Migration versioned trong `ecomart-database/migrations/` | `psql -v ON_ERROR_STOP=1 -f V1__baseline.sql` rồi `-f V2__...sql`. Không dựa vào `ddl-auto` thay đổi schema trên dữ liệu thật (doc 08 Phase 1). |

Datasource mặc định trong `application.yml`:

```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/ecomart
    username: postgres
    password: <set via .env>
```

---

## 4. Cấu trúc 21 Bảng Dữ liệu

| STT | Tên bảng | Số cột chính | Ghi chú |
|---|---|---|---|
| 1 | `roles` | 3 | Vai trò hệ thống: `CUSTOMER`, `MANAGER`, `ADMIN`. |
| 2 | `users` | 10 | Tài khoản người dùng. Có `is_email_verified` (OTP email). |
| 3 | `email_verification_tokens` | 7 | OTP 6 số kích hoạt tài khoản (Gmail SMTP). Hạn 5 phút, max 5 lần sai. |
| 4 | `password_reset_tokens` | 7 | OTP/Token đặt lại mật khẩu. Hạn 15 phút, max 5 lần sai. |
| 5 | `addresses` | 10 | Sổ địa chỉ giao hàng. Có `is_default`. |
| 6 | `categories` | 6 | Danh mục sản phẩm. Có `is_active` để ẩn/hiện. |
| 7 | `brands` | 6 | Thương hiệu đối tác. Có `is_active`. |
| 8 | `certifications` | 7 | Chứng nhận/Nhãn xanh sinh thái. Có `icon_url`, `is_active`. |
| 9 | `products` | 14 | Sản phẩm. Có `eco_score` (1-5), `original_price`, `material_info`, `is_visible`, cấu hình bảo hành `warranty_enabled`/`warranty_period_days` (WAR-01). |
| 10 | `product_images` | 6 | Hình ảnh sản phẩm. Có `is_primary`, `display_order`. |
| 11 | `product_certifications` | 2 | Bảng liên kết N-N: Product ↔ Certification. |
| 12 | `inventories` | 4 | Tồn kho: `quantity`, `updated_at`. Quan hệ 1:1 với `products`. |
| 13 | `carts` | 4 | Giỏ hàng của Customer. `user_id` UNIQUE (1 User → 1 Cart). |
| 14 | `cart_items` | 6 | Dòng sản phẩm trong giỏ. `(cart_id, product_id)` UNIQUE. |
| 15 | `orders` | 21 | Đơn hàng với trạng thái, phương thức & trạng thái thanh toán; `subtotal_amount`, `shipping_fee`, `estimated_delivery_at`, `shipped_at`, `delivered_at` (SHIP-07). |
| 16 | `order_items` | 7 | Snapshot sản phẩm trong đơn (tên, giá, SL, thành tiền). |
| 17 | `payment_transactions` | 10 | Lịch sử giao dịch thanh toán online (VNPay/SePay). |
| 18 | `reviews` | 9 | Đánh giá sản phẩm. `order_item_id` UNIQUE FK. |
| 19 | `contact_messages` | 9 | Tin nhắn liên hệ/feedback. |
| 20 | `content_pages` | 5 | Trang chính sách tĩnh (`slug`: `return-policy`, `warranty-policy`, `shipping-policy`). |
| 21 | `store_settings` | 3 | Cấu hình cửa hàng dạng key-value. |
| 22 | `shipments` | 13 | Vận chuyển theo đơn (giao chính/thay thế), tracking, phí, ETA, trạng thái. |
| 23 | `return_requests` | 18 | Yêu cầu trả hàng theo `OrderItem`; `stock_restored_at` chống cộng tồn kho 2 lần. |
| 24 | `warranty_requests` | 15 | Yêu cầu bảo hành theo `OrderItem`; `outcome` REPAIR/REPLACE/REJECT. |
| 25 | `evidence_images` | 9 | Minh chứng ảnh dùng chung Return/Warranty; `storage_key` unique toàn hệ thống. |
| 26 | `refunds` | 12 | Hoàn tiền thủ công 1:1 với ReturnRequest (MVP). |

---

## 5. Naming Conventions

| Loại | Quy tắc | Ví dụ |
|---|---|---|
| Tên bảng | Số nhiều, `snake_case` | `users`, `order_items`, `product_certifications` |
| Tên cột | `snake_case` | `full_name`, `is_active`, `created_at` |
| Khóa chính | `id` kiểu `BIGINT` / `SERIAL` | `users.id`, `products.id` |
| Khóa ngoại | `<entity>_id` | `user_id`, `product_id`, `category_id` |
| Enum dạng VARCHAR | Chữ hoa | `CUSTOMER`, `PENDING`, `VNPAY` |
| Composite PK | `(col1, col2)` | `product_certifications(product_id, certification_id)` |

---

## 6. Enum giá trị cố định

| Enum | Bảng sử dụng | Giá trị hợp lệ |
|---|---|---|
| `OrderStatus` | `orders.status` | `PENDING`, `CONFIRMED`, `SHIPPING`, `DELIVERED`, `DELIVERY_FAILED`, `COMPLETED`, `CANCELLED` |
| `ShipmentStatus` | `shipments.status` | `CREATED`, `SHIPPED`, `DELIVERED`, `DELIVERY_FAILED`, `CANCELLED` |
| `ShipmentType` | `shipments.shipment_type` | `DELIVERY`, `REPLACEMENT` |
| `ReturnRequestStatus` | `return_requests.status` | `REQUESTED`, `APPROVED`, `REJECTED`, `RETURNING`, `RECEIVED`, `REFUNDED`, `REPLACED` |
| `ReturnReason` | `return_requests.reason` | `WRONG_ITEM`, `DAMAGED`, `DEFECTIVE`, `NOT_AS_DESCRIBED`, `CHANGE_MIND`, `OTHER` (provisional) |
| `WarrantyRequestStatus` | `warranty_requests.status` | `REQUESTED`, `APPROVED`, `REJECTED`, `RECEIVED`, `PROCESSING`, `COMPLETED` |
| `WarrantyOutcome` | `warranty_requests.outcome` | `REPAIR`, `REPLACE`, `REJECT` |
| `RefundStatus` | `refunds.status` | `PENDING`, `COMPLETED`, `FAILED` |
| `RefundMethod` | `refunds.method` | `CASH`, `BANK_TRANSFER` (provisional) |
| `ShippingProvider` | `shipments.provider` | `MOCK` (provisional) |
| `EvidenceRequestType` | `evidence_images.request_type` | `RETURN`, `WARRANTY` |
| `PaymentMethod` | `orders.payment_method` | `COD`, `VNPAY`, `SEPAY` |
| `PaymentStatus` | `orders.payment_status` | `UNPAID`, `PAID`, `FAILED`, `REFUNDED` |
| `PaymentGateway` | `payment_transactions.gateway` | `VNPAY`, `SEPAY` |
| `TransactionStatus` | `payment_transactions.status` | `PENDING`, `SUCCESS`, `FAILED` |
| `ContactMessageStatus` | `contact_messages.status` | `NEW`, `RESOLVED` |

---

## 7. Index quan trọng

| Bảng | Cột được index | Lý do |
|---|---|---|
| `users` | `email` (UNIQUE) | Tìm user theo email khi đăng nhập / đăng ký. |
| `products` | `category_id`, `brand_id` | Lọc sản phẩm theo danh mục / thương hiệu. |
| `products` | `is_visible`, `eco_score` | Lọc sản phẩm đang hiển thị và theo điểm xanh. |
| `orders` | `user_id`, `status`, `payment_status` | Lọc đơn hàng của Customer / Admin. |
| `orders` | `order_code` (UNIQUE) | Tra cứu đơn hàng theo mã. |
| `payment_transactions` | `payment_ref` (UNIQUE) | Kiểm tra idempotency webhook. |
| `reviews` | `product_id`, `order_item_id` (UNIQUE) | Tìm review theo sản phẩm, tránh trùng đánh giá. |
| `email_verification_tokens` | `email`, `expires_at` | Tìm OTP còn hạn theo email. |

---

## 8. Quy tắc Giao dịch (Transaction) ở Tầng ứng dụng

> **Quan trọng**: Một số nghiệp vụ phức tạp yêu cầu toàn bộ các thao tác DB phải thực hiện trong cùng một `@Transactional` để đảm bảo tính nhất quán:

| Nghiệp vụ | Thao tác trong cùng transaction |
|---|---|
| **Tạo đơn hàng** | Kiểm tra tồn kho → Tạo `Order` + `OrderItems` → Giảm `inventories.quantity` → Xóa `CartItems` → Tạo `PaymentTransaction` (nếu online) |
| **Hủy đơn hàng** | Cập nhật `orders.status = CANCELLED` → Hoàn `inventories.quantity` → Lưu `cancellation_reason` |
| **Xử lý webhook thanh toán** | Xác thực chữ ký → Tạo / cập nhật `PaymentTransaction` → Cập nhật `orders.payment_status` và `orders.paid_at` |

---

## 9. Dữ liệu khởi tạo (Seed Data)

File SQL bao gồm INSERT data mẫu để hệ thống chạy ngay sau khi khởi tạo:

| Bảng | Dữ liệu khởi tạo |
|---|---|
| `roles` | 3 vai trò: `CUSTOMER`, `MANAGER`, `ADMIN` |
| `users` | 1 tài khoản Admin mặc định (`admin@ecomart.vn`, password được hash BCrypt) |
| `categories` | Các danh mục sản phẩm xanh mẫu |
| `brands` | Các thương hiệu đối tác mẫu |
| `certifications` | Các chứng nhận sinh thái mẫu (Nhãn xanh, FSC, Organic...) |
| `content_pages` | 3 trang chính sách: `return-policy`, `warranty-policy`, `shipping-policy` |
| `store_settings` | SĐT, email, địa chỉ cửa hàng và Google Maps embed URL mặc định |

---

## 10. Cách Khởi tạo môi trường Development

### Với Docker Compose (khuyến nghị)

```bash
# Khởi động toàn bộ stack
docker compose up -d

# Backend tự apply DDL qua Hibernate (ddl-auto: update)
# Hoặc chạy file SQL thủ công vào container postgres:
docker exec -i ecomart-db psql -U postgres -d ecomart < ecomart-database/sqlserver/ecomart_schema_postgresql.sql
```

### Không dùng Docker

1. Tạo database PostgreSQL trống tên `ecomart`.
2. Chạy: `psql -U postgres -d ecomart -f ecomart-database/sqlserver/ecomart_schema_postgresql.sql`
3. Cấu hình `.env` với `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`.
4. Khởi động Backend: `./mvnw spring-boot:run`

> Xem thêm: [ERD chi tiết](03_EcoMart_ERD.md) | [API Specification](05_EcoMart_API_Specification.md)
