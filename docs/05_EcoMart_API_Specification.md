# API Specification – EcoMart

## 1. Mục đích và phạm vi

Tài liệu mô tả hợp đồng API REST cho website thương mại điện tử EcoMart. API bao phủ toàn bộ chức năng đã xác định trong Business Analysis, gồm Guest, Customer và Admin. Hệ thống hỗ trợ thanh toán COD, VNPay (sandbox) và SePay.

**Base URL:** `http://localhost:8081/api/v1` (local dev / Docker port 8081)

> Tất cả endpoint trong tài liệu này đã bao gồm prefix `/api/v1/`. Swagger UI chạy tại: `http://localhost:8081/swagger-ui.html`.

**Định dạng dữ liệu:** `application/json; charset=utf-8`

**Quy ước ngày giờ:** ISO 8601, UTC. Ví dụ: `2026-07-30T10:00:00Z`.

## 2. Quy ước chung

### 2.1. Xác thực và phân quyền

Các endpoint có ký hiệu **Customer**, **Manager** hoặc **Admin** yêu cầu gửi access token trong HTTP header:

```http
Authorization: Bearer <access_token>
```

| Vai trò | Quyền truy cập API |
|---|---|
| Guest | Các endpoint công khai (sản phẩm, danh mục, thương hiệu, chứng nhận, chính sách, tra cứu vận đơn, gửi tin nhắn liên hệ, nội dung trang) và xác thực OTP. |
| Customer | API công khai, dữ liệu tài khoản của chính mình, giỏ hàng, đơn hàng, tra cứu hành trình vận chuyển, nộp yêu cầu đổi trả và đánh giá sản phẩm đã mua. |
| Manager | API quản lý vận hành kinh doanh: hàng hóa xanh, danh mục, thương hiệu, chứng nhận, kho bãi & tồn kho, xử lý đơn hàng, điều phối vận đơn 5 bước, thẩm định QC đổi trả, chính sách sàn, đánh giá, nội dung trang, phản hồi liên hệ và 12 báo cáo kinh doanh chuyên sâu (`ROLE_MANAGER`, `ROLE_ADMIN`). Quản lý không có quyền truy cập vào API quản trị người dùng hoặc cấu hình Secrets bảo mật. |
| Admin | API quản trị hệ thống và an ninh độc quyền (`ROLE_ADMIN`): Quản lý người dùng toàn sàn, bổ nhiệm/thu hồi quyền Manager, khóa/mở khóa tài khoản, cấu hình hệ thống & Secrets cổng thanh toán/Email/OAuth2. Admin đồng thời có quyền giám sát toàn bộ báo cáo và hoạt động vận hành. |

### 2.2. Cấu trúc phản hồi thành công

```json
{
  "success": true,
  "message": "Thao tác thành công.",
  "data": {}
}
```

### 2.3. Cấu trúc phản hồi lỗi

```json
{
  "success": false,
  "message": "Dữ liệu gửi lên không hợp lệ.",
  "errors": {
    "email": "Email không đúng định dạng."
  }
}
```

### 2.4. Phân trang

Các API danh sách hỗ trợ các query parameter sau, trừ khi có quy định khác:

| Parameter | Kiểu | Mặc định | Mô tả |
|---|---:|---:|---|
| `page` | Integer | 1 | Trang cần lấy, tối thiểu 1. |
| `pageSize` | Integer | 12 | Số bản ghi trên một trang, từ 1 đến 100. |

Ví dụ phản hồi danh sách:

```json
{
  "success": true,
  "data": {
    "items": [],
    "pagination": {
      "page": 1,
      "pageSize": 12,
      "totalItems": 0,
      "totalPages": 0
    }
  }
}
```

### 2.5. Mã HTTP dùng chung

| Mã | Ý nghĩa |
|---:|---|
| 200 | Lấy dữ liệu hoặc cập nhật thành công. |
| 201 | Tạo mới thành công. |
| 204 | Xóa thành công, không có nội dung trả về. |
| 400 | Request không hợp lệ hoặc vi phạm quy tắc nghiệp vụ. |
| 401 | Chưa xác thực hoặc token không hợp lệ/hết hạn. |
| 403 | Đã xác thực nhưng không có quyền truy cập. |
| 404 | Không tìm thấy tài nguyên. |
| 409 | Dữ liệu bị trùng hoặc xung đột trạng thái. |
| 422 | Dữ liệu hợp lệ về cú pháp nhưng không thỏa điều kiện xử lý, ví dụ không đủ tồn kho. |
| 500 | Lỗi hệ thống không mong muốn. |

### 2.6. Quy ước trạng thái

| Nhóm | Giá trị API | Hiển thị |
|---|---|---|
| Trạng thái đơn hàng | `PENDING` | Chờ xác nhận |
|  | `CONFIRMED` | Đã xác nhận |
|  | `COMPLETED` | Đã hoàn thành |
|  | `CANCELLED` | Đã hủy |
| Phương thức thanh toán | `COD` | Thanh toán khi nhận hàng |
|  | `VNPAY` | Thanh toán qua VNPay |
|  | `SEPAY` | Thanh toán qua SePay |
| Trạng thái thanh toán | `UNPAID` | Chưa thanh toán |
|  | `PAID` | Đã thanh toán |
|  | `FAILED` | Thất bại |
|  | `REFUNDED` | Đã hoàn tiền |
| Trạng thái liên hệ | `NEW` | Mới |
|  | `RESOLVED` | Đã xử lý |

## 3. Mô hình dữ liệu trả về chính

### 3.1. Product

```json
{
  "id": 101,
  "name": "Bình nước inox tái chế",
  "category": { "id": 1, "name": "Đồ gia dụng" },
  "brand": { "id": 2, "name": "EcoLife" },
  "sellingPrice": 199000,
  "originalPrice": 259000,
  "ecoScore": 4,
  "materialInfo": "Inox 304 tái chế 80%, không BPA.",
  "certifications": [
    { "id": 1, "name": "Nhãn xanh Việt Nam", "iconUrl": "https://example.com/icon.png" }
  ],
  "description": "Mô tả sản phẩm.",
  "images": [
    { "id": 1, "url": "https://example.com/image.jpg", "isPrimary": true, "displayOrder": 0 }
  ],
  "quantityInStock": 12,
  "isVisible": true,
  "averageRating": 4.5,
  "reviewCount": 8
}
```

`originalPrice`, `ecoScore`, `materialInfo`, `certifications` có thể là `null`/mảng rỗng nếu Admin chưa nhập. `originalPrice` chỉ hiển thị khi lớn hơn `sellingPrice` (đang khuyến mại).

### 3.2. Order

```json
{
  "id": 1001,
  "orderCode": "EM-20260730-0001",
  "status": "PENDING",
  "statusName": "Chờ xác nhận",
  "paymentMethod": "VNPAY",
  "paymentStatus": "UNPAID",
  "totalAmount": 15990000,
  "shippingAddress": {
    "recipientName": "Nguyễn Văn A",
    "recipientPhone": "0901234567",
    "deliveryAddress": "12 Đường A, Phường B, Quận C, TP. Hồ Chí Minh"
  },
  "items": [
    {
      "id": 5001,
      "productId": 101,
      "productName": "Bình nước inox tái chế",
      "unitPrice": 199000,
      "quantity": 1,
      "lineTotal": 199000,
      "canReview": false
    }
  ],
  "cancellationReason": null,
  "orderedAt": "2026-07-30T10:00:00Z",
  "confirmedAt": null,
  "completedAt": null,
  "cancelledAt": null,
  "paidAt": null
}
```

### 3.3. PaymentTransaction

```json
{
  "id": 9001,
  "orderId": 1001,
  "gateway": "VNPAY",
  "amount": 15990000,
  "gatewayTransactionNo": "14567890",
  "status": "SUCCESS",
  "createdAt": "2026-07-30T10:05:00Z",
  "updatedAt": "2026-07-30T10:06:00Z"
}
```

`rawResponse` (payload gốc từ cổng thanh toán) được lưu ở tầng dữ liệu để audit nhưng không trả về trong API response của Customer; Admin có thể xem trong Order Detail nếu cần debug.

## 4. Authentication API

> Tất cả endpoint bên dưới có đường dẫn đầy đủ là `/api/v1/auth/...` — được khai báo là `PUBLIC` trong `SecurityConfig`, không yêu cầu Bearer token.

| Method | Endpoint | Actor | Mô tả | Thành công |
|---|---|---|---|---:|
| POST | `/api/v1/auth/register` | Guest | Đăng ký tài khoản Customer mới (gửi OTP kích hoạt qua Resend API). | 201 |
| POST | `/api/v1/auth/verify-email` | Guest | Xác thực mã OTP 6 chữ số để kích hoạt tài khoản. Trả về Access + Refresh Token. | 200 |
| POST | `/api/v1/auth/resend-verification` | Guest | Gửi lại mã OTP kích hoạt email (Cooldown 60s, Rate Limit 5/15 phút). | 200 |
| POST | `/api/v1/auth/login` | Guest | Đăng nhập bằng email/password. Yêu cầu `isEmailVerified = true` và `isActive = true`. | 200 |
| POST | `/api/v1/auth/refresh-token` | Customer, Admin | Cấp phát Access Token mới từ Refresh Token hợp lệ. | 200 |
| POST | `/api/v1/auth/forgot-password` | Guest | Gửi mã OTP 6 chữ số đặt lại mật khẩu qua email. | 200 |
| POST | `/api/v1/auth/reset-password-otp` | Guest | Đặt mật khẩu mới bằng email + mã OTP 6 chữ số. | 200 |
| POST | `/api/v1/auth/reset-password` | Guest | Đặt mật khẩu mới bằng `token` string + `newPassword`. | 200 |
| GET | `/api/v1/auth/me` | Customer, Admin | Lấy thông tin profile của tài khoản hiện tại từ Bearer Token. | 200 |
| POST | `/api/v1/auth/logout` | Customer, Admin | Đăng xuất phiên hiện tại. | 200 |

### 4.1. Đăng ký

`POST /api/v1/auth/register`

```json
{
  "fullName": "Nguyễn Văn A",
  "email": "nguyenvana@example.com",
  "password": "MatKhauHopLe123",
  "phoneNumber": "0901234567"
}
```

**Response `201`:**

```json
{
  "success": true,
  "message": "Đăng ký thành công. Vui lòng kiểm tra email để nhận mã xác thực."
}
```

Quy tắc: email phải duy nhất → `409` nếu đã tồn tại. Tài khoản tạo ra ở trạng thái `is_email_verified = false`; chưa đăng nhập được cho đến khi xác thực OTP thành công.

### 4.2. Xác thực Email OTP

`POST /api/v1/auth/verify-email`

```json
{
  "email": "nguyenvana@example.com",
  "otpCode": "482193"
}
```

**Response `200`:**

```json
{
  "success": true,
  "data": {
    "accessToken": "<jwt_access_token>",
    "refreshToken": "<uuid_refresh_token>",
    "tokenType": "Bearer",
    "expiresIn": 86400,
    "user": {
      "id": 1,
      "fullName": "Nguyễn Văn A",
      "email": "nguyenvana@example.com",
      "role": "CUSTOMER",
      "isEmailVerified": true
    }
  }
}
```

- OTP có hiệu lực 5 phút.
- Sai mã → tăng `failedAttempts`. Sai đến lần thứ 5 → token bị vô hiệu hóa → `400`.
- OTP hết hạn → `400`. Yêu cầu gửi lại qua `/resend-verification`.

### 4.3. Gửi lại OTP kích hoạt

`POST /api/v1/auth/resend-verification`

```json
{ "email": "nguyenvana@example.com" }
```

- Nếu gọi trước 60s từ lần gửi cuối → `429` với thông báo cooldown còn bao nhiêu giây.
- Nếu vượt 5 lần trong 15 phút → `429`.

### 4.4. Đăng nhập

`POST /api/v1/auth/login`

```json
{
  "email": "nguyenvana@example.com",
  "password": "MatKhauHopLe123"
}
```

**Response `200`:**

```json
{
  "success": true,
  "data": {
    "accessToken": "<jwt_access_token>",
    "refreshToken": "<uuid_refresh_token>",
    "tokenType": "Bearer",
    "expiresIn": 86400,
    "user": {
      "id": 1,
      "fullName": "Nguyễn Văn A",
      "email": "nguyenvana@example.com",
      "role": "CUSTOMER",
      "isEmailVerified": true
    }
  }
}
```

- Tài khoản chưa xác thực email (`is_email_verified = false`) → `401` kèm message hướng dẫn xác thực.
- Tài khoản bị khóa (`is_active = false`) → `401`.

### 4.5. Làm mới Access Token (Refresh Token)

`POST /api/v1/auth/refresh-token`

```json
{ "refreshToken": "<uuid_refresh_token>" }
```

**Response `200`:**

```json
{
  "success": true,
  "data": {
    "accessToken": "<new_jwt_access_token>",
    "refreshToken": "<uuid_refresh_token>",
    "tokenType": "Bearer",
    "expiresIn": 86400
  }
}
```

### 4.6. Quên mật khẩu & Đặt lại mật khẩu

**Bước 1 – Gửi OTP:**

`POST /api/v1/auth/forgot-password`

```json
{ "email": "nguyenvana@example.com" }
```

Anti-spam tương tự `/resend-verification` (Cooldown 60s, Rate Limit 5/15 phút).

**Bước 2a – Đặt lại mật khẩu bằng mã OTP (luồng ưu tiên trên frontend):**

`POST /api/v1/auth/reset-password-otp`

```json
{
  "email": "nguyenvana@example.com",
  "otpCode": "847201",
  "newPassword": "MatKhauMoi123"
}
```

**Bước 2b – Đặt lại mật khẩu bằng token string (luồng dự phòng):**

`POST /api/v1/auth/reset-password`

```json
{
  "token": "<reset_token_string>",
  "newPassword": "MatKhauMoi123"
}
```

OTP đặt lại mật khẩu có hiệu lực 15 phút, tối đa 5 lần nhập sai → token vô hiệu hóa.

### 4.7. Lấy thông tin tài khoản hiện tại

`GET /api/v1/auth/me`  *(yêu cầu `Authorization: Bearer <token>`)*

**Response `200`:**

```json
{
  "success": true,
  "data": {
    "id": 1,
    "fullName": "Nguyễn Văn A",
    "email": "nguyenvana@example.com",
    "phoneNumber": "0901234567",
    "role": "CUSTOMER",
    "isActive": true,
    "isEmailVerified": true,
    "createdAt": "2026-07-01T08:00:00Z"
  }
}
```



## 5. Public Catalog API

> Endpoint công khai — không yêu cầu Bearer token. Có thể xem thêm tại Swagger UI.

| Method | Endpoint | Actor | Mô tả |
|---|---|---|---|
| GET | `/api/v1/categories` | Guest | Lấy danh mục đang hoạt động (`is_active = true`). |
| GET | `/api/v1/brands` | Guest | Lấy thương hiệu đang hoạt động. |
| GET | `/api/v1/certifications` | Guest | Lấy chứng nhận/nhãn xanh đang hoạt động, dùng cho bộ lọc sản phẩm. |
| GET | `/api/v1/products` | Guest | Danh sách sản phẩm đang hiển thị, có tìm kiếm/lọc/phân trang. |
| GET | `/api/v1/products/{productId}` | Guest | Chi tiết một sản phẩm đang hiển thị. |
| GET | `/api/v1/products/{productId}/reviews` | Guest | Danh sách đánh giá đang hiển thị của sản phẩm. |
| GET | `/api/v1/pages` | Guest | Danh sách 3 trang chính sách. |
| GET | `/api/v1/pages/{slug}` | Guest | Nội dung trang chính sách theo `slug` (`return-policy`, `warranty-policy`, `shipping-policy`). |
| GET | `/api/v1/settings` | Guest | Thông tin liên hệ công khai (SĐT, email, địa chỉ, `mapEmbedUrl`). |
| POST | `/api/v1/contact-messages` | Guest | Gửi tin nhắn liên hệ/feedback. |

### 5.1. Danh sách sản phẩm

`GET /products?page=1&pageSize=12&keyword=binh+nuoc&categoryId=1&brandId=2&minPrice=100000&maxPrice=500000&certificationId=1&minEcoScore=3`

| Parameter | Kiểu | Bắt buộc | Mô tả |
|---|---|---:|---|
| `keyword` | String | Không | Từ khóa tìm trong tên sản phẩm. |
| `categoryId` | Integer | Không | Lọc theo danh mục. |
| `brandId` | Integer | Không | Lọc theo thương hiệu. |
| `certificationId` | Integer | Không | Lọc sản phẩm có gắn chứng nhận này. |
| `minEcoScore` | Integer | Không | Lọc sản phẩm có `ecoScore` lớn hơn hoặc bằng giá trị này (1-5). |
| `minPrice` | Decimal | Không | Giá thấp nhất, lớn hơn hoặc bằng 0. |
| `maxPrice` | Decimal | Không | Giá cao nhất, lớn hơn hoặc bằng `minPrice`. |
| `sort` | String | Không | Một trong: `priceAsc`, `priceDesc`, `newest`. |

Chỉ trả về sản phẩm có `isVisible = true`. Sản phẩm hết hàng vẫn có thể hiển thị nhưng không thể thêm vào giỏ hàng.

### 5.2. Đánh giá công khai

`GET /products/{productId}/reviews?page=1&pageSize=10`

Chỉ trả về review có `isVisible = true`; thông tin phản hồi không bao gồm dữ liệu nhạy cảm của Customer.

### 5.3. Trang chính sách

`GET /pages/{slug}`

```json
{
  "success": true,
  "data": {
    "slug": "return-policy",
    "title": "Chính sách đổi trả",
    "content": "Nội dung...",
    "updatedAt": "2026-07-30T10:00:00Z"
  }
}
```

Trả về `404` nếu `slug` không tồn tại.

### 5.4. Thông tin công khai cửa hàng

`GET /api/v1/settings`

```json
{
  "success": true,
  "data": {
    "storePhone": "0281234567",
    "storeEmail": "contact@ecomart.vn",
    "storeAddress": "12 Đường A, Phường B, Quận C, TP. Hồ Chí Minh",
    "mapEmbedUrl": "https://www.google.com/maps/embed?..."
  }
}
```

Trả về tất cả key-value trong `store_settings`.

### 5.5. Gửi liên hệ

`POST /api/v1/contact-messages`

```json
{
  "fullName": "Nguyễn Văn A",
  "email": "nguyenvana@example.com",
  "phone": "0901234567",
  "subject": "Hỏi về sản phẩm",
  "content": "Sản phẩm X còn hàng không?"
}
```

`fullName`, `email`, `content` bắt buộc. Không yêu cầu đăng nhập; nếu Customer đã đăng nhập, Frontend có thể tự điền `fullName`/`email` từ hồ sơ.



## 6. Customer API

> Tất cả endpoint trong mục này yêu cầu `Authorization: Bearer <token>` với role `CUSTOMER` (hoặc `ADMIN`).

### 6.1. Hồ sơ và mật khẩu

| Method | Endpoint | Mô tả | Thành công |
|---|---|---|---:|
| GET | `/api/v1/me` | Lấy hồ sơ Customer đang đăng nhập. | 200 |
| PATCH | `/api/v1/me` | Cập nhật họ tên hoặc số điện thoại của chính mình. | 200 |
| PATCH | `/api/v1/me/password` | Đổi mật khẩu khi nhập đúng mật khẩu hiện tại. | 200 |

`PATCH /api/v1/me`

```json
{
  "fullName": "Nguyễn Văn A",
  "phoneNumber": "0901234567"
}
```

`PATCH /api/v1/me/password`

```json
{
  "currentPassword": "MatKhauCu123",
  "newPassword": "MatKhauMoi123"
}
```

### 6.2. Địa chỉ giao hàng

| Method | Endpoint | Mô tả | Thành công |
|---|---|---|---:|
| GET | `/api/v1/me/addresses` | Lấy danh sách địa chỉ của Customer. | 200 |
| POST | `/api/v1/me/addresses` | Tạo địa chỉ mới. | 201 |
| PATCH | `/api/v1/me/addresses/{addressId}` | Cập nhật địa chỉ thuộc Customer. | 200 |
| DELETE | `/api/v1/me/addresses/{addressId}` | Xóa địa chỉ thuộc Customer. | 204 |

Payload tạo/cập nhật địa chỉ:

```json
{
  "recipientName": "Nguyễn Văn A",
  "recipientPhone": "0901234567",
  "addressDetail": "12 Đường A",
  "ward": "Phường B",
  "district": "Quận C",
  "province": "TP. Hồ Chí Minh",
  "isDefault": true
}
```

Mỗi Customer có tối đa một địa chỉ mặc định. Nếu `isDefault = true`, địa chỉ mặc định trước đó của Customer phải được bỏ cờ mặc định trong cùng giao dịch.

### 6.3. Giỏ hàng

| Method | Endpoint | Mô tả | Thành công |
|---|---|---|---:|
| GET | `/api/v1/cart` | Lấy giỏ hàng hiện tại. | 200 |
| POST | `/api/v1/cart/items` | Thêm sản phẩm vào giỏ hoặc tăng số lượng nếu sản phẩm đã tồn tại. | 200 |
| PATCH | `/api/v1/cart/items/{cartItemId}` | Đặt lại số lượng của một dòng giỏ hàng. | 200 |
| DELETE | `/api/v1/cart/items/{cartItemId}` | Xóa một dòng khỏi giỏ hàng. | 204 |
| DELETE | `/api/v1/cart` | Xóa toàn bộ sản phẩm trong giỏ hàng (Clear cart). | 204 |

`POST /api/v1/cart/items`

```json
{
  "productId": 101,
  "quantity": 1
}
```

`PATCH /api/v1/cart/items/{cartItemId}`

```json
{ "quantity": 2 }
```

Sản phẩm phải đang hiển thị, số lượng phải lớn hơn 0 và không vượt quá tồn kho hiện tại. Nếu không đáp ứng, trả về `422`.

### 6.4. Đặt hàng và lịch sử đơn hàng

| Method | Endpoint | Mô tả | Thành công |
|---|---|---|---:|
| POST | `/api/v1/orders` | Tạo đơn hàng từ giỏ hàng với phương thức COD, VNPay hoặc SePay. | 201 |
| GET | `/api/v1/orders` | Lấy đơn hàng của Customer đang đăng nhập. | 200 |
| GET | `/api/v1/orders/{orderId}` | Lấy chi tiết đơn thuộc Customer. | 200 |
| POST | `/api/v1/orders/{orderId}/cancel` | Hủy đơn thuộc Customer khi đang Chờ xác nhận. | 200 |
| POST | `/api/v1/orders/{orderId}/retry-payment` | Tạo lại giao dịch thanh toán cho đơn online chưa thanh toán/thất bại. | 200 |



`POST /orders`

```json
{
  "addressId": 10,
  "paymentMethod": "VNPAY"
}
```

Response khi `paymentMethod = COD`:

```json
{
  "success": true,
  "data": {
    "order": { "id": 1001, "orderCode": "EM-20260730-0001", "status": "PENDING", "paymentMethod": "COD", "paymentStatus": "UNPAID" },
    "paymentUrl": null
  }
}
```

Response khi `paymentMethod = VNPAY` hoặc `SEPAY`:

```json
{
  "success": true,
  "data": {
    "order": { "id": 1002, "orderCode": "EM-20260730-0002", "status": "PENDING", "paymentMethod": "VNPAY", "paymentStatus": "UNPAID" },
    "paymentUrl": "https://sandbox.vnpayment.vn/paymentv2/vpcpay.html?..."
  }
}
```

Frontend phải chuyển hướng toàn trang (`window.location.href`) sang `paymentUrl` khi khác `null`.

API phải thực hiện trong một giao dịch:

1. Kiểm tra giỏ hàng không rỗng, Customer hoạt động và địa chỉ thuộc Customer.
2. Khóa các dòng tồn kho của toàn bộ sản phẩm trong giỏ theo thứ tự `productId` tăng dần, rồi kiểm tra lại tồn kho. Dùng `SELECT ... FOR UPDATE` trên PostgreSQL hoặc `UPDLOCK, HOLDLOCK` trên SQL Server; nếu thiếu tồn kho thì rollback và trả `422`.
3. Tạo `ORDER` ở trạng thái `PENDING`, `paymentStatus = UNPAID` và chụp thông tin địa chỉ giao hàng.
4. Tạo các `ORDER_ITEM` với giá tại thời điểm đặt hàng.
5. Giảm tồn kho tương ứng.
6. Xóa các dòng giỏ hàng đã chuyển thành đơn hàng.
7. Nếu `paymentMethod` là `VNPAY`/`SEPAY`: tạo `PAYMENT_TRANSACTION` trạng thái `PENDING`, gọi API cổng thanh toán tương ứng để lấy `paymentUrl` (bước này có thể nằm ngoài transaction DB, nhưng đơn hàng đã tạo phải giữ nguyên nếu bước gọi cổng thất bại — Customer có thể `retry-payment`).

`GET /orders?status=PENDING&page=1&pageSize=10`

`status` là tham số không bắt buộc, nhận một trong bốn trạng thái đơn hàng.

`POST /orders/{orderId}/cancel`

```json
{}
```

Customer không gửi lý do hủy trong phạm vi hiện tại. API phải tự gán `cancellationReason = "Khách hàng hủy đơn"` trong cùng transaction để đáp ứng ràng buộc dữ liệu và lưu vết nghiệp vụ. API chỉ thành công khi đơn thuộc Customer và đang `PENDING`; sau đó trạng thái chuyển sang `CANCELLED`, tồn kho được hoàn lại đúng một lần. Nếu `paymentStatus = PAID`, API chỉ ghi nhận đơn cần hoàn tiền (Admin xử lý thủ công), không tự động gọi API hoàn tiền của cổng thanh toán.

`POST /orders/{orderId}/retry-payment`

Chỉ áp dụng khi đơn đang `PENDING`, `paymentMethod` khác `COD` và `paymentStatus` là `UNPAID` hoặc `FAILED`. Tạo `PAYMENT_TRANSACTION` mới và trả về `paymentUrl` mới, tương tự response của `POST /orders`.

### 6.5. Đánh giá sản phẩm

| Method | Endpoint | Mô tả | Thành công |
|---|---|---|---:|
| POST | `/reviews` | Tạo đánh giá cho `orderItemId` đủ điều kiện. | 201 |
| PATCH | `/reviews/{reviewId}` | Cập nhật nội dung/điểm của review thuộc Customer. | 200 |
| GET | `/me/reviews` | Lấy các đánh giá Customer đã tạo. | 200 |

`POST /reviews`

```json
{
  "orderItemId": 5001,
  "rating": 5,
  "comment": "Sản phẩm hoạt động tốt."
}
```

Hệ thống tự suy ra `productId` từ `orderItemId`. API trả về `422` nếu order item không thuộc đơn `COMPLETED` của Customer hoặc đã có review.

### 6.6. Vận chuyển và tra cứu vận đơn (Customer & Guest)

| Method | Endpoint | Actor | Mô tả | Thành công |
|---|---|---|---|---:|
| GET | `/api/v1/shipping/track/{trackingNumber}` | Guest, Customer | Tra cứu lộ trình vận chuyển theo mã vận đơn công khai. | 200 |
| GET | `/api/v1/shipping/order/{orderId}` | Customer | Lấy thông tin vận chuyển của đơn hàng thuộc về mình. | 200 |
| GET | `/api/v1/shipping/estimate-fee` | Customer | Ước tính cước phí giao hàng theo tuyến tỉnh/thành và khối lượng. | 200 |

Ví dụ tra cứu vận đơn: `GET /api/v1/shipping/track/ECO-SHIP-20260730-0001`
```json
{
  "success": true,
  "data": {
    "trackingNumber": "ECO-SHIP-20260730-0001",
    "orderId": 1001,
    "carrier": "GHN",
    "carrierName": "Giao Hàng Nhanh",
    "shippingType": "FORWARD",
    "status": "IN_TRANSIT",
    "statusDescription": "Đang vận chuyển",
    "currentLocation": "Kho phân loại Tân Bình, TP.HCM",
    "estimatedDeliveryDate": "2026-08-02T18:00:00Z",
    "events": [
      {
        "status": "ORDER_CREATED",
        "location": "Tổng kho EcoMart",
        "note": "Đã tạo yêu cầu giao hàng",
        "eventTime": "2026-07-30T10:00:00Z"
      },
      {
        "status": "PICKED_UP",
        "location": "Bưu cục Tân Bình",
        "note": "Tài xế đã lấy hàng thành công",
        "eventTime": "2026-07-30T14:30:00Z"
      },
      {
        "status": "IN_TRANSIT",
        "location": "Kho phân loại Tân Bình, TP.HCM",
        "note": "Kiện hàng đang trung chuyển qua trung tâm khai thác",
        "eventTime": "2026-07-31T08:15:00Z"
      }
    ]
  }
}
```

### 6.7. Yêu cầu đổi trả và bảo hành (Customer)

| Method | Endpoint | Mô tả | Thành công |
|---|---|---|---:|
| GET | `/api/v1/returns/eligibility/{orderId}` | Kiểm tra điều kiện đổi trả/bảo hành của đơn hàng đã nhận. | 200 |
| POST | `/api/v1/returns` | Gửi yêu cầu đổi trả mới kèm ảnh chụp bằng chứng lỗi. | 201 |
| GET | `/api/v1/returns/my-requests` | Lấy danh sách yêu cầu đổi trả của tài khoản (hỗ trợ `status`, phân trang). | 200 |
| GET | `/api/v1/returns/{requestId}` | Xem chi tiết yêu cầu đổi trả và tiến độ xử lý. | 200 |
| POST | `/api/v1/returns/{requestId}/cancel` | Hủy yêu cầu đổi trả khi còn ở trạng thái `PENDING`. | 200 |

`POST /api/v1/returns` payload:
```json
{
  "orderId": 1001,
  "type": "RETURN_REFUND",
  "reason": "DEFECTIVE_PRODUCT",
  "customerNote": "Bình nước bị trầy xước và lỏng nắp khi mở hộp",
  "evidenceImages": [
    "https://example.com/uploads/evidence-01.jpg",
    "https://example.com/uploads/evidence-02.jpg"
  ],
  "items": [
    {
      "orderItemId": 5001,
      "quantity": 1,
      "reason": "Lỏng nắp"
    }
  ]
}
```

### 6.8. Cổng thanh toán & Webhook API

| Method | Endpoint | Actor | Mô tả |
|---|---|---|---|
| POST | `/api/v1/payments/vnpay/ipn` | VNPay (server-to-server) | Nhận kết quả giao dịch từ cổng thanh toán VNPay. |
| POST | `/api/v1/payments/sepay/webhook` | SePay (server-to-server) | Nhận thông báo giao dịch chuyển khoản từ SePay. |
| GET | `/api/v1/payments/vnpay/return` | Trình duyệt Customer (redirect) | VNPay chuyển hướng trình duyệt về đây; chỉ hiển thị, không xác nhận thanh toán. |

Các endpoint này **không** dùng `Authorization: Bearer` như API thông thường — xác thực bằng chữ ký/checksum riêng của từng cổng:

- `POST /api/v1/payments/vnpay/ipn`: xác thực `vnp_SecureHash` (HMAC-SHA512) theo tài liệu VNPay. Sai chữ ký → trả `HTTP 200` với `RspCode` báo lỗi theo đúng quy ước VNPay (VNPay yêu cầu luôn trả `200`, không dùng mã lỗi HTTP để báo trạng thái) và **không** cập nhật dữ liệu.
- `POST /api/v1/payments/sepay/webhook`: xác thực theo API key/chữ ký của SePay gửi kèm header. Sai xác thực → trả `401`, không cập nhật dữ liệu.
- Cả hai endpoint đều idempotent: gọi lại nhiều lần với cùng `gatewayTransactionNo` không được tạo `PAYMENT_TRANSACTION` trùng hoặc cộng dồn hiệu ứng (ví dụ giảm tồn kho thêm lần nữa).

Xử lý khi xác thực hợp lệ:

1. Tìm `PAYMENT_TRANSACTION`/`ORDER` tương ứng theo mã tham chiếu đơn hàng gửi kèm lúc khởi tạo thanh toán.
2. Đối chiếu số tiền nhận được với `ORDER.totalAmount`; lệch số tiền → ghi nhận `FAILED`, không set `PAID`.
3. Nếu khớp và giao dịch thành công: cập nhật `PAYMENT_TRANSACTION.status = SUCCESS`, `ORDER.paymentStatus = PAID`, `ORDER.paidAt = now()`.
4. Nếu giao dịch thất bại: cập nhật `PAYMENT_TRANSACTION.status = FAILED`; `ORDER.paymentStatus` giữ `UNPAID`.
5. Lưu `rawResponse` để phục vụ audit/debug trên môi trường sandbox.

`GET /api/v1/payments/vnpay/return?orderId=1002&...`

Endpoint này chỉ redirect Frontend đến `/checkout/result?orderId=1002` (màn hình Payment Result) — không đọc bất kỳ tham số nào từ query string này để quyết định `paymentStatus`; Frontend phải tự gọi `GET /api/v1/orders/{orderId}` để lấy trạng thái thật.

## 7. Manager & Operations API (ROLE_MANAGER & ROLE_ADMIN)

> Tất cả endpoint trong mục này yêu cầu `Authorization: Bearer <token>` với vai trò **Quản lý vận hành (`ROLE_MANAGER`)** hoặc **Quản trị viên (`ROLE_ADMIN`)**.  
> Phục vụ toàn diện các phân hệ vận hành, sản phẩm xanh, chứng nhận sinh thái, kho bãi, điều phối đơn hàng, logistics, bảo hành - đổi trả và 12 báo cáo kinh doanh.

### 7.1. Quản lý danh mục và thương hiệu

| Method | Endpoint | Mô tả | Thành công |
|---|---|---|---:|
| GET | `/api/v1/admin/categories` | Danh sách tất cả danh mục, gồm cả danh mục tạm ẩn (`isActive = false`). | 200 |
| POST | `/api/v1/admin/categories` | Tạo mới danh mục hàng hóa. | 201 |
| PATCH | `/api/v1/admin/categories/{categoryId}` | Cập nhật tên, mô tả hoặc trạng thái hoạt động của danh mục. | 200 |
| GET | `/api/v1/admin/brands` | Danh sách tất cả thương hiệu, gồm cả thương hiệu tạm ẩn. | 200 |
| POST | `/api/v1/admin/brands` | Tạo mới thương hiệu. | 201 |
| PATCH | `/api/v1/admin/brands/{brandId}` | Cập nhật tên, mô tả hoặc trạng thái của thương hiệu. | 200 |

Payload danh mục / thương hiệu:
```json
{
  "name": "Túi vải & Ba lô tái chế",
  "description": "Túi thân thiện môi trường từ bạt và sợi đay tự nhiên",
  "isActive": true
}
```
*Lưu ý:* Danh mục/thương hiệu đã có sản phẩm liên kết không cho phép xóa cứng; Manager cập nhật `isActive = false` để ẩn khỏi trang người dùng.

### 7.2. Quản lý chứng nhận sinh thái

| Method | Endpoint | Mô tả | Thành công |
|---|---|---|---:|
| GET | `/api/v1/admin/certifications` | Danh sách toàn bộ chứng nhận xanh/sinh thái trong hệ thống. | 200 |
| POST | `/api/v1/admin/certifications` | Thêm chứng nhận sinh thái mới. | 201 |
| PATCH | `/api/v1/admin/certifications/{certificationId}` | Cập nhật tên, cơ quan cấp, huy hiệu icon hoặc trạng thái kích hoạt. | 200 |

Payload chứng nhận:
```json
{
  "name": "Nhãn xanh Việt Nam",
  "description": "Chứng nhận sản phẩm thân thiện môi trường do Bộ Tài nguyên và Môi trường cấp.",
  "iconUrl": "https://example.com/icons/vietnam-green-label.png",
  "isActive": true
}
```

### 7.3. Quản lý sản phẩm và tồn kho

| Method | Endpoint | Mô tả | Thành công |
|---|---|---|---:|
| GET | `/api/v1/admin/products` | Danh sách sản phẩm đầy đủ (kể cả sản phẩm đang ẩn `isVisible = false`); hỗ trợ lọc theo danh mục, thương hiệu, trạng thái, phân trang. | 200 |
| POST | `/api/v1/admin/products` | Khởi tạo sản phẩm mới, thiết lập điểm Eco và lượng tồn kho ban đầu. | 201 |
| GET | `/api/v1/admin/products/{productId}` | Lấy chi tiết thông số kỹ thuật, hình ảnh, chứng nhận để chỉnh sửa. | 200 |
| PATCH | `/api/v1/admin/products/{productId}` | Cập nhật giá, mô tả, vật liệu, điểm Eco, trạng thái hiển thị. | 200 |
| PUT | `/api/v1/admin/products/{productId}/images` | Cập nhật toàn bộ danh sách hình ảnh (chỉ định ảnh đại diện `isPrimary`). | 200 |
| GET | `/api/v1/admin/inventory` | Danh sách theo dõi kho bãi; hỗ trợ `keyword`, `lowStockOnly` (sản phẩm dưới ngưỡng), phân trang. | 200 |
| PATCH | `/api/v1/admin/inventory/{productId}` | Cập nhật số lượng hàng tồn kho thực tế. | 200 |

`POST /api/v1/admin/products` payload:
```json
{
  "name": "Bình giữ nhiệt inox 304 tái chế",
  "categoryId": 1,
  "brandId": 2,
  "sellingPrice": 199000,
  "originalPrice": 259000,
  "ecoScore": 4,
  "materialInfo": "Inox 304 tái chế 80%, ron cao su thiên nhiên, không chứa BPA.",
  "certificationIds": [1, 3],
  "description": "Bình giữ nhiệt phong cách Eco, giữ nóng 12h và lạnh 24h.",
  "isVisible": true,
  "quantityInStock": 50,
  "images": [
    { "url": "https://example.com/images/binh-1.jpg", "isPrimary": true, "displayOrder": 0 },
    { "url": "https://example.com/images/binh-2.jpg", "isPrimary": false, "displayOrder": 1 }
  ]
}
```

*Ràng buộc nghiệp vụ:*
- `originalPrice` (nếu có) phải lớn hơn `sellingPrice` (vi phạm $\to 400$).
- `ecoScore` là số nguyên trong thang điểm từ 1 đến 5 (vi phạm $\to 400$).
- Tất cả ID trong `certificationIds` phải thuộc các chứng nhận đang hoạt động (`isActive = true`).
- Sản phẩm đã phát sinh đơn hàng không có endpoint xóa cứng; Manager cập nhật `isVisible = false` để ngừng phân phối.

### 7.4. Quản lý đơn hàng

| Method | Endpoint | Mô tả | Thành công |
|---|---|---|---:|
| GET | `/api/v1/admin/orders` | Danh sách toàn bộ đơn hàng; hỗ trợ lọc `keyword`, `status`, `paymentStatus`, `paymentMethod`, `fromDate`, `toDate`, phân trang. | 200 |
| GET | `/api/v1/admin/orders/{orderId}` | Chi tiết đơn hàng, dòng sản phẩm, lịch sử giao dịch thanh toán và vận đơn liên quan. | 200 |
| POST | `/api/v1/admin/orders/{orderId}/confirm` | Duyệt xác nhận đơn hàng `PENDING` (chuyển sang `CONFIRMED`). | 200 |
| POST | `/api/v1/admin/orders/{orderId}/cancel` | Hủy đơn `PENDING` hoặc `CONFIRMED`; bắt buộc kèm lý do hủy; tự động hoàn lại tồn kho. | 200 |
| POST | `/api/v1/admin/orders/{orderId}/complete` | Đánh dấu hoàn tất đơn hàng `CONFIRMED` (chuyển sang `COMPLETED`); đơn COD tự động ghi nhận `PAID`. | 200 |
| PATCH | `/api/v1/admin/orders/{orderId}/payment-status` | Ghi nhận thủ công trạng thái thanh toán thành `REFUNDED` (sau khi đã xử lý hoàn tiền ngoài cổng). | 200 |

Ma trận chuyển dịch trạng thái đơn hàng phía Manager:

| Endpoint | Trạng thái trước | Điều kiện thanh toán | Trạng thái sau | Tác động hệ thống |
|---|---|---|---|---|
| `/confirm` | `PENDING` | `COD`, hoặc trực tuyến `paymentStatus = PAID` | `CONFIRMED` | Ghi nhận `confirmedAt`. Khởi tạo vận đơn tự động nếu chưa có. |
| `/cancel` | `PENDING`, `CONFIRMED` | Bất kỳ | `CANCELLED` | Bắt buộc gửi `cancellationReason`. Hoàn kho đúng 1 lần trong transaction. |
| `/complete` | `CONFIRMED` | Bất kỳ | `COMPLETED` | Ghi nhận `completedAt`. Nếu COD $\to$ set `PAID`. Đơn hàng chính thức được tính vào báo cáo doanh thu và cho phép đánh giá. |

### 7.5. Quản lý và điều phối vận chuyển (Shipping Operations)

| Method | Endpoint | Mô tả | Thành công |
|---|---|---|---:|
| GET | `/api/v1/admin/shipping` | Danh sách toàn bộ vận đơn; hỗ trợ lọc `type` (FORWARD/RETURN), `status`, `carrier` (GHN/GHTK/VIETTELPOST), phân trang. | 200 |
| PATCH | `/api/v1/admin/shipping/{trackingNumber}/status` | Cập nhật tiến độ giao nhận vận đơn (vị trí hiện tại, sự kiện mới, chuyển trạng thái). | 200 |
| POST | `/api/v1/admin/shipping/simulator/advance` | Giả lập kích hoạt bước kế tiếp cho 1 vận đơn cụ thể hoặc toàn bộ các vận đơn đang hoạt động. | 200 |

Payload cập nhật trạng thái vận đơn:
```json
{
  "status": "DELIVERED",
  "location": "Quận 1, TP. Hồ Chí Minh",
  "note": "Khách hàng đã nhận hàng và ký nhận thành công."
}
```

*Quy trình 5 bước giao hàng chuẩn:*
`ORDER_CREATED` $\to$ `PICKED_UP` $\to$ `IN_TRANSIT` $\to$ `OUT_FOR_DELIVERY` $\to$ `DELIVERED` (hoặc `FAILED` nếu giao thất bại).

### 7.6. Thẩm định và xử lý đổi trả hàng (Return & Warranty Management)

| Method | Endpoint | Mô tả | Thành công |
|---|---|---|---:|
| GET | `/api/v1/admin/returns` | Danh sách tất cả yêu cầu đổi trả; lọc theo `status`, `type`, `keyword`, phân trang. | 200 |
| GET | `/api/v1/admin/returns/{requestId}` | Chi tiết yêu cầu, danh sách mặt hàng, ảnh bằng chứng lỗi do khách tải lên. | 200 |
| POST | `/api/v1/admin/returns/{requestId}/approve` | Chấp thuận yêu cầu sơ bộ; tự động sinh mã vận đơn thu hồi hàng (`RETURN` shipping order). | 200 |
| POST | `/api/v1/admin/returns/{requestId}/reject` | Bác bỏ yêu cầu đổi trả (bắt buộc nêu rõ lý do từ chối theo chính sách). | 200 |
| POST | `/api/v1/admin/returns/{requestId}/qc` | Nhập biên bản kiểm định chất lượng sản phẩm thực tế nhận về tại kho. | 200 |

Payload phê duyệt sơ bộ (`/approve`):
```json
{
  "staffNote": "Đồng ý tiếp nhận kiểm tra. Đã tạo yêu cầu thu hồi hàng qua bưu tá GHN.",
  "assignedCarrier": "GHN",
  "returnAddress": "Tổng kho EcoMart - 12 Đường A, Phường B, Quận C, TP.HCM"
}
```

Payload từ chối (`/reject`):
```json
{
  "rejectionReason": "Sản phẩm đã vượt quá thời hạn 7 ngày kể từ khi nhận hàng, hoặc tem niêm phong đã bị rách rời."
}
```

Payload kết quả thẩm định QC kho (`/qc`):
```json
{
  "qcPassed": true,
  "qcNote": "Sản phẩm lỗi bo mạch sạc từ nhà sản xuất, ngoại quan còn mới, đủ phụ kiện.",
  "action": "RESTOCK_AND_REFUND"
}
```
*Giá trị `action` khả dụng:* `RESTOCK_AND_REFUND` (nhập kho & hoàn tiền cho khách), `REPAIR_AND_RETURN` (bảo hành sửa chữa và gửi trả lại khách), `REJECT_AFTER_QC` (trả hàng về cho khách do lỗi phát sinh từ người sử dụng).

### 7.7. Quản lý điều khoản và chính sách bán hàng

| Method | Endpoint | Mô tả | Thành công |
|---|---|---|---:|
| GET | `/api/v1/admin/policies` | Danh sách toàn bộ các điều khoản & chính sách bán hàng trên sàn. | 200 |
| GET | `/api/v1/admin/policies/{id}` | Chi tiết một chính sách theo ID. | 200 |
| POST | `/api/v1/admin/policies` | Soạn thảo và ban hành chính sách mới. | 201 |
| PUT | `/api/v1/admin/policies/{id}` | Chỉnh sửa nội dung, tiêu đề, ngày hiệu lực hoặc trạng thái áp dụng của chính sách. | 200 |
| DELETE | `/api/v1/admin/policies/{id}` | Xóa một chính sách không còn hiệu lực. | 200 |

Payload chính sách:
```json
{
  "type": "RETURN_POLICY",
  "title": "Chính sách đổi trả hàng sinh thái 7 ngày miễn phí",
  "content": "Toàn bộ sản phẩm lỗi kỹ thuật hoặc bao bì hư hỏng do vận chuyển được đổi trả 1:1 trong 7 ngày...",
  "effectiveDate": "2026-01-01T00:00:00Z",
  "isActive": true
}
```

### 7.8. Kiểm duyệt đánh giá sản phẩm

| Method | Endpoint | Mô tả | Thành công |
|---|---|---|---:|
| GET | `/api/v1/admin/reviews` | Danh sách toàn bộ đánh giá sản phẩm; hỗ trợ lọc `productId`, `isVisible`, phân trang. | 200 |
| PATCH | `/api/v1/admin/reviews/{reviewId}/visibility` | Ẩn review vi phạm tiêu chuẩn cộng đồng hoặc hiển thị lại đánh giá. | 200 |

Payload ẩn / hiện review:
```json
{
  "isVisible": false
}
```

### 7.9. Quản lý nội dung trang thông tin & tin nhắn liên hệ

| Method | Endpoint | Mô tả | Thành công |
|---|---|---|---:|
| GET | `/api/v1/admin/contact-messages` | Danh sách tin nhắn khách hàng gửi qua form Liên hệ; hỗ trợ lọc `status`, phân trang. | 200 |
| GET | `/api/v1/admin/contact-messages/{messageId}` | Chi tiết tin nhắn, email và số điện thoại người gửi. | 200 |
| PATCH | `/api/v1/admin/contact-messages/{messageId}/resolve` | Đánh dấu tin nhắn đã được nhân viên chăm sóc khách hàng giải quyết. | 200 |
| GET | `/api/v1/admin/pages` | Danh sách các trang nội dung tĩnh (Giới thiệu, Tầm nhìn xanh, Hướng dẫn mua hàng). | 200 |
| GET | `/api/v1/admin/pages/{slug}` | Chi tiết nội dung trang theo `slug`. | 200 |
| PATCH | `/api/v1/admin/pages/{slug}` | Cập nhật tiêu đề và nội dung HTML/Markdown của trang. | 200 |

### 7.10. Hệ thống 12 báo cáo kinh doanh & phân tích chuyên sâu

> Cả Manager và Admin đều có quyền khai thác toàn bộ 12 báo cáo này để phân tích và tối ưu hóa hiệu quả hoạt động kinh doanh.

| STT | Endpoint | Mô tả báo cáo | Query Parameters | Dữ liệu trả về chính |
|---|---|---|---|---|
| 1 | `GET /api/v1/admin/reports/dashboard-summary` | Tổng quan chỉ số KPI thời gian thực | Không có | Doanh thu hôm nay/tháng này, tổng đơn hoàn tất, khách hàng mới, sản phẩm cảnh báo tồn. |
| 2 | `GET /api/v1/admin/reports/revenue` | Báo cáo doanh thu & biến động định kỳ | `fromDate`, `toDate`, `groupBy` (DAY, WEEK, MONTH) | Tổng doanh thu, giá trị đơn trung bình (AOV), biểu đồ xu hướng theo từng mốc thời gian. |
| 3 | `GET /api/v1/admin/reports/top-selling-products` | Top sản phẩm bán chạy nhất | `limit` (mặc định 5), `fromDate`, `toDate` | Danh sách sản phẩm, số lượng đã bán, doanh số thu về, tỷ trọng đóng góp. |
| 4 | `GET /api/v1/admin/reports/sales-by-category` | Cơ cấu doanh số theo danh mục hàng hóa | `fromDate`, `toDate` | Tên danh mục, tổng tiền bán, số lượng sản phẩm, phần trăm thị phần doanh số. |
| 5 | `GET /api/v1/admin/reports/sales-by-brand` | Cơ cấu doanh số theo thương hiệu đối tác | `fromDate`, `toDate` | Tên thương hiệu, tổng doanh thu phát sinh, số đơn hàng. |
| 6 | `GET /api/v1/admin/reports/payment-methods` | Tỷ trọng phương thức thanh toán | `fromDate`, `toDate` | Số lượng đơn và giá trị thanh toán chia theo COD, VNPay, SePay. |
| 7 | `GET /api/v1/admin/reports/customer-growth` | Tốc độ gia tăng người dùng mới | `fromDate`, `toDate`, `groupBy` | Số lượng tài khoản đăng ký mới theo ngày/tháng, tốc độ tăng trưởng so với kỳ trước. |
| 8 | `GET /api/v1/admin/reports/top-customers` | Khách hàng VIP chi tiêu cao nhất | `limit` (mặc định 5) | Tên khách hàng, email, số điện thoại, tổng số đơn đã đặt, tổng chi tiêu tích lũy. |
| 9 | `GET /api/v1/admin/reports/customer-insights` | Sức khỏe tệp khách hàng & rủi ro | Không có | Tỷ lệ khách quay lại mua (Retention Rate), khách hàng có nguy cơ rời bỏ (At Risk), giá trị vòng đời (LTV). |
| 10 | `GET /api/v1/admin/reports/inventory-alerts` | Báo cáo & cảnh báo an toàn tồn kho | `threshold` (mặc định 5) | Danh sách sản phẩm sắp hết hàng, đã hết hàng (out-of-stock), giá trị tồn kho tồn đọng. |
| 11 | `GET /api/v1/admin/reports/review-insights` | Thống kê chất lượng & sự hài lòng | Không có | Điểm đánh giá trung bình toàn sàn, phân bổ số sao (1-5 sao), tỷ lệ đánh giá tích cực/tiêu cực. |
| 12 | `GET /api/v1/admin/reports/eco-impact` | Thống kê chỉ số tác động sinh thái | Không có | Tổng điểm xanh Eco Point đã tích lũy, lượng rác thải nhựa ước tính đã cắt giảm, số sản phẩm xanh tiêu thụ. |

## 8. Admin Only System & Security API (ROLE_ADMIN độc quyền)

> **CẢNH BÁO BẢO MẬT:** Các endpoint trong mục này **BẮT BUỘC** tài khoản phải có quyền Quản trị viên tối cao (`ROLE_ADMIN`).  
> Tài khoản có vai trò Quản lý vận hành (`ROLE_MANAGER`), Khách hàng (`ROLE_CUSTOMER`) hoặc Chưa xác thực (`Guest`) khi gọi vào các endpoint này sẽ bị từ chối truy cập ngay tại tầng Security với mã phản hồi `HTTP 403 Forbidden`.

### 8.1. Quản trị tài khoản và phân quyền người dùng

| Method | Endpoint | Mô tả | Quyền yêu cầu | Thành công |
|---|---|---|---|---:|
| GET | `/api/v1/admin/users` | Lấy danh sách tài khoản người dùng toàn sàn; hỗ trợ tìm kiếm `keyword` (theo tên, email, SĐT), lọc theo trạng thái `isActive`, phân trang. | `ROLE_ADMIN` | 200 |
| PATCH | `/api/v1/admin/users/{userId}/status` | Khóa tài khoản (`isActive = false`) hoặc mở khóa tài khoản người dùng vi phạm quy chế sàn. | `ROLE_ADMIN` | 200 |

`PATCH /api/v1/admin/users/{userId}/status` payload:
```json
{
  "isActive": false,
  "reason": "Phát hiện hành vi tạo tài khoản ảo để gian lận khuyến mãi hoặc spam đánh giá tiêu cực."
}
```

*Quy tắc nghiệp vụ:*
- Admin không thể tự khóa tài khoản của chính mình.
- Khi một tài khoản bị khóa (`isActive = false`), toàn bộ access token hiện tại của tài khoản đó lập tức bị vô hiệu hóa; các lần đăng nhập tiếp theo sẽ bị từ chối với thông báo: *"Tài khoản của bạn đã bị khóa bởi Quản trị viên."*

### 8.2. Cấu hình bảo mật hệ thống & cổng kết nối (Store & Secrets Settings)

| Method | Endpoint | Mô tả | Quyền yêu cầu | Thành công |
|---|---|---|---|---:|
| GET | `/api/v1/settings` | Lấy thông tin cấu hình công khai của cửa hàng (Hotline, Email, Địa chỉ, Tọa độ bản đồ Google Maps). | Public (Không cần token) | 200 |
| PATCH | `/api/v1/admin/settings` | Cập nhật cấu hình cửa hàng, tham số kết nối cổng thanh toán VNPay, SePay, cấu hình gửi mail Resend và thông tin bảo mật nền tảng. | `ROLE_ADMIN` | 200 |

`PATCH /api/v1/admin/settings` payload:
```json
{
  "storePhone": "0281234567",
  "storeEmail": "contact@ecomart.vn",
  "storeAddress": "12 Đường A, Phường B, Quận C, TP. Hồ Chí Minh",
  "mapEmbedUrl": "https://www.google.com/maps/embed?pb=...",
  "vnpayTmnCode": "ECOMART_TMN",
  "vnpayHashSecret": "SECURE_HASH_SECRET_KEY",
  "sepayApiKey": "SEPAY_PRODUCTION_TOKEN",
  "resendApiKey": "re_123456789"
}
```

*Cơ chế cập nhật:*
- Chỉ gửi các cặp key-value cần cập nhật (Partial update).
- Hệ thống áp dụng cơ chế upsert theo `settingKey`: nếu key đã tồn tại thì cập nhật giá trị mới, nếu chưa có thì khởi tạo bản ghi mới; tuyệt đối không tạo bản ghi trùng lặp key.
- Toàn bộ thao tác cập nhật cấu hình Secrets bảo mật được lưu vết lịch sử trong hệ thống audit log.

## 9. Bảng ánh xạ Business Rules quan trọng

| Business Rule | API thực thi | Phân quyền áp dụng |
|---|---|---|
| Email phải duy nhất | `POST /api/v1/auth/register` trả `409 Conflict` khi email đã tồn tại. | Guest |
| Phân quyền nghiêm ngặt Admin vs Manager | `/api/v1/admin/users/**` và `/api/v1/admin/settings/**` chặn `403 Forbidden` đối với `ROLE_MANAGER`. | `ROLE_ADMIN` độc quyền |
| Vận hành kinh doanh đồng bộ | Danh mục, sản phẩm, đơn hàng, vận chuyển, đổi trả, 12 báo cáo được thao tác bởi cả Manager và Admin. | `ROLE_MANAGER`, `ROLE_ADMIN` |
| Không đặt hàng khi giỏ trống | `POST /api/v1/orders` trả `422 Unprocessable Content`. | Customer |
| Khóa tồn kho khi checkout | `POST /api/v1/orders` kiểm tra và trừ tồn kho trong cùng database transaction bằng cơ chế Pessimistic Locking. | Customer |
| Phương thức thanh toán hợp lệ | `POST /api/v1/orders` chỉ chấp nhận `paymentMethod` là `COD`, `VNPAY` hoặc `SEPAY`. | Customer |
| Xác thực Webhook cổng thanh toán | `POST /api/v1/payments/vnpay/ipn`, `POST /api/v1/payments/sepay/webhook` kiểm tra chữ ký HMAC-SHA512/API Key; từ chối cập nhật nếu sai lệch. | Webhook Gateway |
| Chỉ xác nhận đơn online đã thanh toán | `POST /api/v1/admin/orders/{orderId}/confirm` trả `409 Conflict` nếu đơn trực tuyến có `paymentStatus ≠ PAID`. | Manager, Admin |
| Hủy đơn hoàn tồn kho tự động | Mọi thao tác hủy đơn thành công (`/cancel`) của Customer hoặc Manager/Admin đều hoàn trả tồn kho đúng 1 lần trong transaction. | Customer, Manager, Admin |
| Đơn hoàn tất mới được ghi nhận doanh thu | `GET /api/v1/admin/reports/revenue` và các báo cáo phân tích chỉ hạch toán các đơn đạt trạng thái `COMPLETED`. | Manager, Admin |
| Điều kiện đánh giá sản phẩm | `POST /api/v1/reviews` chỉ cho phép đánh giá các mặt hàng (`orderItemId`) thuộc đơn đã `COMPLETED` của chính Customer đó. | Customer |
| Ràng buộc giá sản phẩm | `POST`/`PATCH /api/v1/admin/products` trả `400 Bad Request` nếu `originalPrice ≤ sellingPrice`. | Manager, Admin |
| Thang điểm sinh thái chuẩn | `POST`/`PATCH /api/v1/admin/products` trả `400 Bad Request` nếu `ecoScore` không nằm trong khoảng 1 đến 5. | Manager, Admin |
| Quy trình giao vận 5 bước | Vận đơn tuần tự: `ORDER_CREATED` $\to$ `PICKED_UP` $\to$ `IN_TRANSIT` $\to$ `OUT_FOR_DELIVERY` $\to$ `DELIVERED`. | Manager, Admin |
| Thẩm định đổi trả & QC kho | Yêu cầu đổi trả phải qua bước Manager phê duyệt sơ bộ $\to$ thu hồi hàng $\to$ QC kiểm định kho trước khi hoàn tiền. | Manager, Admin |
| Bảo toàn dữ liệu liên kết | Tuyệt đối không xóa cứng sản phẩm, danh mục, chứng nhận, đơn hàng đã phát sinh giao dịch. | Manager, Admin |

## 10. Ví dụ lỗi nghiệp vụ

### 10.1. Không đủ tồn kho khi đặt hàng

```http
HTTP/1.1 422 Unprocessable Content
```

```json
{
  "success": false,
  "message": "Một hoặc nhiều sản phẩm trong giỏ hàng không đủ tồn kho.",
  "errors": {
    "items": [
      {
        "productId": 101,
        "requestedQuantity": 5,
        "availableQuantity": 2
      }
    ]
  }
}
```

### 10.2. Manager cố ý truy cập API của Admin (Từ chối phân quyền)

```http
HTTP/1.1 403 Forbidden
```

```json
{
  "success": false,
  "message": "Truy cập bị từ chối: Tài khoản của bạn không có đặc quyền Quản trị viên (ROLE_ADMIN) để thực hiện chức năng này.",
  "data": null
}
```

### 10.3. Hủy đơn sai trạng thái

```http
HTTP/1.1 409 Conflict
```

```json
{
  "success": false,
  "message": "Đơn hàng không thể hủy khi đã chuyển sang trạng thái Đang vận chuyển hoặc Đã hoàn thành."
}
```

### 10.4. Xác nhận đơn online chưa thanh toán

```http
HTTP/1.1 409 Conflict
```

```json
{
  "success": false,
  "message": "Không thể xác nhận đơn hàng thanh toán online khi trạng thái thanh toán chưa chuyển thành PAID."
}
```

### 10.5. Đánh giá không đủ điều kiện

```http
HTTP/1.1 422 Unprocessable Content
```

```json
{
  "success": false,
  "message": "Chỉ có thể đánh giá sản phẩm trong đơn hàng đã hoàn thành và bạn chưa từng đánh giá trước đó."
}
```

### 10.6. Webhook chữ ký không hợp lệ từ cổng thanh toán

```http
HTTP/1.1 200 OK
```

```json
{
  "RspCode": "97",
  "Message": "Invalid checksum signature"
}
```

*(Ghi chú: Theo quy chuẩn của cổng VNPay, kết quả xử lý IPN luôn trả về HTTP 200 kèm `RspCode` trong phần thân để cổng ghi nhận trạng thái xác thực).*

## 11. Yêu cầu kiểm thử API tối thiểu

1. **Kiểm thử phân quyền vai trò (Role-based Access Control):**
   - Guest không thể truy cập bất kỳ endpoint nào yêu cầu Token.
   - Customer không thể xem hoặc can thiệp vào đơn hàng, giỏ hàng, địa chỉ của Customer khác.
   - Manager (`ROLE_MANAGER`) truy cập thành công toàn bộ các endpoint vận hành và 12 báo cáo thuộc `/api/v1/admin/categories`, `/products`, `/orders`, `/shipping`, `/returns`, `/reports`.
   - Manager (`ROLE_MANAGER`) bị chặn ngay lập tức với mã `403 Forbidden` khi gọi vào `/api/v1/admin/users/**` hoặc `/api/v1/admin/settings/**`.
   - Admin (`ROLE_ADMIN`) có quyền truy cập toàn diện tất cả các endpoint trong hệ thống.
2. **Kiểm thử giỏ hàng & Đặt hàng:**
   - Kiểm tra đặt hàng với giỏ rỗng trả mã lỗi `422`.
   - Kiểm tra tranh chấp tồn kho với số lượng mua lớn hơn tồn kho thực tế trả `422`.
   - Đặt hàng thành công tạo đơn `PENDING`, trừ tồn kho tức thì và lưu trữ snapshot giá/địa chỉ.
3. **Kiểm thử quy trình đơn hàng & Hoàn kho:**
   - Customer chỉ có quyền hủy đơn khi trạng thái là `PENDING`.
   - Manager/Admin có quyền hủy đơn khi trạng thái là `PENDING` hoặc `CONFIRMED`.
   - Mọi thao tác hủy đơn thành công phải hoàn trả số lượng hàng về kho đúng 1 lần trong transaction.
4. **Kiểm thử cổng thanh toán trực tuyến:**
   - Đơn thanh toán VNPay/SePay chỉ được xác nhận (`/confirm`) khi `paymentStatus = PAID`.
   - Giả lập gọi Webhook nhiều lần với cùng mã giao dịch (`gatewayTransactionNo`) không gây trùng lặp bản ghi hoặc trừ kho lần 2 (Đảm bảo tính Idempotency).
   - Sai lệch chữ ký hoặc sai số tiền thanh toán thực tế trả thông báo lỗi và giữ nguyên trạng thái đơn hàng.
5. **Kiểm thử chu trình logistics & Đổi trả:**
   - Vận đơn tiến triển tuần tự theo 5 bước trạng thái giao hàng.
   - Đổi trả hàng chỉ hợp lệ khi đơn hàng gốc đã `COMPLETED` và trong thời hạn chính sách quy định (7 ngày).
   - Quy trình QC kho cập nhật đúng loại hành động: hoàn tiền hoặc gửi trả lại khách.
6. **Kiểm thử toàn vẹn dữ liệu:**
   - Không cho phép xóa cứng danh mục, thương hiệu, sản phẩm hay đơn hàng đã có dữ liệu ràng buộc.
   - Các API cập nhật chỉ thay đổi trạng thái kích hoạt (`isActive`, `isVisible`) để duy trì tính toàn vẹn của lịch sử đơn hàng.
