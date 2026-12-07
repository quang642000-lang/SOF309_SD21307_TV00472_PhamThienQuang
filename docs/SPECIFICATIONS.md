# ĐẶC TẢ NGHIỆP VỤ HỆ THỐNG TEA POS (SPECIFICATIONS)
> **Dự án:** Hệ thống bán hàng TEA POS & Đặt nước Online Click & Collect  
> **Môn học:** SOF309 - Kiểm thử nâng cao cùng AI (FPT Polytechnic)  
> **Sinh viên thực hiện:** Phạm Thiện Quang | **MSSV:** TV00472 | **Lớp:** SD21307  
> **Giảng viên hướng dẫn:** ThS. Trần Quang Bình

---

## 1. THÔNG TIN CHUNG DỰ ÁN
* **Tên ứng dụng:** Hệ thống bán hàng TEA POS & Cổng đặt nước trực tuyến Click & Collect
* **Kiến trúc:** MVC 3 tầng (Controller / Service / Repository)
* **Công nghệ nền tảng:** Java 17 (tương thích JDK 21), Jakarta EE 10 (Servlet 6.0, JSP 3.1, JSTL), SQL Server (19 bảng, 7 Sequences `NO CACHE`), HikariCP 5.1.0, Apache Tomcat 10/11.
* **Công nghệ kiểm thử:** JUnit 5 (5.10.2), TestNG (7.10.2), Selenium WebDriver 4 (4.20.0), Maven Surefire Plugin, GitHub Actions.
* **Đường dẫn chạy local:** `http://localhost:8080/SOF309_SD21307_TV00472_PhamThienQuang` (hoặc `http://localhost:8080`)

---

## 2. QUY TẮC NGHIỆP VỤ THEO MÃ NGUỒN THỰC TẾ

### A. Phân hệ Xác thực, Phân quyền & Bảo mật
1. **Đăng nhập Nhân viên (`/login` -> `LoginController`):**
   * Tham số đầu vào: `username`, `password` (bắt buộc nhập).
   * Mã hóa mật khẩu: Salted SHA-256 kết hợp salt cố định trong `SecurityUtil`.
   * Chống Brute-Force (`NhanVienServiceImpl`): nhập sai 5 lần liên tiếp sẽ tạm khóa tài khoản 5 phút (300 giây) kèm đếm ngược.
   * Phân quyền điều hướng:
     * `ma_vt = 1` (Admin): chuyển sang `/admin/dashboard`.
     * `ma_vt = 2` (Thu ngân): chuyển sang `/pos`.
   * Nhật ký hoạt động: lưu địa chỉ IP, thời gian và mã nhân viên vào bảng `NHAT_KY_HOAT_DONG`.

2. **Đăng nhập & Đăng ký Khách hàng (`/customer/login`, `/register`):**
   * Đăng nhập khách hàng dùng Email hoặc Số điện thoại (`username`) và `password`; tài khoản phải ở trạng thái đã kích hoạt (`trang_thai = 1`).
   * Đăng ký khách hàng (`/register` -> `RegisterController`):
     * Tham số: `tenKh`, `soDienThoai` (10 đến 11 chữ số, bắt đầu bằng `0`), `email` (đúng định dạng email), `password` (tối thiểu 8 ký tự), `confirmPassword`, `dongYDieuKhoan` (bắt buộc tick chọn).
     * Ràng buộc: `password` phải khớp `confirmPassword`; `soDienThoai` và `email` là `UNIQUE` trong bảng `KHACH_HANG`.
     * Tài khoản mới khởi tạo với `trang_thai = 0` (chờ kích hoạt OTP), tự động tạo giỏ hàng trống và gán hạng Đồng (`ma_hang = 1`).
   * Xác thực OTP kích hoạt tài khoản: mã OTP 6 chữ số gửi qua Jakarta Mail, hiệu lực 5 phút (300 giây), xác thực đúng mới chuyển `trang_thai = 1`.

---

### B. Phân hệ Quầy Thu Ngân POS (`/pos`)
1. **Tra cứu Menu & Tùy biến đồ uống:**
   * Lọc sản phẩm theo danh mục (`ma_dm`), chỉ hiển thị danh mục và món có `trang_thai = 1`.
   * Tìm kiếm nhanh theo tên món (hỗ trợ có dấu và không dấu).
   * Tùy biến ly nước:
     * Kích cỡ (Size): lấy giá theo bảng `SAN_PHAM_KICH_CO`.
     * Mức Đường / Mức Đá: `0%`, `30%`, `50%`, `70%`, `100%`.
     * Topping: chọn từ bảng `TOPPING` (`trang_thai = 1`).
     * Ghi chú riêng cho từng ly (`ghi_chu_mon`).

2. **Hội viên CRM & Đổi điểm tại quầy:**
   * Tìm khách hàng qua `/pos/search-customer?sdt=...`: trả về họ tên, hạng thẻ, điểm tích lũy và danh sách voucher khả dụng.
   * Tạo nhanh khách hàng qua `/pos/create-customer`: lưu khách mới mà không làm mất giỏ hàng hiện tại.
   * Quy đổi điểm CRM: **1 điểm = 1.000 VNĐ**. Số điểm dùng không vượt quá số dư điểm hiện có và tiền trừ điểm không vượt quá phần tiền hàng còn lại sau voucher.

3. **Áp dụng Mã giảm giá (`/pos/apply-voucher`):**
   * Điều kiện hợp lệ (`KhuyenMaiServiceImpl.validateVoucher`): trạng thái bật, trong khoảng `ngay_bat_dau` – `ngay_ket_thuc`, còn số lượng phát hành (`so_luong_da_dung < so_luong` với đơn `trang_thai_don != 5`), đạt `don_toi_thieu`, đúng `hang_ap_dung`, không vượt `so_luot_dung_ca_nhan`, và khách vãng lai chỉ dùng được voucher `is_public = 1`.
   * Cơ chế tính giảm:
     * `loai_giam = 1`: giảm tiền mặt cố định (`gia_tri_giam`).
     * `loai_giam = 2`: giảm theo phần trăm (`tongTienHang * gia_tri_giam / 100.0`), nếu `giam_toi_da > 0` thì chặn theo `giam_toi_da`.
     * Số tiền giảm không vượt quá `tongTienHang`.

4. **Thanh toán Hóa đơn (`/pos/checkout`):**
   * Công thức tính tiền:
     * `billBeforeTax = Math.max(0, tongTienHang - tienGiamGia - tienTruDiem)`
     * `vatPrice = (int) Math.round(billBeforeTax * 0.08)` (VAT 8%)
     * `tongPhaiTra = billBeforeTax + vatPrice`
   * **Đơn hàng 0 VNĐ:** Khi `tongPhaiTra <= 0`, hệ thống tự chuyển về `maPt = 1` (Tiền mặt/Miễn phí), `trangThaiThanhToan = 1`, `trangThaiDon = 4` (Hoàn thành tại quầy), không sinh mã VietQR 0đ.
   * **Thanh toán tiền mặt (`maPt = 1`):** tính `tienThua = tienKhachDua - tongPhaiTra`, lưu đơn hoàn thành (`trangThaiDon = 4`).
   * **Thanh toán VietQR (`maPt = 2`, đơn > 0đ):** lưu tạm vào cache `PaymentStore.pendingOrders` ở trạng thái chờ (`trangThaiThanhToan = 0`, `trangThaiDon = 0`) và tạo mã QR chuyển khoản.
   * **Tích điểm CRM (`DonHangServiceImpl`):** khi đơn hoàn thành, khách hàng được cộng `diemCong = tongPhaiTra / 10000` (1 điểm cho mỗi 10.000 VNĐ trên tổng phải trả sau VAT) và tự động xét thăng hạng theo tổng chi tiêu (`>= 500.000đ` Bạc, `>= 2.000.000đ` Vàng, `>= 5.000.000đ` Kim Cương).

---

### C. Phân hệ Đặt Nước Trực Tuyến Click & Collect (Portal)
1. **Menu, Giỏ hàng & Mua ngay (`/products`, `/cart`):**
   * Thực đơn hỗ trợ tìm kiếm và lọc sản phẩm mở bán; trang chi tiết cho phép chọn size, đường, đá, topping.
   * Giỏ hàng lưu trong DB (`GIO_HANG`, `CHI_TIET_GIO_HANG`, `CHI_TIET_TOPPING_GIO_HANG`).
   * Luồng Mua ngay (Buy Now) lưu tạm trong session (`buyNowItem`), sau khi đặt đơn xong chỉ xóa `buyNowItem` và giữ nguyên giỏ hàng DB.

2. **Đặt hàng & Hẹn giờ nhận nước (`/checkout`):**
   * Khách bắt buộc chọn thời gian hẹn lấy (`thoiGianHenLay`). Giao diện thông báo tối thiểu 15 phút; hàm kiểm tra `DonHangServiceImpl.validateThoiGianHenLay` đặt dung sai 2 phút (`diffMinutes >= 13`) để tránh lệch thời gian khi khách điền form.
   * Chống đặt trùng đơn (Double Checkout): kiểm tra và hủy `checkoutToken` (UUID) trong session ngay lần submit đầu tiên; submit lại sẽ redirect `/cart?msg=double_checkout_detected`.
   * Đơn Online 0đ đánh dấu `trangThaiThanhToan = 1`, `maPt = 1` và giữ `trangThaiDon = 0` (chờ cửa hàng duyệt & pha chế), khác với đơn POS tại quầy (`trangThaiDon = 4`).

3. **Thanh toán VietQR & SePay Webhook:**
   * Webhook SePay tách mã đơn qua regex `TEA(\d{8})(\d{5,6})` thành dạng `TEA-<yyyyMMdd>-<serial>`, chấp nhận sai lệch số tiền `< 100` VNĐ và chuyển đơn từ cache xuống DB ở trạng thái `trangThaiThanhToan = 1`, `trangThaiDon = 0`.

4. **Điều phối đơn Online (`/pos/nhandon`):**
   * Luồng trạng thái đơn hàng (`loai_don_hang = 3`): `0` (Chờ xác nhận) -> `1` (Đã xác nhận) -> `2` (Đang làm) -> `3` (Chờ lấy) -> `4` (Hoàn thành) -> `5` (Đã hủy, bắt buộc nhập `ly_do_huy`, hoàn điểm đã tiêu và chỉ thu hồi điểm thưởng nếu trước đó `oldStatus == 4`).

---

### D. Phân hệ Quản trị Admin (`/admin/*`)
1. **Quản lý Sản phẩm (`/admin/sanpham`):**
   * Hỗ trợ `list`, `create`, `edit`, `toggle`, `delete`.
   * Bảng `SAN_PHAM` có ràng buộc `UNIQUE` trên `ten_sp`; giá bán theo kích cỡ lưu trong `SAN_PHAM_KICH_CO` (`CHECK gia_ban >= 0`).
   * Tạo món mới bắt buộc nhập tên món, danh mục và cấu hình ít nhất 1 kích cỡ; cập nhật món phải bật "Mở bán" ít nhất 1 kích cỡ.
   * Xóa sản phẩm (`performDelete`): đã có trong `CHI_TIET_DON_HANG` -> **Soft Delete** (`trang_thai = 0`); chưa có hóa đơn -> **Hard Delete**. Riêng khi bỏ chọn kích cỡ lúc sửa (`SanPhamServiceImpl.updateSanPham`), hệ thống kiểm tra cả `CHI_TIET_DON_HANG` và `CHI_TIET_GIO_HANG` trước khi xóa cứng.

2. **Quản lý Danh mục, Topping, Voucher & Nhật ký:**
   * Danh mục (`/admin/danhmuc`), Topping (`/admin/topping`): CRUD và bật/tắt trạng thái hiển thị.
   * Voucher (`/admin/voucher`): kiểm tra ngày kết thúc không trước ngày bắt đầu, tổng quỹ phát hành không nhỏ hơn số lượt đã dùng (`trang_thai_don != 5`), giới hạn cá nhân không nhỏ hơn mức khách đã dùng nhiều nhất; xóa voucher rẽ nhánh Soft/Hard Delete theo lịch sử `DON_HANG`.
   * Nhật ký kiểm toán (`/admin/auditlog`): ghi lại các thao tác CRUD và đăng nhập kèm IP vào `NHAT_KY_HOAT_DONG`.
