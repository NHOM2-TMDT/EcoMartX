# 📋 EcoMart Frontend — Danh Sách Kiểm Tra Triển Khai (Module Checklist)

> **Quy tắc thực hiện**:
> - Mỗi phân hệ (Module) được triển khai riêng biệt, kiểm tra hoàn chỉnh trước khi chuyển sang module tiếp theo.
> - Sau khi hoàn tất mỗi Module: Thực hiện kiểm tra giao diện, xác thực gọi API, kiểm tra responsive và **tạo 1 commit riêng biệt rõ ràng** (theo chuẩn Conventional Commits).
> - Mã nguồn tuân thủ: React 18, React Router v6, TailwindCSS, Axios Interceptor (Refresh Token), Lucide Icons, xử lý Loading/Empty/Error states và Accessibility (a11y).

---

## 🛠️ Giai Đoạn 0: Core Infrastructure & State Architecture
- [ ] **0.1. Axios Client & Interceptor (`src/services/axiosClient.ts`)**:
  - [ ] Base URL cấu hình linh hoạt từ `VITE_API_URL` (mặc định `http://localhost:8081`).
  - [ ] Request Interceptor: Tự động đính kèm header `Authorization: Bearer <accessToken>`.
  - [ ] Response Interceptor: Bắt lỗi 401 tự động gọi `POST /api/v1/auth/refresh-token` với `refreshToken` để cấp lại `accessToken` mới mà không ngắt quãng phiên người dùng.
  - [ ] Bắt lỗi 429: Hiển thị Toast cảnh báo Cooldown / Rate Limit kèm đếm ngược.
  - [ ] Xử lý định dạng lỗi chuẩn (`{ success: false, message: "..." }`).
- [ ] **0.2. Toast Notification Context (`src/context/ToastContext.tsx`)**:
  - [ ] Hệ thống Toast góc trên màn hình (Success, Error, Warning, Info) có animation và tự đóng sau 3.5s.
- [ ] **0.3. Master Layouts & Routing (`src/routes/AppRoutes.tsx`)**:
  - [ ] `MainLayout.tsx`: Header, Navigation Bar, Breadcrumb, Footer.
  - [ ] `AdminLayout.tsx`: Sidebar điều hướng quản trị, Topbar, Profile Menu.
  - [ ] Route Guards: `ProtectedRoute`.

---

## 🔐 Module 1: Auth & Security Core + Email OTP & Anti-Spam
- [ ] **1.1. API Service & State**:
  - [ ] `src/services/authApi.ts`: `register`, `verifyEmail`, `resendOtp`, `login`, `refreshToken`, `forgotPassword`, `resetPasswordOtp`, `getMe`.
  - [ ] `src/context/AuthContext.tsx`: Quản lý `currentUser`, `token`, `role`, `login()`, `logout()`, `verifyEmail()`.
- [ ] **1.2. Màn hình & Components**:
  - [ ] `src/pages/LoginPage.tsx`: Đăng nhập bằng Email/Password, validation, phân luồng điều hướng theo Role (`ADMIN` $\to$ `/admin`, `CUSTOMER` $\to$ `/`).
  - [ ] `src/pages/RegisterPage.tsx`: Form đăng ký Customer $\to$ Mở Modal Nhập Mã OTP 6 Số (Resend API) với đếm ngược 60 giây và cảnh báo tối đa 5 lần thử.
  - [ ] `src/pages/ForgotPasswordPage.tsx`: Luồng 2 bước: Nhập email nhận OTP $\to$ Nhập OTP và mật khẩu mới.
- [ ] **Git Commit**: `feat(fe-auth): Implement Module 1 Auth, Resend Email OTP verification, anti-spam and refresh token`

---

## 👤 Module 2: User Profile Management
- [ ] **2.1. API Service**:
  - [ ] `src/services/userApi.ts`: `getProfile`, `updateProfile`, `changePassword`, `adminGetUsers`, `adminToggleUserStatus`.
- [ ] **2.2. Màn hình Khách Hàng & Quản Trị**:
  - [ ] `src/pages/ProfilePage.tsx`: Xem & cập nhật thông tin cá nhân (Họ tên, SĐT, Email hiển thị readonly kèm badge "Đã xác thực"), Form đổi mật khẩu bảo mật.
  - [ ] `src/pages/admin/AdminUserPage.tsx`: Bảng danh sách khách hàng, tìm kiếm theo tên/email, toggle trạng thái hoạt động (`isActive`).
- [ ] **Git Commit**: `feat(fe-user): Implement Module 2 User profile, change password and admin user management`

---

## 📍 Module 3: Address Book Management
- [ ] **3.1. API Service**:
  - [ ] `src/services/addressApi.ts`: `getAddresses`, `createAddress`, `updateAddress`, `deleteAddress`, `setDefaultAddress`.
- [ ] **3.2. Màn hình & Components**:
  - [ ] Modal/Form thêm/sửa địa chỉ trong `ProfilePage.tsx` hoặc `CheckoutPage.tsx`.
  - [ ] Tích hợp Address Selector vào trang Checkout.
- [ ] **Git Commit**: `feat(fe-address): Implement Module 3 Address book management and checkout address selector`

---

## 📂 Module 4 & 5: Category & Brand Management
- [ ] **4.1. API Services**:
  - [ ] `src/services/categoryApi.ts`: `getCategories`, `getActiveCategories`, `adminCreateCategory`, `adminUpdateCategory`, `adminToggleCategory`.
  - [ ] `src/services/brandApi.ts`: `getBrands`, `getActiveBrands`, `adminCreateBrand`, `adminUpdateBrand`, `adminToggleBrand`.
- [ ] **4.2. Giao diện Người Dùng & Admin**:
  - [ ] `src/components/layout/Header.tsx`: Menu điều hướng danh mục.
  - [ ] `src/pages/admin/AdminCategoryPage.tsx`: CRUD danh mục, toggle ẩn/hiện.
  - [ ] `src/pages/admin/AdminBrandPage.tsx`: CRUD thương hiệu đối tác, toggle hoạt động.
- [ ] **Git Commit**: `feat(fe-category-brand): Implement Module 4 & 5 Category and Brand management for User & Admin`

---

## 🌿 Module 6: Product Catalog, Images, Inventory & Green Certifications
- [ ] **6.1. API Services**:
  - [ ] `src/services/productApi.ts`: `getProducts` (Filter, Search, Sort, Pagination), `getProductById`, `adminCreateProduct`, `adminUpdateProduct`, `adminToggleProduct`.
  - [ ] `src/services/certificationApi.ts`: `getCertifications`, `adminCreateCert`, `adminUpdateCert`.
- [ ] **6.2. Màn hình Khách Hàng (Customer Portal)**:
  - [ ] `src/components/product/ProductCard.tsx`: Card sản phẩm hiện đại, thumbnail, giá bán, giá cũ gạch ngang (% giảm), **Badge Eco-Score (1-5 lá xanh)**, tag chứng nhận.
  - [ ] `src/pages/ProductListPage.tsx`: Bộ lọc Sidebar đa tiêu chí (Danh mục, Hãng, Khoảng giá, **Chứng nhận Nhãn Xanh**, **Điểm Eco-Score tối thiểu**), Thanh sắp xếp, Phân trang Pagination, Search keyword.
  - [ ] `src/pages/ProductDetailPage.tsx`: Gallery ảnh lớn/thumbnail, thông số vật liệu xanh, danh sách chứng nhận sinh thái, bộ chọn số lượng có kiểm tra tồn kho, tabs mô tả và đánh giá.
- [ ] **6.3. Màn hình Quản Trị (Admin Portal)**:
  - [ ] `src/pages/admin/AdminProductPage.tsx`: Form thêm/sửa sản phẩm đầy đủ (Tên, Giá, Giá cũ, Điểm Eco-Score 1-5, Vật liệu, Multi-select chứng nhận xanh, Gallery ảnh, Toggle ẩn/hiện).
  - [ ] `src/pages/admin/AdminCertificationPage.tsx`: Quản lý chứng nhận sinh thái Eco (Tên, Mô tả, Icon).
- [ ] **Git Commit**: `feat(fe-catalog): Implement Module 6 Product catalog, eco-score filters, details and certification admin`

---

## 🛒 Module 7: Shopping Cart Management
- [ ] **7.1. API Service & State**:
  - [ ] `src/services/cartApi.ts`: `getCart`, `addToCart`, `updateCartItem`, `removeCartItem`, `clearCart`.
  - [ ] `src/context/CartContext.tsx`: Lưu trữ giỏ hàng, đồng bộ realtime khi thêm/sửa/xóa, tính tổng tiền, kiểm tra tồn kho.
- [ ] **7.2. Giao diện**:
  - [ ] Header: Icon giỏ hàng với badge số lượng cập nhật tức thì.
  - [ ] `src/pages/CartPage.tsx`: Bảng sản phẩm trong giỏ, bộ tăng/giảm số lượng (Stepper) giới hạn theo tồn kho, xóa từng món hoặc xóa tất cả, bảng tóm tắt đơn hàng.
- [ ] **Git Commit**: `feat(fe-cart): Implement Module 7 Shopping cart management with realtime stock sync`

---

## 📦 Module 8: Order Management & Checkout
- [ ] **8.1. API Service**:
  - [ ] `src/services/orderApi.ts`: `checkout`, `getMyOrders`, `getOrderByCode`, `cancelOrder`, `retryPayment`, `adminGetOrders`, `adminUpdateOrderStatus`, `adminCancelOrder`.
- [ ] **8.2. Màn hình Khách Hàng**:
  - [ ] `src/pages/CheckoutPage.jsx` $\to$ `CheckoutPage.tsx`: Chọn địa chỉ nhận hàng, xem lại danh sách mua & giá snapshot, chọn phương thức thanh toán (`COD`, `SEPAY`, `VNPAY`), nút "Xác nhận đặt hàng".
  - [ ] `src/pages/OrderHistoryPage.tsx`: Danh sách đơn hàng phân theo Tab trạng thái (`Tất cả`, `Chờ xác nhận`, `Đã xác nhận`, `Hoàn thành`, `Đã hủy`).
  - [ ] `src/pages/OrderDetailPage.tsx`: Thông tin chi tiết đơn hàng, Stepper tiến trình đơn, bảng sản phẩm đã mua, nút **"Hủy đơn hàng"** khi đơn còn `PENDING`, nút **"Thanh toán lại"** khi đơn online chưa thanh toán.
- [ ] **8.3. Màn hình Quản Trị**:
  - [ ] `src/pages/admin/AdminOrderPage.tsx` & `AdminOrderDetailPage.tsx`: Danh sách đơn hàng, lọc theo trạng thái xử lý & thanh toán, cập nhật trạng thái (`PENDING` $\to$ `CONFIRMED` $\to$ `COMPLETED`), hủy đơn kèm lý do.
- [ ] **Git Commit**: `feat(fe-order): Implement Module 8 Order management, checkout flow, timeline and admin processing`

---

## 💳 Module 9: Payment Gateways (VNPay & SePay VietQR)
- [ ] **9.1. API Service & VietQR Modal**:
  - [ ] `src/services/paymentApi.ts`: `getVNPayUrl`, `verifyVNPayReturn`, `getTransactionStatus`.
  - [ ] Modal VietQR SePay (`https://img.vietqr.io/image/...`): Mã QR Napas 247 động, số tiền, nội dung chuyển khoản `EM-XXXXXXXX`, tự động Polling kiểm tra trạng thái thanh toán.
- [ ] **9.2. Màn hình Kết Quả**:
  - [ ] `src/pages/VNPayReturnPage.tsx`: Xử lý khi khách quay lại từ Cổng VNPay, xác nhận thông báo kết quả và điều hướng về đơn hàng.
- [ ] **Git Commit**: `feat(fe-payment): Implement Module 9 Payment gateway integration with dynamic VietQR modal and VNPay return`

---

## ⭐ Module 10: Product Review Management
- [ ] **10.1. API Service**:
  - [ ] `src/services/reviewApi.ts`: `createReview`, `getProductReviews`, `getMyReviews`, `adminGetReviews`, `adminToggleReview`.
- [ ] **10.2. Giao diện**:
  - [ ] Modal/Form đánh giá: Cho phép khách đánh giá 1-5 sao và viết nhận xét cho sản phẩm trong đơn đã `COMPLETED`.
  - [ ] Product Reviews section trong `ProductDetailPage.tsx`: Khối đánh giá trong trang chi tiết sản phẩm.
  - [ ] `src/pages/admin/AdminReviewPage.tsx`: Bảng quản trị đánh giá, nút ẩn/hiện đánh giá.
- [ ] **Git Commit**: `feat(fe-review): Implement Module 10 Product review submission, display and admin moderation`

---

## 📝 Module 11: Content Pages, Contact & Store Settings
- [ ] **11.1. API Services**:
  - [ ] `src/services/contactApi.ts`, `src/services/contentApi.ts`, `src/services/storeSettingApi.ts`.
- [ ] **11.2. Màn hình Khách Hàng**:
  - [ ] `src/pages/ContactPage.tsx`: Form gửi liên hệ/feedback + Thông tin cửa hàng (Hotline, Email, Địa chỉ) + Bản đồ Google Maps nhúng.
  - [ ] `src/pages/ContentPage.tsx`: Đọc nội dung động 3 trang chính sách (`/pages/return-policy`, `/pages/warranty-policy`, `/pages/shipping-policy`).
  - [ ] `src/components/layout/Footer.tsx`: Liên kết các trang chính sách, thông tin sinh thái EcoMart.
- [ ] **11.3. Màn hình Quản Trị**:
  - [ ] `src/pages/admin/AdminContentPage.tsx`: Soạn thảo nội dung các trang chính sách.
  - [ ] `src/pages/admin/AdminSettingsPage.tsx`: Cập nhật Hotline, Email, Địa chỉ và đường dẫn nhúng Google Maps.
- [ ] **Git Commit**: `feat(fe-content): Implement Module 11 Contact form, dynamic policy pages and store settings admin`

---

## 📊 Module 12: Admin Dashboard & Intelligence Center
- [ ] **12.1. API Service**:
  - [ ] `src/services/reportApi.ts`: Kết nối toàn bộ 12 APIs phân tích JPQL của Backend (`dashboard-summary`, `revenue`, `top-selling-products`, `sales-by-category`, `sales-by-brand`, `payment-methods`, `customer-growth`, `top-customers`, `customer-insights`, `inventory-alerts`, `review-insights`, `eco-impact`).
- [ ] **12.2. Giao diện Intelligence Center (`src/pages/admin/AdminDashboardPage.tsx`)**:
  - [ ] 4 Thẻ KPI: Doanh thu thực tế, Tổng đơn hàng hoàn thành, Khách hàng mới, Sản phẩm trong kho.
  - [ ] Biểu đồ Doanh thu chu kỳ (Bộ chuyển đổi `DAY`, `MONTH`, `YEAR`).
  - [ ] Bảng Top sản phẩm bán chạy nhất.
  - [ ] Biểu đồ tỷ trọng doanh thu theo Danh mục & Thương hiệu.
  - [ ] Biểu đồ phân tích Phương thức thanh toán (COD vs VNPay vs SePay).
  - [ ] Tăng trưởng khách hàng mới & Bảng Khách hàng VIP.
  - [ ] Bảng cảnh báo sản phẩm sắp hết hàng.
  - [ ] Báo cáo CSAT & Cảnh báo review xấu.
  - [ ] Bộ đếm Tác động Sinh thái Eco-Impact.
- [ ] **Git Commit**: `feat(fe-report): Implement Module 12 Admin Dashboard and Intelligence Center with 12 JPQL APIs`


---

## 🏁 Giai Đoạn Cuối: Hoàn Thiện, Responsive & Build Verification
- [ ] Kiểm tra responsive toàn bộ ứng dụng trên Desktop, Tablet và Mobile.
- [ ] Kiểm tra toàn bộ luồng người dùng (E2E flows): Đăng ký OTP $\to$ Mua hàng $\to$ Quét VietQR $\to$ Giao hàng $\to$ Đánh giá.
- [ ] Chạy `npm run build` để xác nhận 0 lỗi cú pháp / type error.
- [ ] **Git Commit**: `chore: Complete frontend verification and production build`
