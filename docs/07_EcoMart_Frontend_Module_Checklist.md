# 📋 EcoMart Frontend — Danh Sách Kiểm Tra Triển Khai (Module Checklist)

> **Quy tắc thực hiện**:
> - Mỗi phân hệ (Module) được triển khai riêng biệt, kiểm tra hoàn chỉnh trước khi chuyển sang module tiếp theo.
> - Sau khi hoàn tất mỗi Module: Thực hiện kiểm tra giao diện, xác thực gọi API, kiểm tra responsive và **tạo 1 commit riêng biệt rõ ràng** (theo chuẩn Conventional Commits).
> - Mã nguồn tuân thủ: React 18, React Router v6, TailwindCSS, Axios Interceptor (Refresh Token), Lucide Icons, xử lý Loading/Empty/Error states và Accessibility (a11y).
> - **Phân định rõ 3 Portal**:
>   - **Customer Portal**: Mua sắm xanh, giỏ hàng, thanh toán COD / SePay VietQR / VNPay, theo dõi vận đơn 5 bước, đổi trả.
>   - **Manager Portal (`/manager/*`)**: Quản lý hàng hóa, tồn kho, duyệt đơn, vận đơn, thẩm định QC đổi trả, chính sách & CSKH, 12 báo cáo kinh doanh.
>   - **Admin Portal (`/admin/*`)**: Giám sát an ninh tài khoản, phân quyền bổ nhiệm Manager, khóa/mở tài khoản, cấu hình Secrets hệ thống.

---

## 🛠️ Giai Đoạn 0: Core Infrastructure & State Architecture
- [ ] **0.1. Axios Client & Interceptor (`src/lib/axiosClient.ts`)**:
  - [ ] Base URL cấu hình linh hoạt từ `VITE_API_BASE_URL` (mặc định `http://localhost:8081/api/v1`).
  - [ ] Request Interceptor: Tự động đính kèm header `Authorization: Bearer <accessToken>`.
  - [ ] Response Interceptor: Bắt lỗi 401 tự động gọi `POST /api/v1/auth/refresh-token` với `refreshToken` để cấp lại `accessToken` mới mà không ngắt quãng phiên người dùng.
  - [ ] Bắt lỗi 429: Hiển thị Toast cảnh báo Cooldown / Rate Limit kèm đếm ngược.
  - [ ] Xử lý định dạng lỗi chuẩn (`{ success: false, message: "..." }`).
- [ ] **0.2. Toast Notification Context (`src/context/ToastContext.tsx`)**:
  - [ ] Hệ thống Toast góc trên màn hình (Success, Error, Warning, Info) có animation và tự đóng sau 3.5s.
- [ ] **0.3. Master Layouts & Routing (`src/routes/AppRoutes.tsx`)**:
  - [ ] `MainLayout.tsx`: Header, Navigation Bar, Breadcrumb, Footer sinh thái.
  - [ ] `AdminLayout.tsx`:
    - Topbar hiển thị tiêu đề trang, Badge vai trò (`Admin Portal` hoặc `Manager Portal`), Avatar và nút Đăng xuất.
    - Sidebar tự động chuyển đổi theo vai trò: Admin chỉ hiển thị Quản trị người dùng & Cài đặt; Manager hiển thị 10 menu nghiệp vụ vận hành.
  - [ ] `AdminProfileLayout.tsx`: Bố cục riêng cho trang Profile của Admin (`/admin/profile`) và Manager (`/manager/profile`).
  - [ ] Route Guards: `ProtectedRoute` bảo vệ nghiêm ngặt các route `/admin/*` (chỉ `ADMIN`) và `/manager/*` (chỉ `MANAGER`).

---

## 🔐 Module 1: Auth & Security Core + Email OTP & Anti-Spam
- [ ] **1.1. API Service & State**:
  - [ ] `src/services/authApi.ts`: `register`, `verifyEmail`, `resendOtp`, `login`, `refreshToken`, `forgotPassword`, `resetPasswordOtp`, `getMe`.
  - [ ] `src/context/AuthContext.tsx`: Quản lý `currentUser`, `token`, `role`, `login()`, `logout()`, `verifyEmail()`.
- [ ] **1.2. Màn hình & Components**:
  - [ ] `src/pages/LoginPage.tsx`: Đăng nhập bằng Email/Password hoặc Google & Facebook OAuth2; phân luồng điều hướng chuẩn theo Role:
    - `ADMIN` $\to$ `/admin/dashboard`
    - `MANAGER` $\to$ `/manager/dashboard`
    - `CUSTOMER` $\to$ `/`
  - [ ] `src/pages/RegisterPage.tsx`: Form đăng ký Customer $\to$ Mở Modal Nhập Mã OTP 6 Số (Resend API) với đếm ngược 60 giây và cảnh báo tối đa 5 lần thử.
  - [ ] `src/pages/ForgotPasswordPage.tsx`: Luồng 2 bước: Nhập email nhận OTP $\to$ Nhập OTP và mật khẩu mới.
- [ ] **Git Commit**: `feat(fe-auth): Implement Module 1 Auth, Resend Email OTP verification, anti-spam and refresh token`

---

## 👤 Module 2: User Profile & Admin Account Management
- [ ] **2.1. API Service**:
  - [ ] `src/services/userApi.ts`: `getProfile`, `updateProfile`, `changePassword`, `adminGetUsers`, `adminToggleUserStatus`.
- [ ] **2.2. Màn hình Khách Hàng (Customer Portal)**:
  - [ ] `src/pages/customer/ProfilePage.tsx` (`/profile`): Xem & cập nhật thông tin cá nhân (Họ tên, SĐT, Email readonly kèm badge "Đã xác thực"), Form đổi mật khẩu bảo mật.
- [ ] **2.3. Màn hình Quản Trị Hệ Thống (Admin Portal - Dành riêng cho Admin)**:
  - [ ] `src/pages/admin/AdminUserPage.tsx` (`/admin/users`):
    - Bảng danh sách người dùng toàn sàn, tìm kiếm theo tên/email/SĐT, phân trang.
    - Phân loại tài khoản theo vai trò (`CUSTOMER`, `MANAGER`, `ADMIN`).
    - Thao tác phân quyền: Bổ nhiệm hoặc thu hồi quyền `MANAGER` cho nhân sự.
    - Khóa tài khoản (`Lock`) hoặc Kích hoạt mở khóa (`Unlock`) tài khoản khi phát hiện gian lận.
  - [ ] `src/pages/customer/ProfilePage.tsx` (`/admin/profile` & `/manager/profile` bọc trong `AdminProfileLayout`): Quản lý hồ sơ cá nhân của quản trị viên và người quản lý.
- [ ] **Git Commit**: `feat(fe-user): Implement Module 2 User profile, change password and admin user management`

---

## 📍 Module 3: Address Book Management
- [ ] **3.1. API Service**:
  - [ ] `src/services/addressApi.ts`: `getAddresses`, `createAddress`, `updateAddress`, `deleteAddress`, `setDefaultAddress`.
- [ ] **3.2. Màn hình & Components**:
  - [ ] Modal/Form thêm/sửa địa chỉ trong `ProfilePage.tsx`.
  - [ ] Tích hợp Address Selector và **Modal thêm địa chỉ giao hàng trực tiếp ngay tại trang Checkout** mà không bị chuyển hướng sang profile.
- [ ] **Git Commit**: `feat(fe-address): Implement Module 3 Address book management and checkout address selector`

---

## 📂 Module 4 & 5: Category & Brand Management
- [ ] **4.1. API Services**:
  - [ ] `src/services/categoryApi.ts`: `getCategories`, `getActiveCategories`, `adminCreateCategory`, `adminUpdateCategory`, `adminToggleCategory`.
  - [ ] `src/services/brandApi.ts`: `getBrands`, `getActiveBrands`, `adminCreateBrand`, `adminUpdateBrand`, `adminToggleBrand`.
- [ ] **4.2. Giao diện Người Dùng (Customer Portal)**:
  - [ ] `src/components/layout/Header.tsx`: Menu điều hướng danh mục sản phẩm xanh.
- [ ] **4.3. Màn hình Quản Lý Vận Hành (Manager Portal - Dành riêng cho Manager)**:
  - [ ] `src/pages/manager/ManagerCategoryPage.tsx` (`/manager/categories`): CRUD danh mục sản phẩm sinh thái, toggle ẩn/hiện (`isActive`).
  - [ ] `src/pages/manager/ManagerBrandPage.tsx` (`/manager/brands`): CRUD thương hiệu đối tác xanh, logo, xuất xứ, toggle hoạt động.
- [ ] **Git Commit**: `feat(fe-category-brand): Implement Module 4 & 5 Category and Brand management for User & Manager`

---

## 🌿 Module 6: Product Catalog, Images, Inventory & Green Certifications
- [ ] **6.1. API Services**:
  - [ ] `src/services/productApi.ts`: `getProducts` (Filter, Search, Sort, Pagination), `getProductById`, `adminCreateProduct`, `adminUpdateProduct`, `adminToggleProduct`.
  - [ ] `src/services/certificationApi.ts`: `getCertifications`, `adminCreateCert`, `adminUpdateCert`.
- [ ] **6.2. Màn hình Khách Hàng (Customer Portal)**:
  - [ ] `src/components/product/ProductCard.tsx`: Card sản phẩm hiện đại, thumbnail, giá bán, giá cũ gạch ngang (% giảm), **Badge Eco-Score (1-5 lá xanh)**, tag chứng nhận.
  - [ ] `src/pages/customer/ProductListPage.tsx` (`/products`): Bộ lọc Sidebar đa tiêu chí (Danh mục, Hãng, Khoảng giá, **Chứng nhận Nhãn Xanh**, **Điểm Eco-Score tối thiểu**), Thanh sắp xếp, Phân trang Pagination, Search keyword.
  - [ ] `src/pages/ProductDetailPage.tsx` (`/products/:id`): Gallery ảnh lớn/thumbnail, thông số vật liệu xanh, danh sách chứng nhận sinh thái, bộ chọn số lượng có kiểm tra tồn kho, tabs mô tả và đánh giá.
- [ ] **6.3. Màn hình Quản Lý Vận Hành (Manager Portal - Dành riêng cho Manager)**:
  - [ ] `src/pages/manager/ManagerProductPage.tsx` (`/manager/products`): Form thêm/sửa sản phẩm đầy đủ (Tên, Giá, Giá cũ, Điểm Eco-Score 1-5, Vật liệu, Multi-select chứng nhận xanh, Gallery ảnh, Toggle ẩn/hiện).
  - [ ] `src/pages/manager/ManagerCertificationPage.tsx` (`/manager/certifications`): Quản lý chứng nhận sinh thái tiêu chuẩn (Tên, Mô tả, Icon).
  - [ ] `src/pages/manager/ManagerInventoryPage.tsx` (`/manager/inventory`): Bảng kiểm soát tồn kho thời gian thực, form nhập kho bổ sung hàng loạt (`Stock In`), bộ lọc cảnh báo sắp hết hàng và hết hàng.
- [ ] **Git Commit**: `feat(fe-catalog): Implement Module 6 Product catalog, eco-score filters, details, inventory and certification manager`

---

## 🛒 Module 7: Shopping Cart Management
- [ ] **7.1. API Service & State**:
  - [ ] `src/services/cartApi.ts`: `getCart`, `addToCart`, `updateCartItem`, `removeCartItem`, `clearCart`.
  - [ ] `src/context/CartContext.tsx`: Lưu trữ giỏ hàng, đồng bộ realtime khi thêm/sửa/xóa, tính tổng tiền, kiểm tra tồn kho.
- [ ] **7.2. Giao diện Người Dùng (Customer Portal)**:
  - [ ] Header: Icon giỏ hàng với badge số lượng cập nhật tức thì.
  - [ ] `src/pages/CartPage.tsx` (`/cart`): Bảng sản phẩm trong giỏ, bộ tăng/giảm số lượng (Stepper) giới hạn theo tồn kho, xóa từng món hoặc xóa tất cả, bảng tóm tắt đơn hàng.
- [ ] **Git Commit**: `feat(fe-cart): Implement Module 7 Shopping cart management with realtime stock sync`

---

## 📦 Module 8: Order Management, Logistics, Shipping & Returns
- [ ] **8.1. API Service**:
  - [ ] `src/services/orderApi.ts`: `checkout`, `getMyOrders`, `getOrderByCode`, `cancelOrder`, `retryPayment`, `adminGetOrders`, `adminUpdateOrderStatus`, `adminCancelOrder`.
  - [ ] `src/services/shippingApi.ts`: `adminGetShippingOrders`, `updateShippingStatus`, `trackShippingByOrderCode`.
  - [ ] `src/services/returnApi.ts`: `createReturnRequest`, `getMyReturns`, `adminGetReturns`, `adminApproveReturn`, `adminRejectReturn`, `adminQCInspect`.
- [ ] **8.2. Màn hình Khách Hàng (Customer Portal)**:
  - [ ] `src/pages/CheckoutPage.tsx` (`/checkout`): Chọn địa chỉ nhận hàng, tích hợp modal thêm địa chỉ mới tại chỗ, xem lại danh sách mua & giá snapshot, chọn phương thức thanh toán (`COD`, `SEPAY`, `VNPAY`), nút "Xác nhận đặt hàng".
  - [ ] `src/pages/customer/OrderHistoryPage.tsx` (`/orders`): Danh sách đơn hàng phân theo Tab trạng thái (`Tất cả`, `Chờ xác nhận`, `Đang giao`, `Hoàn thành`, `Đã hủy`).
  - [ ] `src/pages/OrderDetailPage.tsx` (`/orders/:id`):
    - **Nâng cấp timeline chi tiết đơn hàng lên 5 bước** đồng bộ với tiến trình vận chuyển của Manager.
    - Thẻ thông tin vận chuyển, mã vận đơn và **Modal tra cứu lịch sử hành trình chi tiết (Shipping Tracking Modal)**.
    - Nút **"Hủy đơn hàng"** khi đơn còn `PENDING`, nút **"Thanh toán lại"** khi đơn online chưa thanh toán.
    - Nút mở Modal yêu cầu đổi trả đối với đơn hàng đủ điều kiện.
  - [ ] `src/pages/CustomerReturnsPage.tsx` (`/returns`, `/profile/returns`): Danh sách yêu cầu đổi trả, form nộp yêu cầu hoàn tiền/đổi hàng kèm hình ảnh/video bằng chứng.
- [ ] **8.3. Màn hình Quản Lý Vận Hành (Manager Portal - Dành riêng cho Manager)**:
  - [ ] `src/pages/manager/ManagerOrderPage.tsx` (`/manager/orders`): Danh sách đơn hàng toàn sàn, lọc theo trạng thái xử lý & thanh toán.
  - [ ] `src/pages/manager/ManagerOrderDetailPage.tsx` (`/manager/orders/:id`): Chi tiết đơn hàng, duyệt đơn (`CONFIRMED`), chuyển giao giao vận, hoàn thành, hủy đơn kèm lý do.
  - [ ] `src/pages/manager/ManagerShippingPage.tsx` (`/manager/shipping`): Quản lý danh sách vận đơn, cập nhật tiến trình vận chuyển 5 bước, ghi nhật ký hành trình.
  - [ ] `src/pages/manager/ManagerReturnPage.tsx` (`/manager/returns`): Danh sách yêu cầu đổi trả của khách, lọc theo trạng thái thẩm định.
  - [ ] `src/pages/manager/ManagerReturnDetailPage.tsx` (`/manager/returns/:id`): Xem bằng chứng ảnh/video, thực hiện biên bản thẩm định chất lượng QC, duyệt hoặc từ chối hoàn tiền/đổi hàng.
- [ ] **Git Commit**: `feat(fe-order): Implement Module 8 Order management, shipping tracking timeline, returns and manager fulfillment`

---

## 💳 Module 9: Payment Gateways (VNPay & SePay VietQR)
- [ ] **9.1. API Service & VietQR Modal**:
  - [ ] `src/services/paymentApi.ts`: `getVNPayUrl`, `verifyVNPayReturn`, `getTransactionStatus`.
  - [ ] `src/components/payment/SePayQRModal.tsx`: Modal VietQR SePay Napas 247 động, số tiền, nội dung chuyển khoản `EM-XXXXXXXX`, tự động Polling kiểm tra trạng thái thanh toán.
- [ ] **9.2. Màn hình Kết Quả**:
  - [ ] `src/pages/VNPayReturnPage.tsx` (`/payment/vnpay/return`): Xử lý khi khách quay lại từ Cổng VNPay, xác nhận thông báo kết quả và điều hướng về đơn hàng.
  - [ ] `src/pages/VNPayMockPage.tsx` (`/payment/vnpay/mock`): Trang giả lập sandbox VNPay hỗ trợ kiểm thử nội bộ.
- [ ] **Git Commit**: `feat(fe-payment): Implement Module 9 Payment gateway integration with dynamic VietQR modal and VNPay return`

---

## ⭐ Module 10: Product Review Management
- [ ] **10.1. API Service**:
  - [ ] `src/services/reviewApi.ts`: `createReview`, `getProductReviews`, `getMyReviews`, `adminGetReviews`, `adminToggleReview`.
- [ ] **10.2. Giao diện Người Dùng (Customer Portal)**:
  - [ ] Modal/Form đánh giá: Cho phép khách đánh giá 1-5 sao và viết nhận xét cho sản phẩm trong đơn đã `COMPLETED`.
  - [ ] Product Reviews section trong `ProductDetailPage.tsx`: Khối đánh giá trong trang chi tiết sản phẩm.
- [ ] **10.3. Giao diện Quản Lý Vận Hành (Manager Portal - Dành riêng cho Manager)**:
  - [ ] `src/pages/manager/ManagerReviewPage.tsx` (`/manager/reviews`): Bảng quản trị đánh giá toàn sàn, kiểm duyệt và ẩn/hiện đánh giá vi phạm.
- [ ] **Git Commit**: `feat(fe-review): Implement Module 10 Product review submission, display and manager moderation`

---

## 📝 Module 11: Content Pages, Policies, Contact & Store Settings
- [ ] **11.1. API Services**:
  - [ ] `src/services/contactApi.ts`, `src/services/contentApi.ts`, `src/services/policyApi.ts`, `src/services/storeSettingApi.ts`.
- [ ] **11.2. Màn hình Khách Hàng (Customer Portal)**:
  - [ ] `src/pages/customer/ContactPage.tsx` (`/contact`): Form gửi liên hệ/feedback + Thông tin cửa hàng (Hotline, Email, Địa chỉ) + Bản đồ Google Maps nhúng.
  - [ ] `src/pages/customer/PolicyPage.tsx` (`/policy`) & `src/pages/ContentPage.tsx` (`/pages/:slug`): Đọc nội dung động các bài viết chính sách sàn (đổi trả, bảo hành, vận chuyển xanh).
  - [ ] `src/components/layout/Footer.tsx`: Liên kết các trang chính sách, thông tin sinh thái EcoMart.
- [ ] **11.3. Màn hình Quản Lý Vận Hành (Manager Portal - Dành riêng cho Manager)**:
  - [ ] `src/pages/manager/ManagerContentPage.tsx` (`/manager/content`): Soạn thảo nội dung các bài viết chính sách.
  - [ ] `src/pages/manager/ManagerContactPage.tsx` (`/manager/contact`): Hộp thư tiếp nhận góp ý, liên hệ của khách hàng, xem chi tiết và đánh dấu xử lý.
  - [ ] `src/pages/manager/ManagerPolicyPage.tsx` (`/manager/policies`): Cấu hình điều khoản các quy định đổi trả, bảo hành, vận chuyển.
- [ ] **11.4. Màn hình Quản Trị Hệ Thống (Admin Portal - Dành riêng cho Admin)**:
  - [ ] `src/pages/admin/AdminSettingsPage.tsx` (`/admin/settings`): Quản lý cấu hình nhạy cảm và Secrets bảo mật (VNPay TmnCode/HashSecret, SePay API Token/Webhook Secret, Resend Email API Key, Google/Facebook OAuth2 App Secrets).
- [ ] **Git Commit**: `feat(fe-content): Implement Module 11 Contact form, dynamic policy pages, manager content and admin settings`

---

## 📊 Module 12: Dashboards & Business Intelligence Center
- [ ] **12.1. API Service**:
  - [ ] `src/services/reportApi.ts`: Kết nối toàn bộ 12 APIs phân tích JPQL của Backend (`dashboard-summary`, `revenue`, `top-selling-products`, `sales-by-category`, `sales-by-brand`, `payment-methods`, `customer-growth`, `top-customers`, `customer-insights`, `inventory-alerts`, `review-insights`, `eco-impact`).
- [ ] **12.2. Màn hình Quản Lý Vận Hành (Manager Intelligence Center - Dành riêng cho Manager)**:
  - [ ] `src/pages/manager/ManagerDashboardPage.tsx` (`/manager/dashboard`, `/manager`):
    - 4 Thẻ KPI: Doanh thu thực tế, Tổng đơn hàng hoàn thành, Khách hàng mới, Sản phẩm trong kho.
    - Biểu đồ Doanh thu chu kỳ (Bộ chuyển đổi `DAY`, `MONTH`, `YEAR`).
    - Bảng Top sản phẩm bán chạy nhất.
    - Biểu đồ tỷ trọng doanh thu theo Danh mục & Thương hiệu.
    - Biểu đồ phân tích Phương thức thanh toán (COD vs VNPay vs SePay).
    - Tăng trưởng khách hàng mới & Bảng Khách hàng VIP.
    - Bảng cảnh báo sản phẩm sắp hết hàng.
    - Báo cáo CSAT & Cảnh báo review xấu.
    - Bộ đếm Tác động Sinh thái Eco-Impact.
- [ ] **12.3. Màn hình Quản Trị An Ninh (Admin Security Dashboard - Dành riêng cho Admin)**:
  - [ ] `src/pages/admin/AdminDashboardPage.tsx` (`/admin/dashboard`, `/admin`):
    - 4 Thẻ KPI Quản trị An ninh: Tổng khách hàng, Tài khoản đang hoạt động, Tài khoản bị khóa, Tỷ lệ khách hàng đã từng mua hàng.
    - Danh sách tài khoản khách hàng mới đăng ký gần đây.
    - Phím tắt điều hướng nhanh đến Quản lý Người dùng & Cài đặt hệ thống.
- [ ] **Git Commit**: `feat(fe-report): Implement Module 12 Manager Business Dashboard and Admin Security Dashboard`

---

## 🏁 Giai Đoạn Cuối: Hoàn Thiện, Responsive & Build Verification
- [ ] Kiểm tra responsive toàn bộ ứng dụng trên Desktop, Tablet và Mobile.
- [ ] Kiểm tra toàn bộ luồng người dùng (E2E flows): Đăng ký OTP $\to$ Mua hàng $\to$ Quét VietQR $\to$ Vận chuyển 5 bước $\to$ Đổi trả & Thẩm định QC $\to$ Đánh giá.
- [ ] Chạy `npm run build` để xác nhận 0 lỗi cú pháp / type error.
- [ ] **Git Commit**: `chore: Complete frontend verification and production build`
