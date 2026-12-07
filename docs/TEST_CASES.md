# BỘ KỊCH BẢN KIỂM THỬ CHI TIẾT (TEST CASES)
### Dự án: Hệ thống bán hàng TEA POS & Click & Collect
> **Môn học:** SOF309 - Kiểm thử nâng cao cùng AI (FPT Polytechnic)  
> **Sinh viên:** Phạm Thiện Quang | **MSSV:** TV00472 | **Lớp:** SD21307  
> **Giảng viên hướng dẫn:** ThS. Trần Quang Bình

---

## 1. PHÂN HỆ XÁC THỰC, BẢO MẬT & PHÂN QUYỀN (AUTHENTICATION & SECURITY)

| Test Case ID | Tên ca kiểm thử | Loại test | Tiền điều kiện | Các bước thực hiện | Dữ liệu đầu vào (Test Data) | Kết quả mong đợi | Trạng thái |
| :---: | :--- | :---: | :--- | :--- | :--- | :--- | :---: |
| **TC_AUTH_01** | Đăng nhập Quản trị viên (Admin) thành công | Positive | Tài khoản Admin tồn tại trong `NHAN_VIEN`, `trang_thai = 1`, `ma_vt = 1` | 1. Mở `/login`<br>2. Nhập username Admin và mật khẩu<br>3. Bấm Đăng nhập | `username = "admin"`<br>`password = "12345678"` | Đăng nhập thành công, lưu session `user`, ghi nhật ký IP, chuyển hướng về `/admin/dashboard` | **PASS** |
| **TC_AUTH_02** | Đăng nhập Thu ngân (Staff POS) thành công | Positive | Tài khoản Thu ngân tồn tại (`trang_thai = 1`, `ma_vt = 2`) | 1. Mở `/login`<br>2. Nhập username Thu ngân và mật khẩu<br>3. Bấm Đăng nhập | `username = "staff"`<br>`password = "12345678"` | Đăng nhập thành công, chuyển hướng về màn hình `/pos` | **PASS** |
| **TC_AUTH_03** | Báo lỗi khi bỏ trống Tên đăng nhập hoặc Mật khẩu | Negative | Đang ở trang `/login` | 1. Để trống username hoặc password<br>2. Bấm Đăng nhập | `username = ""` hoặc `password = ""` | **Client UI:** HTML5 `required` chặn submit tại `/login` (`validationMessage` khác rỗng).<br>**Server:** Trả về `"Tên đăng nhập và mật khẩu không được trống."` | **PASS** |
| **TC_AUTH_04** | Đăng nhập thất bại khi nhập sai thông tin | Negative | Đang ở trang `/login` | 1. Nhập username/password không khớp<br>2. Bấm Đăng nhập | **Unit:** `admin` / `SaiMatKhau999`<br>**UI:** `invalid_qa_user` / `SaiMatKhau999` *(tránh khóa `admin`)* | Đăng nhập thất bại, hiển thị SweetAlert2: `"Tên đăng nhập hoặc mật khẩu không chính xác."`, giữ nguyên tại `/login` | **PASS** |
| **TC_AUTH_05** | Khóa tài khoản 5 phút khi nhập sai mật khẩu 5 lần liên tiếp (Brute-Force) | Negative / Security | Tài khoản `staff` đang hoạt động | 1. Nhập sai mật khẩu 5 lần liên tiếp<br>2. Thử đăng nhập lần thứ 6 | `username = "staff"`<br>`password = "Sai123"` x 5 lần | Hệ thống khóa tài khoản 300 giây, báo lỗi: `"Tài khoản đã bị khóa tạm thời 5 phút do nhập sai mật khẩu liên tiếp 5 lần."` | **PASS** |
| **TC_AUTH_06** | Đăng ký tài khoản Khách hàng Portal hợp lệ | Positive | SĐT và Email chưa có trong `KHACH_HANG` | 1. Mở `/register`<br>2. Điền đủ form (mật khẩu >= 8 ký tự)<br>3. Tick đồng ý điều khoản và bấm Đăng ký | `tenKh = "Phạm Thiện Quang"`<br>`soDienThoai = "0987654321"`<br>`email = "quang@gmail.com"`<br>`password = "Quang@1234"`<br>`confirmPassword = "Quang@1234"`<br>`dongYDieuKhoan = "1"` | Tạo tài khoản với `trang_thai = 0` (chờ kích hoạt), gửi OTP qua email, chuyển sang `/verify-otp?type=activation` | **PASS** |
| **TC_AUTH_07** | Báo lỗi đăng ký khi mật khẩu nhập lại không khớp | Negative | Đang ở trang `/register` | 1. Điền form đăng ký<br>2. Nhập `confirmPassword` khác `password`<br>3. Bấm Đăng ký | `password = "Quang@1234"`<br>`confirmPassword = "Quang@Khac"` | **Client UI (SweetAlert2):** `"Mật khẩu nhập lại không khớp với mật khẩu đã đặt!"`<br>**Server:** `"Mật khẩu nhập lại không trùng khớp với mật khẩu ban đầu."` | **PASS** |
| **TC_AUTH_08** | Báo lỗi đăng ký khi chưa tick đồng ý điều khoản | Negative | Đang ở trang `/register` | 1. Điền thông tin hợp lệ<br>2. Bỏ tick ô "Đồng ý điều khoản"<br>3. Bấm Đăng ký | `dongYDieuKhoan = null` | **Client UI:** HTML5 `required` chặn submit tại `/register`.<br>**Server:** `"Bạn bắt buộc phải tick chọn đồng ý với điều khoản sử dụng hệ thống."` | **PASS** |
| **TC_AUTH_09** | Báo lỗi đăng ký khi trùng SĐT hoặc Email đã tồn tại | Negative | Bản ghi seed `0909999999` / `khach_vip@gmail.com` có sẵn trong `KHACH_HANG` | 1. Nhập SĐT/Email đã có trong DB<br>2. Bấm Đăng ký | `soDienThoai = "0909999999"`<br>`email = "khach_vip@gmail.com"` | Hiển thị SweetAlert2 từ server: `"Đăng ký không thành công. Số điện thoại hoặc Email này đã tồn tại trong hệ thống."` | **PASS** |
| **TC_AUTH_10** | Đăng nhập Khách hàng Portal thành công | Positive | Tài khoản khách hàng đã kích hoạt (`trang_thai = 1`) | 1. Mở `/customer/login`<br>2. Nhập Email/SĐT và mật khẩu đúng<br>3. Bấm Đăng nhập | `username = "khach_vip@gmail.com"`<br>`password = "12345678"` | Lưu session `customer`, đồng bộ `customerCartCount`, chuyển hướng về `/home` | **PASS** |
| **TC_AUTH_11** | Cảnh báo đăng ký khi SĐT ít hơn 10 chữ số | Negative / BVA | Đang ở trang `/register` | 1. Nhập SĐT 6 số<br>2. Tick điều khoản và bấm Đăng ký | `soDienThoai = "098765"` | Hiển thị SweetAlert2: `"Số điện thoại phải từ 10 đến 11 chữ số đúng chuẩn Việt Nam!"` | **PASS** |
| **TC_AUTH_12** | Cảnh báo đăng ký khi mật khẩu ngắn hơn 8 ký tự | Negative / BVA | Đang ở trang `/register` | 1. Nhập mật khẩu 5 ký tự<br>2. Tick điều khoản và bấm Đăng ký | `password = "12345"`<br>`confirmPassword = "12345"` | Hiển thị SweetAlert2: `"Mật khẩu bắt buộc phải chứa tối thiểu 8 ký tự để bảo mật!"` | **PASS** |

---

## 2. PHÂN HỆ QUẦY THU NGÂN POS & THANH TOÁN (POS CASHIER & PAYMENT)

| Test Case ID | Tên ca kiểm thử | Loại test | Tiền điều kiện | Các bước thực hiện | Dữ liệu đầu vào (Test Data) | Kết quả mong đợi | Trạng thái |
| :---: | :--- | :---: | :--- | :--- | :--- | :--- | :---: |
| **TC_PAY_01** | Thanh toán tiền mặt tại quầy và tính tiền thừa | Positive | Đơn hàng tổng phải trả 85.000 VNĐ | 1. Chọn Tiền mặt (`maPt = 1`)<br>2. Nhập tiền khách đưa 100.000 VNĐ<br>3. Chốt đơn | `tongPhaiTra = 85000`<br>`tienKhachDua = 100000`<br>`maPt = 1` | `tienThua = 15000`, `trangThaiThanhToan = 1`, `trangThaiDon = 4` (Hoàn thành) | **PASS** |
| **TC_PAY_02** | Xử lý tự động đơn hàng 0 VNĐ | Positive | Áp voucher hoặc đổi điểm trừ hết giá trị đơn | 1. Áp giảm giá làm `tongPhaiTra <= 0`<br>2. Bấm Thanh toán | `tongTienHang = 60000`<br>`tienGiamGia = 60000`<br>`tongPhaiTra = 0` | Tự động chuyển `maPt = 1` (Tiền mặt/Miễn phí), `trangThaiThanhToan = 1`, `trangThaiDon = 4`, không sinh VietQR | **PASS** |
| **TC_PAY_03** | Tính thuế VAT 8% trên số tiền sau giảm trừ | Positive | Đơn hàng áp voucher giảm một phần | 1. Chọn món 100.000 VNĐ<br>2. Giảm 20.000 VNĐ<br>3. Kiểm tra thuế VAT và tổng trả | `tongTienHang = 100000`<br>`tienGiamGia = 20000`<br>`billBeforeTax = 80000` | `vatPrice = Math.round(80000 * 0.08) = 6400 VNĐ`. Tổng phải trả = `86400 VNĐ` | **PASS** |
| **TC_PAY_04** | Thanh toán VietQR động cho đơn > 0đ | Positive | Chọn hình thức chuyển khoản (`maPt = 2`), đơn > 0đ | 1. Chọn VietQR<br>2. Bấm Thanh toán | `maPt = 2`<br>`tongTienHang = 100000` (`tongPhaiTra = 108000`) | Lưu đơn ở trạng thái chờ (`trang_thai_thanh_toan = 0`, `trang_thai_don = 0`) và yêu cầu sinh mã QR 108.000 VNĐ | **PASS** |
| **TC_PAY_05** | Tích điểm CRM sau khi hoàn tất hóa đơn (10.000đ = 1 điểm) | Positive | Đơn có gắn khách hàng `KH00001` | 1. Hoàn tất đơn 150.000đ trước VAT (tổng trả sau VAT 8%: `tong_phai_tra = 162000`) | `maKh = "KH00001"`<br>`tongPhaiTra = 162000` | Cộng tự động `diemCong = tong_phai_tra / 10000 = 16 điểm` *(khớp `DonHangServiceImpl`)* | **PASS** |

---

## 3. PHÂN HỆ QUẢN TRỊ SẢN PHẨM & MENU PORTAL (PRODUCT CRUD & SEARCH)

| Test Case ID | Tên ca kiểm thử | Loại test | Tiền điều kiện | Các bước thực hiện | Dữ liệu đầu vào (Test Data) | Kết quả mong đợi | Trạng thái |
| :---: | :--- | :---: | :--- | :--- | :--- | :--- | :---: |
| **TC_PROD_01** | Thêm mới và cập nhật món nước có kích cỡ, giá bán hợp lệ | Positive | Đang ở `/admin/sanpham?action=create` | 1. Nhập tên món, chọn danh mục<br>2. Tick Size đầu tiên kèm giá 35.000đ & 350ml<br>3. Bấm Lưu, sau đó mở Sửa đổi tên | `tenSp = "Tra Sua TestNG ..."`<br>`maDm = "DM00001"`<br>`size_price = 35000`, `size_volume = "350ml"` | Thêm mới (`msg=createsuccess`) và sửa (`msg=updatesuccess`) thành công vào `SAN_PHAM` và `SAN_PHAM_KICH_CO` | **PASS** |
| **TC_PROD_02** | Báo lỗi khi thêm món mới nhưng không chọn kích cỡ | Negative / BVA | Đang ở `/admin/sanpham?action=create` | 1. Nhập tên món và danh mục<br>2. Bỏ chọn toàn bộ kích cỡ<br>3. Bấm Lưu | `tenSp = "Trà Test Thiếu Size"`<br>`maDm = "DM00001"`<br>Không chọn size | **Client UI (SweetAlert2):** `"Hệ thống yêu cầu sản phẩm bắt buộc phải bật cấu hình tối thiểu một kích cỡ và giá bán!"`<br>**Server:** `"Sản phẩm mới bắt buộc phải cấu hình tối thiểu một kích cỡ và giá bán đi kèm!"` | **PASS** |
| **TC_PROD_03** | Báo lỗi khi bỏ trống Tên đồ uống hoặc Danh mục | Negative | Đang ở `/admin/sanpham?action=create` | 1. Để trống `tenSp` hoặc `maDm`<br>2. Bấm Lưu | `tenSp = ""` hoặc `maDm = ""` | **Client UI:** HTML5 `required` chặn submit.<br>**Server:** `"Vui lòng nhập đầy đủ Tên đồ uống và Nhóm danh mục!"` | **PASS** |
| **TC_PROD_04** | Soft Delete sản phẩm đã phát sinh hóa đơn | Positive | Sản phẩm `SP00001` đã có trong `CHI_TIET_DON_HANG` | 1. Chọn xóa `SP00001`<br>2. Xác nhận xóa | `id = "SP00001"` | Cập nhật `trang_thai = 0` trong `SAN_PHAM`, trả về `msg=softdeletesuccess`, giữ nguyên lịch sử hóa đơn | **PASS** |
| **TC_PROD_05** | Hard Delete sản phẩm chưa từng có hóa đơn | Positive | Món vừa tạo mới để test, chưa từng bán | 1. Chọn xóa dòng vừa sửa trong `/admin/sanpham`<br>2. Xác nhận SweetAlert2 `"Đồng ý"` | Món tạm vừa tạo trong `CrudTest` | Xóa khỏi `SAN_PHAM_KICH_CO` và `SAN_PHAM`, trả về `msg=harddeletesuccess`, không còn hiển thị trong bảng | **PASS** |
| **TC_PROD_06** | Tìm kiếm món nước trên thực đơn Portal `/products` | Positive & Negative | Đang ở `/products` với dữ liệu seed | 1. Tìm `"Trà Sữa"`<br>2. Tìm `"MonNuocKhongTonTaiXYZ999"` | `search = "Trà Sữa"`<br>`search = "MonNuocKhongTonTaiXYZ999"` | Từ khóa `"Trà Sữa"` hiện danh sách món khớp tên; từ khóa không tồn tại hiện `"Không tìm thấy món nước nào phù hợp!"` | **PASS** |

---

## 4. PHÂN HỆ KHUYẾN MÃI & TIÊU ĐIỂM CRM (VOUCHER & LOYALTY)

| Test Case ID | Tên ca kiểm thử | Loại test | Tiền điều kiện | Các bước thực hiện | Dữ liệu đầu vào (Test Data) | Kết quả mong đợi | Trạng thái |
| :---: | :--- | :---: | :--- | :--- | :--- | :--- | :---: |
| **TC_VOUCHER_01** | Áp dụng Voucher giảm % bị giới hạn bởi mức giảm tối đa | Positive / BVA | Đơn 200.000 VNĐ, mã `HAPPYHOUR20` (giảm 20%, tối đa 25.000đ, đơn tối thiểu 50.000đ) | Tính chiết khấu cho đơn 200.000 VNĐ | `code = "HAPPYHOUR20"`<br>`tongTienHang = 200000` | Số tiền giảm chốt bằng trần `discount = 25000 VNĐ` (và `50000 VNĐ` với trần 50k trên đơn 500k) | **PASS** |
| **TC_VOUCHER_02** | Không giảm khi đơn chưa đạt giá trị tối thiểu | Negative / BVA | Mã `TEA_WELCOME10` yêu cầu đơn tối thiểu 40.000 VNĐ | Áp mã `TEA_WELCOME10` cho đơn 30.000 VNĐ | `code = "TEA_WELCOME10"`<br>`tongTienHang = 30000`<br>`donToiThieu = 40000` | Không giảm (`discount = 0`), báo đơn chưa đạt giá trị tối thiểu | **PASS** |
| **TC_VOUCHER_03** | Đổi điểm tích lũy CRM sang tiền trừ đơn (1 điểm = 1.000đ) | Positive | Khách hàng có 50 điểm | Dùng 30 điểm cho đơn 60.000 VNĐ | `diemSuDung = 30`<br>`tongTienHang = 60000`<br>`currentPoints = 50` | Trừ `tienTruDiem = 30000 VNĐ`, còn phải trả `30000 VNĐ`, điểm dư còn `20` | **PASS** |

---

## 5. PHÂN HỆ ĐẶT HÀNG TRỰC TUYẾN CLICK & COLLECT (PORTAL CHECKOUT)

| Test Case ID | Tên ca kiểm thử | Loại test | Tiền điều kiện | Các bước thực hiện | Dữ liệu đầu vào (Test Data) | Kết quả mong đợi | Trạng thái |
| :---: | :--- | :---: | :--- | :--- | :--- | :--- | :---: |
| **TC_CART_01** | Đặt hàng Click & Collect với giờ hẹn lấy hợp lệ (>= 13 phút) | Positive / BVA | Đang ở `/checkout` có giỏ hàng hợp lệ | 1. Chọn giờ hẹn cách hiện tại 13 / 15 / 25 phút<br>2. Gọi `DonHangServiceImpl.validateThoiGianHenLay` | `thoiGianHenLay = now + 25 phút` (biên `>= 13 phút`) | Tạo đơn thành công (`loai_don_hang = 3`, `trang_thai_don = 0`) | **PASS** |
| **TC_CART_02** | Báo lỗi khi giờ hẹn lấy quá gấp (< 13 phút) | Negative / BVA | Đang ở `/checkout` | Chọn giờ hẹn cách hiện tại 5 phút hoặc 12 phút | `thoiGianHenLay = now + 12 phút` | `validateThoiGianHenLay` trả `false`, báo lỗi `"Loi: Thoi gian hen lay phai cach thoi diem hien tai toi thieu 15 phut!"` | **PASS** |
| **TC_CART_03** | Chặn đặt trùng đơn khi bấm lại (Double Checkout) | Negative / Security | Đơn vừa được đặt thành công | Bấm Back trình duyệt và submit lại với token cũ | `checkoutToken` đã bị xóa khỏi Session | Phát hiện token không hợp lệ, redirect về `/cart?msg=double_checkout_detected` | **PASS** |
| **TC_CART_04** | Luồng Mua ngay (Buy Now) dọn Session và giữ nguyên giỏ hàng DB | Positive | Khách bấm "Mua ngay" trên trang chi tiết món | Đặt hàng thành công qua `buyNowItem` | `buyNowItem` trong session | Tạo đơn thành công, xóa `buyNowItem` khỏi session, giữ nguyên số món trong `GIO_HANG` DB | **PASS** |

---

## 6. KIỂM THỬ RÀNG BUỘC CSDL & NGHIỆP VỤ SERVICE (`schema.sql`)

| Test Case ID | Tên ca kiểm thử | Loại test | Tiền điều kiện | Các bước thực hiện | Dữ liệu đầu vào (Test Data) | Kết quả mong đợi | Trạng thái |
| :---: | :--- | :---: | :--- | :--- | :--- | :--- | :---: |
| **TC_AUTH_DB_01** | Ràng buộc `UNIQUE` bảng `NHAN_VIEN` (`ten_dang_nhap`, `so_dien_thoai`, `email`) | Negative | Seed `NV00001..NV00003` đã có trong `NHAN_VIEN` | Kiểm tra tạo nhân viên trùng username, SĐT hoặc email | `username="staff"`, `sdt="0912345678"`, `email="staff@teapos.vn"` | Ném `IllegalArgumentException` chặn dữ liệu trùng `UNIQUE` | **PASS** |
| **TC_AUTH_DB_02** | Ràng buộc `KHACH_HANG CHECK (diem_tich_luy >= 0)` khi trừ điểm | Positive & Negative | `KH00003` có `diem_tich_luy = 50` | 1. Trừ 30 điểm<br>2. Tiếp tục trừ 30 điểm khi còn 20 | `balance = 50`, `diemTru = 30` x 2 | Lần 1 còn 20 điểm; lần 2 bị chặn (`false`), giữ nguyên 20 điểm | **PASS** |
| **TC_AUTH_DB_03** | Thăng hạng CRM theo tổng chi tiêu (`KhachHangServiceImpl`) | Positive / BVA | Khách hàng có lịch sử đơn hoàn thành | Kiểm tra các mốc chi tiêu 500k, 2M, 5M VNĐ | `0, 499999, 500000, 1999999, 2000000, 4999999, 5000000` | Trả về đúng `ma_hang`: `1` (Đồng) -> `2` (Bạc) -> `3` (Vàng) -> `4` (Kim Cương) | **PASS** |
| **TC_PAY_DB_01** | Chặn khấu trừ âm thỏa `DON_HANG CHECK (>= 0)` & định dạng `ma_dh` | Positive / BVA | Voucher hoặc điểm trừ vượt tổng tiền hàng | Chốt đơn khi `tienGiamGia > tongTienHang` hoặc `tienTruDiem > conLai` | `(70000, 100000, 0)` và `(50000, 20000, 50000)` | Khấu trừ bị chặn đúng trần, 5 cột tiền/điểm `>= 0`, `ma_dh` khớp `^TEA-\d{8}-\d{5}$` | **PASS** |
| **TC_PAY_DB_02** | Ràng buộc `CHI_TIET_DON_HANG CHECK (so_luong > 0, gia_chot >= 0)` | Negative / BVA | Kiểm tra dữ liệu chi tiết món trước khi lưu | Kiểm thử `soLuong = 0` và `giaChot = -1000` | `(1, 35000)`, `(0, 35000)`, `(1, -1000)` | Hợp lệ với `(1, 35000)`, ném `IllegalArgumentException` khi `<= 0` hoặc `< 0` | **PASS** |
| **TC_PAY_DB_03** | Hủy đơn (`trang_thai_don = 5`) hoàn điểm tiêu & thu hồi điểm cộng có điều kiện | Positive | Đơn dùng 20 điểm, tổng trả 108.000đ | Hủy đơn với `oldStatus = 4` vs `oldStatus = 0` | `currentPoints = 100`, `diemSuDung = 20`, `tongPhaiTra = 108000` | `oldStatus = 4` còn `110` điểm (`+20 - 10`); `oldStatus = 0` còn `120` điểm (`+20`) | **PASS** |
| **TC_PROD_DB_01** | Ràng buộc `SAN_PHAM.ten_sp UNIQUE` không phân biệt hoa thường | Negative | Món `"Trà Sữa Trân Châu Hoàng Gia"` có sẵn trong DB | Tạo món mới trùng tên chữ thường | `tenSp = "trà sữa trân châu hoàng gia"` | Ném `IllegalArgumentException` vi phạm `UNIQUE ten_sp` | **PASS** |
| **TC_PROD_DB_02** | Cập nhật sản phẩm phải bật "Mở bán" ít nhất 1 kích cỡ (`SanPhamController`) | Negative & Positive | Đang sửa món có 2 kích cỡ | 1. Tắt hết `trangThai = false`<br>2. Bật 1 size `trangThai = true` | `false/false` vs `false/true` | Chặn khi tắt hết kích cỡ; hợp lệ khi còn ít nhất 1 size mở bán | **PASS** |
| **TC_PROD_DB_03** | Xóa kích cỡ kiểm tra cả `CHI_TIET_DON_HANG` và `CHI_TIET_GIO_HANG` | Positive | Bỏ chọn size khi cập nhật món (`SanPhamServiceImpl`) | Kiểm tra 4 tổ hợp có mặt trong đơn hàng / giỏ hàng | `(true,false)`, `(false,true)`, `(true,true)`, `(false,false)` | Chỉ `HARD_DELETE` khi không có trong cả 2 bảng; ngược lại `SOFT_DELETE` (`trang_thai = 0`) | **PASS** |
| **TC_VOUCHER_DB_01** | Ràng buộc `CHECK CHUONG_TRINH_KHUYEN_MAI` (`loai_giam`, `gia_tri_giam`) | Negative | Kiểm tra dữ liệu khuyến mãi | Truyền `loaiGiam` ngoài `{1, 2}` hoặc `giaTriGiam <= 0` | `(0, 10000)`, `(3, 10000)`, `(1, 0)`, `(1, -5000)` | Ném `IllegalArgumentException` vi phạm ràng buộc `CHECK` | **PASS** |
| **TC_VOUCHER_DB_02** | Xác thực `TEA_VIP20K`, hạng thẻ, `is_public`, lượt cá nhân, số lượng và hạn dùng | Positive & Negative | Seed `TEA_VIP20K` (`hang_ap_dung = 3`, `is_public = 0`, `ca_nhan = 2`) | Kiểm tra khách vãng lai, hạng 1, hạng 3 (1 lượt & 2 lượt), hết số lượng, hết hạn | `KH00001` (hạng 3) vs `KH00003` (hạng 1) vs khách vãng lai | Chỉ chấp nhận đúng hạng thẻ, còn hạn, còn lượt cá nhân và còn quỹ toàn hệ thống | **PASS** |
| **TC_VOUCHER_DB_03** | Ràng buộc cập nhật và Soft/Hard Delete trong `VoucherController` | Positive & Negative | Voucher đang sửa hoặc xóa | Kiểm tra ngày hợp lệ, `soLuong >= soLuongDaDung`, giới hạn cá nhân, và `hasOrders` | `soLuong = 5 < daDung = 10`, `caNhan = 1 < maxThucTe = 3` | Chặn cập nhật sai logic; `SOFT_DELETE` nếu đã có trong `DON_HANG`, ngược lại `HARD_DELETE` | **PASS** |
| **TC_CART_DB_01** | Đơn Online 0đ giữ `trang_thai_don = 0` (Chờ duyệt), khác POS (`4`) | Positive | Giỏ hàng 60.000đ áp giảm giá về 0đ | Đặt đơn Online (`placeOrderOnline`) với `maPt = 2` | `tongTienHang = 60000`, `tienGiamGia = 60000`, `maPt = 2` | `tongPhaiTra = 0`, `maPt = 1`, `trangThaiThanhToan = 1`, `loaiDonHang = 3`, `trangThaiDon = 0` | **PASS** |
| **TC_CART_DB_02** | Tách mã đơn SePay Webhook `TEA<yyyyMMdd><serial>` và dung sai `< 100đ` | Positive & Negative | Đơn QR đang chờ đối soát `108.000đ` | Đối chiếu nội dung chuyển khoản và số tiền nhận | `"CHUYEN KHOAN TEA2026112700001"`, `107950` vs `107000` | Khớp `TEA-20261127-00001`; chấp nhận lệch `< 100đ` (`107950`), từ chối lệch `>= 100đ` (`107000`) | **PASS** |
