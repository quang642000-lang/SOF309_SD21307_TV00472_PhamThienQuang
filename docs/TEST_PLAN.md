# KẾ HOẠCH KIỂM THỬ (TEST PLAN)
### Dự án: Hệ thống bán hàng TEA POS & Click & Collect
> **Môn học:** SOF309 - Kiểm thử nâng cao cùng AI (FPT Polytechnic)  
> **Sinh viên:** Phạm Thiện Quang | **MSSV:** TV00472 | **Lớp:** SD21307  
> **Giảng viên hướng dẫn:** ThS. Trần Quang Bình

---

## 1. MỤC TIÊU KIỂM THỬ (TEST OBJECTIVES)

| STT | Mục tiêu kiểm thử | Ý nghĩa thực tế | Hoạt động kiểm thử | Phân loại |
| :---: | :--- | :--- | :--- | :---: |
| **1** | **Kiểm tra xác thực và chống dò mật khẩu (Auth & Brute-Force)** | Ngăn chiếm quyền vào màn hình POS/Admin và bảo vệ thông tin khách hàng. | Unit Test hàm băm Salted SHA-256, khóa tài khoản 5 phút (300 giây) sau 5 lần nhập sai, và bắt lỗi trùng SĐT/Email. | **Verification** |
| **2** | **Đảm bảo tính đúng tiền hóa đơn, VAT 8% và điểm CRM (POS)** | Tránh lệch doanh thu, sai tiền thừa hoặc lỗi thanh toán ở đơn hàng 0đ. | Unit Test tính tiền hàng, voucher, đổi điểm CRM, VAT 8%, tích điểm trên `tong_phai_tra`, đơn 0đ và hủy đơn hoàn điểm. | **Verification** |
| **3** | **Bảo toàn dữ liệu sản phẩm đa kích cỡ và lịch sử hóa đơn** | Tránh tạo món thiếu giá bán hoặc xóa nhầm dữ liệu hóa đơn cũ. | Unit Test & UI Test bắt buộc nhập size/giá, `UNIQUE ten_sp`, rẽ nhánh Soft Delete / Hard Delete theo `CHI_TIET_DON_HANG` và `CHI_TIET_GIO_HANG`. | **Verification** |
| **4** | **Kiểm thử tự động trên giao diện trình duyệt (UI Automation)** | Đảm bảo luồng đăng nhập, đăng ký, tìm kiếm và CRUD hoạt động đúng trên Chrome thật. | Xây dựng Selenium WebDriver 4 + TestNG theo mô hình Page Object Model (POM), dùng `WebDriverWait`, `@DataProvider` và chụp ảnh khi lỗi. | **Validation** |
| **5** | **Tích hợp kiểm thử tự động trên CI/CD (GitHub Actions)** | Tự động phát hiện lỗi mỗi lần push code hoặc mở pull request. | Cấu hình workflow `.github/workflows/test.yml` chạy `mvn test` trên `ubuntu-latest` + Chrome Headless và xuất báo cáo lên Artifacts. | **Verification** |

---

## 2. KIỂM THỬ VÀ GỠ LỖI (TESTING VS DEBUGGING)

* **Kiểm thử (Testing):** Chạy các bộ test tự động (JUnit 5 và TestNG Selenium) để kiểm tra hành vi thực tế của hệ thống có khớp với tài liệu đặc tả (`SPECIFICATIONS.md`) và phát hiện lỗi trước khi triển khai.
* **Gỡ lỗi (Debugging):** Khi test fail hoặc báo sai lệch, đọc stack trace / ảnh chụp lỗi trong `screenshots/`, tìm nguyên nhân trong Controller/Service/Page Object, sửa code rồi chạy lại toàn bộ suite để xác nhận đạt 100% Pass.

---

## 3. PHẠM VI KIỂM THỬ (TEST SCOPE)

### 3.1. Trong phạm vi kiểm thử (In-Scope)
* **Xác thực & Phân quyền (`Auth`):**
  * Đăng nhập Admin (`admin` -> `/admin/dashboard`), Thu ngân (`staff` -> `/pos`), Khách hàng (`/customer/login` -> `/home`).
  * Khóa tài khoản 300 giây khi sai mật khẩu 5 lần liên tiếp; `UNIQUE` của bảng `NHAN_VIEN`.
  * Đăng ký khách hàng: SĐT 10–11 số bắt đầu bằng `0`, email hợp lệ, mật khẩu >= 8 ký tự khớp xác nhận, tick đồng ý điều khoản, chặn trùng SĐT/Email; kiểm tra điểm >= 0 và thăng hạng CRM.
* **Quầy thu ngân POS & Thanh toán (`POS & Payment`):**
  * Tính chiết khấu Voucher (tiền mặt và % có trần), đổi điểm CRM (1 điểm = 1.000 VNĐ), chặn khấu trừ vượt tổng tiền (`DON_HANG >= 0`).
  * Thuế VAT 8% trên `billBeforeTax`, tiền thừa tại quầy, VietQR cho đơn > 0đ, tự động hoàn tất đơn 0đ không sinh QR.
  * Tích điểm trên `tong_phai_tra` (`tong_phai_tra / 10000`) và hoàn/thu hồi điểm khi hủy đơn (`trang_thai_don = 5`).
* **Quản trị Sản phẩm & Khuyến mãi (`Admin CRUD & Voucher`):**
  * Form tạo/sửa sản phẩm: bắt buộc tên, danh mục, ít nhất 1 kích cỡ mở bán; chặn trùng tên món (`UNIQUE ten_sp`).
  * Xóa sản phẩm/biến thể size: Soft Delete khi đã phát sinh đơn hàng/giỏ hàng, Hard Delete khi chưa phát sinh.
  * Kiểm tra ràng buộc `CHUONG_TRINH_KHUYEN_MAI` (`loai_giam IN (1, 2)`, `gia_tri_giam > 0`, `hang_ap_dung`, `is_public`, `so_luot_dung_ca_nhan`, ngày hiệu lực).
* **Đặt hàng Online Click & Collect (`Portal Checkout`):**
  * Gọi `DonHangServiceImpl.validateThoiGianHenLay` kiểm tra biên giờ hẹn lấy (< 13 phút bị chặn, >= 13 phút hợp lệ).
  * Chống double checkout bằng `checkoutToken`, giữ giỏ hàng DB khi Buy Now, xử lý đơn Online 0đ (`trang_thai_don = 0`) và khớp SePay Webhook (lệch < 100đ).
* **Giao diện Web tự động (Selenium UI Test):**
  * Đăng nhập Admin/Thu ngân/Khách hàng (Data-Driven + HTML5 required + SweetAlert2 lỗi).
  * Đăng ký khách hàng (Data-Driven lỗi SĐT, mật khẩu, trùng dữ liệu, chưa tick điều khoản).
  * Tìm kiếm thực đơn Portal (`/products`) và CRUD khép kín sản phẩm Admin (Thêm -> Sửa -> Hard Delete).

### 3.2. Ngoài phạm vi kiểm thử (Out-of-Scope)
* Kiểm thử chịu tải lớn (Load/Stress Testing) và kiểm thử xâm nhập hạ tầng mạng (Penetration Testing).
* Gửi email OTP SMTP thật và thanh toán chuyển khoản ngân hàng thật trên môi trường production.

---

## 4. CHIẾN LƯỢC VÀ KỸ THUẬT KIỂM THỬ

1. **Kỹ thuật Hộp đen (Black-box):**
   * **Phân vùng tương đương (EP):** chia lớp hợp lệ / không hợp lệ cho SĐT, email, mật khẩu, loại giảm giá voucher, trạng thái giỏ hàng/đơn hàng.
   * **Phân tích giá trị biên (BVA):**
     * Số lần đăng nhập sai: `4` (chưa khóa) vs `5` (khóa 300s).
     * Mật khẩu đăng ký: `5` / `7` ký tự (báo lỗi) vs `8` ký tự (hợp lệ); SĐT: `6` / `9` số vs `10`–`11` số.
     * Thời gian hẹn lấy nước: `12` phút (báo lỗi) vs `13` / `15` phút (hợp lệ theo dung sai của `DonHangServiceImpl`).
     * Chiết khấu voucher: đơn `30k` < min `40k` (`TEA_WELCOME10`), đơn `200k` chạm trần `25k` (`HAPPYHOUR20`), đơn `70k` giảm `100k` -> `0đ` (`TEA_FREESHIP100`).
     * Mốc chi tiêu thăng hạng CRM: `499.999đ` (Đồng) vs `500.000đ` (Bạc) vs `2.000.000đ` (Vàng) vs `5.000.000đ` (Kim Cương).
2. **Chiến lược Unit Test (JUnit 5 - Tuần 2):**
   * Mỗi test case độc lập qua `@BeforeEach`, đặt `@DisplayName` tiếng Việt rõ ràng theo mã trong `TEST_CASES.md`.
   * Dùng `@ParameterizedTest` + `@CsvSource`/`@ValueSource`, `assertThrows()` kiểm tra ngoại lệ và `@Timeout(2s)` kiểm tra hiệu năng.
3. **Chiến lược UI Automation (Selenium POM + TestNG - Tuần 3 & 4):**
   * Tách 5 Page Objects trong `ui/pages/` (`BasePage`, `LoginPage`, `RegisterPage`, `ProductPage`, `PortalMenuPage`) và 4 Test Classes trong `ui/tests/` (`BaseUiTest`, `LoginTest`, `RegisterTest`, `CrudTest`).
   * Dùng 100% Explicit Wait (`WebDriverWait`), không dùng `Thread.sleep()`.
   * Dùng TestNG `@DataProvider`, phân nhóm `groups = {"smoke", "regression"}`, chuỗi phụ thuộc `dependsOnMethods`, `testng.xml`, và `TestListener` (`ITestListener`) lưu ảnh PNG vào `screenshots/` khi test thất bại.
4. **Chiến lược CI/CD (GitHub Actions - Tuần 5):**
   * Kích hoạt tự động khi `push` hoặc `pull_request` lên `main`/`master`.
   * Chạy 2 bước trên `ubuntu-latest` + JDK 17: Unit Test JUnit 5 (`mvn clean test -Dtest=*ControllerTest`) và Smoke Test TestNG chế độ Headless (`mvn test -Dgroups=smoke -Dheadless=true`), xuất `target/surefire-reports/` và `screenshots/` thành Artifact `test-execution-results`.

---

## 5. TIÊU CHÍ BẮT ĐẦU VÀ KẾT THÚC (ENTRY & EXIT CRITERIA)

* **Tiêu chí bắt đầu (Entry Criteria):**
  * Mã nguồn Web TEA POS đã được đưa vào `src/main/` và biên dịch thành công.
  * Đã hoàn thiện tài liệu đặc tả `docs/SPECIFICATIONS.md` và danh sách `docs/TEST_CASES.md`.
* **Tiêu chí kết thúc (Exit Criteria):**
  * Toàn bộ Unit Test (105 ca) chạy qua `mvn test` đạt 100% PASS, không có lỗi/failure.
  * Toàn bộ TestNG Selenium UI (18 ca) chạy PASS trên môi trường local có Tomcat + SQL Server, và bỏ qua an toàn khi thiếu server trên CI.
  * Workflow GitHub Actions báo trạng thái **Success**, hoàn thành đủ 6 file nhật ký trong `docs/ai-logs/`.

---

## 6. MÔI TRƯỜNG & CÔNG CỤ KIỂM THỬ

* **Hệ điều hành:** Windows 11 (local) / Ubuntu Latest (GitHub Actions).
* **Công cụ lập trình & build:** IntelliJ IDEA, Java 17 / JDK 21, Apache Maven 3.x, Apache Tomcat 11, SQL Server.
* **Trình duyệt & Framework:** Google Chrome (kèm Chrome Headless), JUnit 5.10.2, TestNG 7.10.2, Selenium WebDriver 4.20.0.
