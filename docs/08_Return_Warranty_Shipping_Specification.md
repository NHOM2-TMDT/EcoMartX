# EcoMart — Đặc tả Return, Warranty và Shipping

> **Trạng thái:** Baseline nghiệp vụ do Product Owner cung cấp, đã đối chiếu source ngày 08/09/2026. Đây là đặc tả mở rộng để triển khai trên kiến trúc hiện tại, không thay thế các entity/API đang chạy.

> **Trạng thái triển khai — Phase 3 (Return & manual refund) ĐÃ HOÀN THÀNH (10/09/2026):**
> - ReturnService đầy đủ state machine (RET-01..12): create/lock quantity/deadline, mark-returning, approve/reject, receive (cộng tồn kho exactly-once), refund thủ công (ceiling pro-rata), replace (trừ tồn kho atomic + replacement shipment). Media evidence local mock (interface `MediaStorageService`, registry `evidence_uploads` migration V5).
> - Quyết định provisional đã chốt cho Phase 3: **REPLACED khi shipment thay thế được tạo (CREATED)**; **refund ceiling = unitPrice × requestedQuantity** (không hoàn shipping fee); **phí shipment thay thế = 0**; giới hạn ảnh 5 ảnh/request, MIME jpeg/png/webp, ≤ 5MB/file.
> - **Phase 1 (Data model & shared contracts) ĐÃ HOÀN THÀNH (08/09/2026):**
> - `OrderStatus` mở rộng `SHIPPING`/`DELIVERED`/`DELIVERY_FAILED`; `Order` thêm `subtotal_amount`/`shipping_fee`/`estimated_delivery_at`/`shipped_at`/`delivered_at`; `Product` thêm `warranty_enabled`/`warranty_period_days`.
> - 5 bảng/entity mới: `shipments`, `return_requests`, `warranty_requests`, `evidence_images` (dùng chung), `refunds` + repository tương ứng; `ShippingProviderAdapter` + `MockShippingProviderAdapter`.
> - Migration versioned: `ecomart-database/migrations/V1__baseline.sql` (schema canonical theo JPA) + `V2__return_warranty_shipping.sql`; DDL reference Postgres đã tổng hợp, SQL Server đánh dấu **legacy/reference**.
> - Quyết định thiết kế đã chốt (thay cho §5.3 gốc): **`shipments` chỉ thuộc `Order` + `shipment_type`** (nguồn chân lý replacement nằm ở `replacement_shipment_id` của request); **evidence dùng chung 1 bảng** (`storage_key` unique toàn hệ thống); enum tạm `ReturnReason`/`RefundMethod`/`ShippingProvider` theo §10, lưu `@Enumerated(STRING)`, đổi qua migration versioned khi PO chốt.

## 1. Hiện trạng codebase và phạm vi thay đổi

### 1.1. Những gì đã có

- `Order` có `PENDING`, `CONFIRMED`, `COMPLETED`, `CANCELLED`; checkout đã giảm tồn kho ngay khi tạo đơn.
- `OrderItem` là snapshot giá/tên sản phẩm theo đơn và là điểm gắn đúng cho return/warranty.
- `PaymentStatus` có `UNPAID`, `PAID`, `FAILED`, `REFUNDED`; `PaymentTransaction` chỉ ghi nhận giao dịch thu tiền qua VNPay/SePay.
- `Inventory` có một bản ghi cho mỗi `Product`.
- `Product`, `ProductRequest` và `ProductResponse` chưa có cấu hình bảo hành.
- Các API/route hiện có bao phủ đặt đơn, hủy đơn, hoàn tiền toàn đơn bị hủy và quản trị đơn; chưa có shipment, return, warranty, refund theo return hay media upload.
- `SecurityConfig` đã phân quyền `ADMIN`/`MANAGER` cho nhóm `/api/v1/admin/**`; endpoint Customer hiện nằm dưới `/api/v1/orders/**` và `/api/v1/me/**`.
- Dự án đang dùng `spring.jpa.hibernate.ddl-auto=update`; SQL trong `ecomart-database/postgresql/` là DDL tham chiếu. Chưa có Flyway/Liquibase migration runner.

### 1.2. Quy tắc kiến trúc bắt buộc

- Mở rộng `Order`, `OrderItem`, `Product`, `Inventory`, `PaymentStatus` hiện có; không tạo order hay inventory song song.
- Các luồng Return/Warranty có state machine độc lập, không nhét trạng thái của chúng vào `OrderStatus`.
- `Shipment` là aggregate độc lập gắn với `Order`; shipment thay thế có thể gắn thêm `returnRequest`.
- `Refund` là bản ghi nghiệp vụ độc lập gắn với `ReturnRequest`; không tái sử dụng `PaymentTransaction`, vì MVP hoàn tiền thủ công và có thể hoàn một phần đơn.
- Evidence lưu theo URL qua abstraction storage. Source hiện chỉ lưu URL ảnh sản phẩm và chưa có storage/upload service, nên không được nhận binary trực tiếp trong entity hoặc dùng URL do client tự nhập mà không qua xác thực upload.

## 2. Business Rules

### 2.1. Return

| ID | Quy tắc |
|---|---|
| RET-01 | Chỉ Customer sở hữu `OrderItem` mới tạo được return request. |
| RET-02 | `Order.status` phải là `COMPLETED`; `completedAt` là mốc tính thời hạn. |
| RET-03 | Request phải được tạo trong 7 ngày lịch kể từ `completedAt`. Hết hạn trả `422`. |
| RET-04 | Return áp dụng cho từng `OrderItem`, cho phép quantity nhỏ hơn quantity đã mua. |
| RET-05 | Tổng `requestedQuantity` của mọi return request chưa bị `REJECTED` đối với một `OrderItem` không được vượt `OrderItem.quantity`. Kiểm tra này phải thực hiện trong transaction có lock/serialization phù hợp. |
| RET-06 | `reason` là giá trị enum/danh mục cố định; `description` là phần giải thích bổ sung bắt buộc khi lý do yêu cầu. Danh mục mã cụ thể cần được PO chốt trước implementation. |
| RET-07 | Mỗi request bắt buộc có ít nhất một evidence image hợp lệ. |
| RET-08 | Manager xử lý approve/reject. `ADMIN` có cùng quyền vận hành và được phép xử lý thay Manager. |
| RET-09 | Tồn kho **không** được tăng lúc approve hoặc lúc Customer báo gửi hàng. Chỉ tăng một lần khi Manager/Admin xác nhận `RECEIVED`. |
| RET-10 | Khi request đã `RECEIVED`, Manager/Admin chọn hoàn tiền hoặc thay thế. Không được đồng thời tạo Refund và replacement shipment cho cùng quantity. |
| RET-11 | Hoàn tiền MVP là thủ công. `Refund` chỉ chuyển sang `COMPLETED` khi operator đã thực hiện bên ngoài hệ thống; khi đó ReturnRequest chuyển `REFUNDED`. |
| RET-12 | `REPLACED` chỉ là terminal sau khi shipment thay thế đã được tạo và hoàn tất theo chính sách vận hành. Nếu hàng thay thế hết tồn kho, request không thể chuyển `REPLACED`. |

### 2.2. Warranty

| ID | Quy tắc |
|---|---|
| WAR-01 | Warranty được cấu hình theo `Product`: `warrantyEnabled` và `warrantyPeriodDays`. |
| WAR-02 | Warranty request gắn với một `OrderItem`, chỉ Customer sở hữu item được tạo request. |
| WAR-03 | Order phải `COMPLETED`; hạn bảo hành là `completedAt + warrantyPeriodDays`, tính theo ngày lịch. |
| WAR-04 | Request bắt buộc có mô tả lỗi và ít nhất một evidence image. MVP không yêu cầu serial number. |
| WAR-05 | Một item không được có hơn một warranty request đang mở; request `REJECTED` hoặc `COMPLETED` mới cho phép tạo request tiếp theo nếu còn hạn. |
| WAR-06 | Kết quả nghiệp vụ chỉ là `REPAIR`, `REPLACE`, hoặc `REJECT`. Không có refund trong warranty flow MVP. |
| WAR-07 | `REPLACE` yêu cầu kiểm tra tồn kho và tạo shipment thay thế; `REPAIR` cần lưu ghi chú xử lý/hoàn tất. |

### 2.3. Shipping, cancellation và tiền hàng

| ID | Quy tắc |
|---|---|
| SHIP-01 | Vòng đời đơn: `PENDING → CONFIRMED → SHIPPING → DELIVERED → COMPLETED`; có nhánh `CANCELLED` và `DELIVERY_FAILED`. |
| SHIP-02 | `PENDING` và `CONFIRMED` cho phép Customer hủy theo business rule hiện hành; sau `SHIPPING`, không hủy đơn theo flow thông thường. |
| SHIP-03 | Sau khi `SHIPPING`, nhu cầu trả hàng chỉ xử lý qua Return flow và chỉ khi đơn đã `COMPLETED`. |
| SHIP-04 | `Shipment` phải lưu provider, tracking code, shipping fee, status, shippedAt, deliveredAt; đồng thời lưu estimated delivery để đáp ứng MVP. |
| SHIP-05 | Shipping provider phải qua interface/adapter. MVP dùng mock adapter; GHN/GHTK/Viettel Post là adapter tương lai, không được làm rò rỉ SDK/provider model vào `OrderService`. |
| SHIP-06 | Phí giao hàng được quote theo khu vực từ địa chỉ và cấu hình fixed fee/free-shipping threshold; chưa tính weight. |
| SHIP-07 | `Order.subtotalAmount = sum(OrderItem.lineTotal)`, `shippingFee` là phí đã snapshot lúc checkout, `totalAmount = subtotalAmount + shippingFee`. Hiện code chỉ gán `totalAmount` bằng tổng item nên phải đổi đồng thời backend, frontend và report. |
| SHIP-08 | COD và online payment đều hỗ trợ shipment/tracking. COD chỉ chuyển `PAID` khi hoàn tất đơn, theo hành vi hiện có. |

## 3. Business processes

### 3.1. Shipping và hoàn tất đơn

1. Customer checkout; hệ thống quote phí theo tỉnh/thành của `Address`, snapshot `shippingFee` và `estimatedDeliveryAt` vào Order/Shipment.
2. Hệ thống tạo Order `PENDING`, trừ tồn kho như code hiện tại, và tạo Shipment `CREATED` qua `ShippingProvider` mock.
3. Manager/Admin xác nhận đơn. Với online payment, vẫn yêu cầu `PAID` như rule hiện tại.
4. Khi bàn giao nhà vận chuyển, operator cập nhật Shipment `SHIPPED`, lưu tracking code và `shippedAt`; Order thành `SHIPPING`.
5. Callback/poll/mock provider cập nhật `DELIVERED` hoặc `DELIVERY_FAILED`. Khi delivered, Order thành `DELIVERED`.
6. Manager/Admin xác nhận hoàn tất, Order thành `COMPLETED`, đặt `completedAt`; với COD, set `PAID` như hiện tại. Mốc này mở eligibility review/return/warranty.

### 3.2. Return một phần đơn

1. Customer chọn một `OrderItem` của đơn `COMPLETED`, số lượng trả, reason, description và evidence images trong 7 ngày.
2. Service xác minh ownership, deadline, quantity còn có thể return và evidence; tạo ReturnRequest `REQUESTED`.
3. Manager/Admin xem evidence, approve (`APPROVED`) hoặc reject (`REJECTED`) cùng quyết định/ghi chú.
4. Customer gửi hàng trả; Customer hoặc operator cập nhật `RETURNING` cùng tracking code trả hàng nếu có.
5. Warehouse nhận và kiểm tra hàng; Manager/Admin chuyển `RECEIVED`. Trong cùng transaction, tăng `Inventory.quantity` đúng `requestedQuantity` một lần.
6. Operator chọn `REFUND` hoặc `REPLACEMENT`:
   - Refund: tạo `Refund` `PENDING`, xử lý thủ công, ghi số tiền thực tế và chứng từ/ghi chú, rồi xác nhận `COMPLETED` → ReturnRequest `REFUNDED`.
   - Replacement: kiểm tra tồn kho, trừ tồn kho trong transaction, tạo replacement Shipment và chỉ chuyển ReturnRequest `REPLACED` khi replacement fulfilled.

### 3.3. Warranty

1. Customer chọn OrderItem còn warranty, nhập mô tả lỗi và evidence images.
2. Service xác minh ownership, `COMPLETED`, product warranty config, deadline, và không có request đang mở; tạo WarrantyRequest `REQUESTED`.
3. Manager/Admin review: reject hoặc approve. Khi tiếp nhận hàng/thiết bị, chuyển `RECEIVED`.
4. Operator thực hiện xử lý (`PROCESSING`) và ghi kết quả:
   - `REPAIR`: lưu work note, hoàn tất `COMPLETED`.
   - `REPLACE`: trừ tồn kho, tạo replacement Shipment, hoàn tất sau khi thay thế được fulfillment.
   - `REJECT`: terminal, bắt buộc lý do.

## 4. State machines

### 4.1. OrderStatus (mở rộng enum hiện có)

```mermaid
stateDiagram-v2
    [*] --> PENDING
    PENDING --> CONFIRMED: Manager/Admin xác nhận
    PENDING --> CANCELLED: Customer/Manager/Admin hủy hợp lệ
    CONFIRMED --> SHIPPING: bàn giao provider
    CONFIRMED --> CANCELLED: Customer/Manager/Admin hủy hợp lệ
    SHIPPING --> DELIVERED: provider xác nhận giao
    SHIPPING --> DELIVERY_FAILED: provider báo thất bại
    DELIVERY_FAILED --> SHIPPING: giao lại
    DELIVERED --> COMPLETED: vận hành hoàn tất đơn
```

`COMPLETED` không bị chuyển sang return/warranty status. Các request là aggregate riêng.

### 4.2. ReturnRequestStatus

```mermaid
stateDiagram-v2
    [*] --> REQUESTED
    REQUESTED --> APPROVED: Manager/Admin approve
    REQUESTED --> REJECTED: Manager/Admin reject
    APPROVED --> RETURNING: Customer/operator bàn giao hàng trả
    RETURNING --> RECEIVED: warehouse xác nhận nhận hàng + cộng tồn kho một lần
    RECEIVED --> REFUNDED: Refund thủ công COMPLETED
    RECEIVED --> REPLACED: replacement được fulfillment
```

### 4.3. WarrantyRequestStatus và outcome

`REQUESTED → APPROVED | REJECTED`; `APPROVED → RECEIVED → PROCESSING → COMPLETED`.

`WarrantyOutcome` là `REPAIR` hoặc `REPLACE` khi `COMPLETED`; `REJECT` chỉ dùng khi trạng thái `REJECTED`. Đây là đề xuất cần chốt UI wording, vì baseline chỉ định outcome mà chưa định nghĩa lifecycle chi tiết.

### 4.4. ShipmentStatus và RefundStatus

- `ShipmentStatus`: `CREATED → SHIPPED → DELIVERED`; `SHIPPED → DELIVERY_FAILED`; `DELIVERY_FAILED → SHIPPED` khi giao lại. `CANCELLED` chỉ hợp lệ trước `SHIPPED`.
- `RefundStatus`: `PENDING → COMPLETED` hoặc `FAILED`. `COMPLETED` là điều kiện duy nhất để ReturnRequest thành `REFUNDED`.

## 5. ERD changes

### 5.1. Entity và quan hệ

```mermaid
erDiagram
    PRODUCT ||--o{ ORDER_ITEM : purchased_as
    PRODUCT ||--|| INVENTORY : stocked_by
    PRODUCT ||--o{ PRODUCT_IMAGE : has
    ORDER ||--|{ ORDER_ITEM : contains
    ORDER ||--o{ SHIPMENT : fulfilled_by
    ORDER_ITEM ||--o{ RETURN_REQUEST : requested_for
    ORDER_ITEM ||--o{ WARRANTY_REQUEST : claimed_for
    RETURN_REQUEST ||--|{ RETURN_EVIDENCE_IMAGE : evidence
    WARRANTY_REQUEST ||--|{ WARRANTY_EVIDENCE_IMAGE : evidence
    RETURN_REQUEST ||--o| REFUND : settled_by
    RETURN_REQUEST o|--o| SHIPMENT : replacement_shipment
    WARRANTY_REQUEST o|--o| SHIPMENT : replacement_shipment
```

### 5.2. Existing table/entity changes

| Bảng/entity | Thay đổi |
|---|---|
| `products` / `Product` | Thêm `warranty_enabled BOOLEAN NOT NULL DEFAULT FALSE`, `warranty_period_days INTEGER NULL`; period bắt buộc > 0 khi enabled và phải null/0 theo convention khi disabled. Mở rộng `ProductRequest`/`ProductResponse`. |
| `orders` / `Order` | Thêm `subtotal_amount`, `shipping_fee`, `estimated_delivery_at`, tùy chọn `shipping_region`; thêm timestamps `shipped_at`, `delivered_at` nếu cần truy vấn nhanh. Mở rộng `OrderStatus` bằng `SHIPPING`, `DELIVERED`, `DELIVERY_FAILED`. Backfill `subtotal_amount = total_amount`, `shipping_fee = 0` cho dữ liệu cũ. |
| `order_items` / `OrderItem` | Không sửa price snapshot/quantity. Các request giữ FK trực tiếp đến `order_item_id`; đây là điều kiện để return một phần và warranty theo item. |
| `inventories` / `Inventory` | Không tạo bảng tồn kho mới. Return receipt/replacement phải thay đổi quantity trong transaction và cần idempotency guard ở request. |
| `payment_transactions` | Giữ riêng cho charge gateway. Không dùng để ghi manual refund. |

### 5.3. New tables/entities

| Bảng | Cột cốt lõi | Ràng buộc/index cần có |
|---|---|---|
| `shipments` | `id`, `order_id`, `return_request_id?`, `warranty_request_id?`, `provider`, `tracking_code`, `shipping_fee`, `status`, `estimated_delivery_at`, `shipped_at`, `delivered_at`, `created_at`, `updated_at` | index `order_id,status`; unique provider+tracking_code khi tracking code không null; chỉ một trong `return_request_id`/`warranty_request_id` có giá trị. |
| `return_requests` | `id`, `order_item_id`, `user_id`, `requested_quantity`, `reason`, `description`, `status`, `decision_note`, `requested_at`, `approved_at`, `received_at`, `resolved_at`, `stock_restored_at`, `replacement_shipment_id?` | index `order_item_id,status`, `user_id,requested_at`; quantity > 0; `stock_restored_at` bảo vệ cộng tồn kho exactly once. |
| `return_evidence_images` | `id`, `return_request_id`, `storage_key`, `url`, `display_order`, `created_at` | index FK; storage key unique. |
| `refunds` | `id`, `return_request_id`, `amount`, `status`, `method`, `external_reference?`, `note`, `processed_by_user_id?`, `processed_at`, `created_at`, `updated_at` | unique `return_request_id` cho MVP một refund/request; amount > 0. |
| `warranty_requests` | `id`, `order_item_id`, `user_id`, `description`, `status`, `outcome?`, `decision_note`, `processing_note`, `requested_at`, `approved_at`, `received_at`, `resolved_at`, `replacement_shipment_id?` | index `order_item_id,status`, `user_id,requested_at`; partial unique index bảo đảm một request mở/item. |
| `warranty_evidence_images` | `id`, `warranty_request_id`, `storage_key`, `url`, `display_order`, `created_at` | index FK; storage key unique. |

Không dùng cascade delete từ `OrderItem`/`Order` đến request nghiệp vụ; lịch sử return/refund/warranty/shipment phải được giữ lại.

## 6. API requirements

Tất cả response tiếp tục dùng `ApiResponse<T>`, phân trang tiếp tục dùng `PageResponse<T>`, và DTO không trả trực tiếp JPA entity.

### 6.1. Customer APIs

| Method | Endpoint | Mục đích |
|---|---|---|
| POST | `/api/v1/orders/{orderId}/returns` | Tạo ReturnRequest cho một `orderItemId`, quantity, reason, description, evidence keys. |
| GET | `/api/v1/orders/{orderId}/returns` | List return requests thuộc đơn của Customer. |
| GET | `/api/v1/returns/{returnRequestId}` | Customer lấy chi tiết request của chính mình. |
| POST | `/api/v1/returns/{returnRequestId}/mark-returning` | Customer xác nhận đã gửi hàng trả; nhận optional return tracking code. |
| POST | `/api/v1/orders/{orderId}/warranties` | Tạo WarrantyRequest theo `orderItemId`, description, evidence keys. |
| GET | `/api/v1/orders/{orderId}/warranties` | List warranty requests thuộc đơn. |
| GET | `/api/v1/warranties/{warrantyRequestId}` | Customer lấy chi tiết warranty request của chính mình. |
| GET | `/api/v1/orders/{orderId}/shipments` | Customer xem shipment/tracking/ETA của đơn. |

### 6.2. Operations APIs (Manager/Admin)

| Method | Endpoint | Mục đích |
|---|---|---|
| POST | `/api/v1/admin/orders/{orderId}/shipments` | Tạo/quote mock shipment cho confirmed order khi chưa tự tạo ở checkout. |
| PATCH | `/api/v1/admin/shipments/{shipmentId}` | Cập nhật provider/tracking/ETA trước khi ship. |
| POST | `/api/v1/admin/shipments/{shipmentId}/ship` | Chuyển shipment và order sang `SHIPPED`/`SHIPPING`. |
| POST | `/api/v1/admin/shipments/{shipmentId}/deliver` | Ghi delivered; order thành `DELIVERED`. |
| POST | `/api/v1/admin/shipments/{shipmentId}/delivery-failed` | Ghi giao thất bại; order thành `DELIVERY_FAILED`. |
| POST | `/api/v1/admin/returns/{returnRequestId}/approve` | Approve return kèm decision note. |
| POST | `/api/v1/admin/returns/{returnRequestId}/reject` | Reject return, bắt buộc reason/note. |
| POST | `/api/v1/admin/returns/{returnRequestId}/receive` | Xác nhận kho nhận hàng và cộng tồn kho exactly once. |
| POST | `/api/v1/admin/returns/{returnRequestId}/refund` | Tạo hoặc cập nhật manual refund, amount, method, external reference/note; terminal khi completed. |
| POST | `/api/v1/admin/returns/{returnRequestId}/replace` | Kiểm tra tồn kho, tạo replacement shipment. |
| POST | `/api/v1/admin/warranties/{warrantyRequestId}/approve` | Approve warranty. |
| POST | `/api/v1/admin/warranties/{warrantyRequestId}/reject` | Reject warranty, bắt buộc reason/note. |
| POST | `/api/v1/admin/warranties/{warrantyRequestId}/receive` | Ghi nhận hàng/thiết bị bảo hành. |
| POST | `/api/v1/admin/warranties/{warrantyRequestId}/resolve` | Hoàn tất với outcome `REPAIR`/`REPLACE`; `REPLACE` tạo replacement shipment. |

### 6.3. Media và reports

| Method | Endpoint | Mục đích |
|---|---|---|
| POST | `/api/v1/media/evidence/upload-url` | Cấp pre-signed upload URL/storage key, giới hạn loại/kích cỡ ảnh. Có thể mock local adapter trong MVP. |
| POST | `/api/v1/media/evidence/complete` | Xác nhận evidence key đã upload; chỉ key thuộc current user mới được attach vào request. |
| GET | `/api/v1/admin/reports/returns` | Return rate, refund amount, top return reasons theo kỳ. |
| GET | `/api/v1/admin/reports/warranties` | Số warranty request, processing time, outcome/replacement rate. |
| GET | `/api/v1/admin/reports/shipping` | Delivery failed, shipping cost, ETA/delivery performance theo kỳ/provider. |

## 7. Authorization rules

| Actor | Quyền |
|---|---|
| Guest | Không có quyền với shipment/return/warranty/refund cá nhân. |
| Customer | Chỉ đọc shipments và tạo/đọc request thuộc Order/OrderItem của chính mình; chỉ mark-returning sau khi approved. Không được approve, receive, refund, resolve hoặc sửa tracking do provider. |
| Manager | Đọc toàn bộ operational data, update shipment, approve/reject/receive return-warranty, tạo replacement/refund thủ công và xem reports. |
| Admin | Toàn bộ quyền Manager; xử lý override khi cần. |
| Shipping provider | Không dùng JWT Customer. Tích hợp tương lai dùng webhook signature riêng qua adapter/controller riêng, idempotency key và allowlist. |

Thay đổi `SecurityConfig`: customer endpoints phải `authenticated()` và operations endpoints được thêm rõ vào nhóm `hasAnyRole("ADMIN", "MANAGER")`; không dựa vào việc frontend ẩn nút.

## 8. Validation and consistency rules

### 8.1. Request validation

- IDs phải tồn tại; ownership luôn kiểm tra lại ở service.
- `requestedQuantity` là integer > 0 và không vượt `OrderItem.quantity` sau khi trừ quantity của các request return không bị reject.
- Return reason phải là enum đã công bố; description có max length rõ ràng (đề xuất 2.000 ký tự); evidence image count >= 1.
- Warranty description không blank, max 2.000 ký tự; evidence image count >= 1.
- `warrantyPeriodDays` chỉ hợp lệ `> 0` khi `warrantyEnabled = true`; khi false không hiển thị/cấp warranty mới.
- Provider/tracking code không blank tại lúc ship. `shippingFee`, refund amount >= 0; refund amount không vượt tổng refund còn cho phép của quantity return.
- `estimatedDeliveryAt` không trước thời điểm tạo shipment; `deliveredAt` không trước `shippedAt`.

### 8.2. State and transaction validation

- Mọi transition chỉ chấp nhận predecessor đã định nghĩa ở state machine; trả `409` cho transition sai trạng thái.
- `RECEIVED` return, stock increment và `stockRestoredAt` phải ở cùng transaction. Repeated request phải idempotent, không tăng stock lần hai.
- Replacement phải atomically lock/re-check/reduce inventory và tạo shipment; rollback toàn bộ nếu thiếu hàng.
- Refund `COMPLETED` chỉ được set một lần; manual external reference phải audit được.
- Đổi `totalAmount` phải sửa `CreateOrderRequest`/response, `OrderResponse`, mapper, frontend checkout/cart/order screens, payment transaction amount và mọi JPQL report. Không âm thầm dùng total cũ cho payment.
- Reviews vẫn chỉ eligibility khi `Order.status = COMPLETED`; không bị ảnh hưởng bởi việc một OrderItem có return/warranty, trừ khi PO sau này muốn chặn review cho item đã refund.

## 9. Backlog triển khai

### Phase 0 — Decisions and contract

- [x] Chốt enum return reason, refund method, provider và các giới hạn ảnh (count, MIME, kích thước).
      **Đã chốt provisional (Phase 1):** `ReturnReason` = WRONG_ITEM/DAMAGED/DEFECTIVE/NOT_AS_DESCRIBED/CHANGE_MIND/OTHER (OTHER bắt buộc description); `RefundMethod` = CASH/BANK_TRANSFER; `ShippingProvider` = MOCK. Giới hạn ảnh (count/MIME/size) chốt cùng media service ở Phase 3. Khi PO chốt danh mục cuối, thêm/bớt giá trị qua migration versioned + cập nhật validation/UI.
- [ ] Chốt replacement completion semantics: shipment tạo là đủ hay phải `DELIVERED` mới set `REPLACED`.
- [ ] Chốt shipping fee config: fixed fee, phí theo province/region, free-shipping threshold và currency rounding.
- [ ] Chốt UX `DELIVERED → COMPLETED`: tự động sau số ngày hay Manager/Admin thao tác.

### Phase 1 — Data model and shared contracts

- [x] Mở rộng `OrderStatus`, `Order`, `Product`, DTO/mapper/response tương ứng.
- [x] Thêm enums/entities/repositories: Shipment, ReturnRequest, **EvidenceImage (1 bảng dùng chung)**, Refund, WarrantyRequest + `ShippingProviderAdapter`/`MockShippingProviderAdapter`.
- [x] Cập nhật PostgreSQL + SQL Server DDL reference, ERD và data seed. Đưa migration versioned vào dự án (`ecomart-database/migrations/`) — không dựa riêng vào `ddl-auto=update` cho production data.
- [x] Backfill order cũ với shipping fee 0 và subtotal bằng total cũ; kiểm tra payment amount/report consistency.
      **Lưu ý còn lại:** dev DB dùng `ddl-auto` không tự chạy backfill — xem hướng dẫn trong `ecomart-database/migrations/README.md`.

### Phase 2 — Shipping

- [x] Tạo `ShippingProvider` interface, `MockShippingProvider`, request/response contracts và adapter boundary cho provider tương lai (đã có từ Phase 1).
- [x] Quote phí/ETA ở checkout, snapshot ở order/shipment, cập nhật payment amount.
- [x] Tạo operation endpoints/state transition shipment; sửa admin/customer order response và frontend timeline/tracking.
- [x] Sau khi service chỉ cho phép `DELIVERED → COMPLETED`, thêm migration mới **V4** để enforce `shipped_at`/`delivered_at`.
- [x] Cập nhật order cancel rules và tests cho `CONFIRMED`, `SHIPPING`, `DELIVERY_FAILED`.

**Quyết định đã chốt trong Phase 2 (lấp các mục còn mở ở Phase 0):**

- **Shipping fee config (SHIP-06):** đọc từ `store_settings` — `shippingFixedFee`, `shippingFreeThreshold` (chưa seed → chưa cấu hình threshold → luôn miễn phí), `shippingEtaDays` (mặc định 3). `MockShippingProviderAdapter` đọc config với default miễn phí toàn quốc, giữ nguyên UX hiện tại. Admin đổi qua `PATCH /api/v1/admin/settings` + UI `AdminSettingsPage` (3 key nằm trong `ALLOWED_SETTING_KEYS`).
- **UX `DELIVERED → COMPLETED`:** thao tác thủ công của Manager/Admin (giữ nút Hoàn Thành hiện có, chỉ hiển thị khi đơn `DELIVERED`).
- **Customer hủy đơn:** cho phép ở `PENDING` và `CONFIRMED` (SHIP-02 / state machine §4.1); sau `SHIPPING` không hủy theo flow thông thường.
- **Migration:** `V4__enforce_shipping_timestamp_constraints.sql` thêm lại 2 CHECK `ck_orders_shipped_data`/`ck_orders_delivered_data` (V3 đã gỡ tạm); đơn `COMPLETED` cũ được backfill `shipped_at = delivered_at = completed_at` nếu thiếu.

### Phase 3 — Return and manual refund

- [x] Implement return service/state guard, quantity locking và deadline eligibility.
- [x] Implement evidence media abstraction + ownership validation; chọn object storage hoặc local mock an toàn.
- [x] Implement Manager/Admin approve/reject/receive/refund/replace endpoints, audit metadata và idempotency.
- [x] Implement customer return UI, manager return queue/detail, warehouse receive, manual refund/replacement UI.
- [x] Add service/controller/integration tests: deadline, partial quantities, duplicate receive, stock, refund ceiling, authorization, invalid transitions.

**Quyết định đã chốt trong Phase 3 (lấp các mục còn mở ở Phase 0/§10):**

- **Evidence media storage (§6.3):** local mock qua interface `MediaStorageService` (bản chất như `MockShippingProviderAdapter`); file lưu vào `app.media.evidence-dir` (mặc định `./uploads/evidence/{yyyy}/{mm}/{uuid}.{ext}`), serve qua `/uploads/**`. Giới hạn provisional: tối đa **5 ảnh/request**, MIME **jpeg/png/webp**, kích thước **≤ 5MB/file** (backlog Phase 0 "giới hạn ảnh chốt cùng media service ở Phase 3").
- **Ownership evidence:** bảng registry mới `evidence_uploads` (migration **V5**) ghi user upload + storage_key unique; chỉ key thuộc current user và chưa attach (`evidence_images.storage_key` unique) mới được gắn vào request (RET-07).
- **Replacement completion semantics (Phase 0 backlog):** chốt tạm **REPLACED ngay khi shipment thay thế được tạo (CREATED)**; cần PO xác nhận lại trước production (RET-12).
- **Refund ceiling (§8.1):** tối đa `unitPrice × requestedQuantity` (pro-rata lineTotal), **không hoàn shipping fee** — open decision §10.2. Phí shipment thay thế = 0 (mock).
- **Thời hạn Customer gửi hàng sau APPROVED (open decision §10.4):** chưa auto-expire — MVP xử lý thủ công qua `mark-returning`, không tự hủy request hết hạn.

### Phase 4 — Warranty

- [ ] Thêm warranty config vào product admin form, validation và catalog/product detail response.
- [ ] Implement warranty eligibility/service/state/outcomes and evidence.
- [ ] Implement customer warranty UI and Manager/Admin processing UI, including repair notes/replacement shipment.
- [ ] Add tests for warranty expiry, disabled warranty, one open request per item, outcome transitions and replacement stock.

### Phase 5 — Reporting and quality

- [ ] Mở rộng `ReportService`, DTO và dashboard cho: Return Rate, Top Return Reasons, Refund Amount, Warranty Requests, Warranty Processing Time, Delivery Failed, Shipping Cost, Replacement Rate.
- [ ] Update `docs/01`–`06`, API specification, ERD/database design, Mermaid diagrams and frontend implementation status.
- [ ] Run backend unit/integration tests and frontend build/lint; add end-to-end flows for online/COD shipping, partial return, manual refund, repair and replacement.

## 10. Open product decisions

Các điểm này chưa có trong baseline và không nên tự đoán khi implement:

1. Danh sách canonical của ReturnReason, và lý do nào bắt buộc description.
2. Ai chịu phí ship return/replacement; có hoàn shipping fee ban đầu hay không.
3. Refund method cho COD (cash/bank transfer) và tài liệu tham chiếu tối thiểu để audit.
4. Thời gian Customer phải gửi hàng sau `APPROVED`; có auto-expire/cancel return request không.
5. Quy tắc khi item đã review rồi mới return/refund; giữ, ẩn hay yêu cầu moderation.
6. Có cho phép nhiều shipment giao lại cho cùng Order hay không; đặc tả hiện hỗ trợ nhiều shipment để không khóa kiến trúc.
