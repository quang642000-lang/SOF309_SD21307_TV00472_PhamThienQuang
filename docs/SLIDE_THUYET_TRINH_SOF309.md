# SLIDE THUYẾT TRÌNH & KỊCH BẢN BẢO VỆ ASSIGNMENT SOF309
> **Dự án:** Hệ thống bán hàng TEA POS & Click & Collect  
> **Sinh viên thực hiện:** Phạm Thiện Quang | **MSSV:** TV00472 | **Lớp:** SD21307  
> **Giảng viên hướng dẫn:** ThS. Trần Quang Bình  
> **Tệp PowerPoint đi kèm:** `TV00472_PhamThienQuang_SOF309_Slide_BaoVe.pptx`

---

## 1. DÀN Ý 9 SLIDE BẢO VỆ (3–5 PHÚT TRÌNH BÀY)

### Slide 1 — Trang bìa: Thông tin Sinh viên & Đề tài
- **Môn học:** SOF309 - Kiểm thử nâng cao cùng AI (FPT Polytechnic)
- **Đề tài:** Kiểm thử tự động cho hệ thống bán hàng **TEA POS & Đặt nước Online Click & Collect** (Java 17 / Jakarta EE 10 / SQL Server)
- **Sinh viên:** Phạm Thiện Quang | **MSSV:** TV00472 | **Lớp:** SD21307
- **Repository:** `https://github.com/quang642000-lang/SOF309_SD21307_TV00472_PhamThienQuang`

### Slide 2 — Tổng quan Kiến trúc Kiểm thử (Y1 – Y6)
- **Tài liệu & Thiết kế (Y1 – Y2):** Đặc tả `SPECIFICATIONS.md`, `TEST_PLAN.md`, `TEST_CASES.md` (áp dụng Phân vùng tương đương & Phân tích giá trị biên).
- **Unit Test Controller (Y3):** **JUnit 5 (5.10.2)** gồm 5 class (`Auth`, `BanHangPOS`, `PortalCheckout`, `SanPham`, `Voucher`), **105/105 PASS** chạy độc lập không cần DB.
- **UI Automation (Y4):** **Selenium WebDriver 4.20.0 + TestNG 7.10.2 + POM** gồm 5 Page Objects, 4 Test Classes (**18 ca UI PASS**), `testng.xml`, `DriverManager` (`ThreadLocal`), `TestListener` (`ITestListener`).
- **CI/CD & Nhật ký AI (Y5 – Y6):** GitHub Actions (`ubuntu-latest`, JDK 17, Chrome Headless `--headless=new`), xuất Artifact `test-execution-results`, đủ 6/6 file trong `docs/ai-logs/`.

### Slide 3 — Kế hoạch Kiểm thử & Ma trận Test Case (Y2)
- Bao phủ **6 nhóm nghiệp vụ:** Xác thực & Brute-Force (`TC_AUTH`), Quầy POS & VAT 8% (`TC_PAY`), Quản trị Sản phẩm & Size (`TC_PROD`), Voucher & Đổi điểm CRM (`TC_VOUCHER`), Click & Collect + SePay Webhook (`TC_CART`), Ràng buộc CSDL `schema.sql` (`TC_*_DB`).
- Các mốc giá trị biên chính:
  - Mật khẩu `5 / 7` vs `8` ký tự, SĐT `6` vs `10–11` số, giờ hẹn lấy `< 13` vs `>= 13` phút, hạn mức chi tiêu thăng hạng `500k / 2M / 5M`.
  - Đối chiếu trực tiếp với `DonHangServiceImpl`, `KhuyenMaiServiceImpl`, `SanPhamServiceImpl` và `schema.sql`.

### Slide 4 — Kết quả Unit Test & Parameterized Test (Y3)
- Tổng **105 Unit Test (100% PASS dưới 8 giây)**:
  - `AuthControllerTest`: **30 test** (Salted SHA-256, Brute-Force 5 lần khóa 5 phút, `NHAN_VIEN UNIQUE`, điểm `>= 0`, thăng hạng CRM).
  - `BanHangPOSControllerTest`: **26 test** (VAT 8%, tiền thừa, đơn 0đ, tích điểm `tong_phai_tra / 10000`, `DON_HANG >= 0`, hoàn điểm khi hủy đơn).
  - `PortalCheckoutControllerTest`: **13 test** (gọi trực tiếp `DonHangServiceImpl.validateThoiGianHenLay`, token UUID chống double checkout, Buy Now, SePay regex & dung sai `< 100đ`).
  - `SanPhamControllerTest`: **17 test** (`UNIQUE ten_sp`, bắt buộc kích cỡ, Soft vs Hard Delete kiểm tra `CHI_TIET_DON_HANG` & `CHI_TIET_GIO_HANG`).
  - `VoucherControllerTest`: **19 test** (`TEA_WELCOME10`, `HAPPYHOUR20`, `TEA_VIP20K`, `TEA_FREESHIP100`, `CHECK loai_giam / gia_tri_giam`).

### Slide 5 — Selenium POM, TestNG Data-Driven & Chụp ảnh lỗi (Y4)
- **Tách lớp POM:** 0 lệnh `Thread.sleep()`, 0 `By.` trong `ui/tests/`, 100% `WebDriverWait` (có `isProductNotDisplayed` dùng `invisibilityOfElementLocated`).
- **TestNG (`testng.xml`):**
  - `@DataProvider`: `staffLoginData` (4 bộ tài khoản), `registerInvalidAlertData` (4 bộ dữ liệu sai).
  - `groups = {"smoke", "regression"}` & `dependsOnMethods`: `testCreateProductSuccess` -> `testEditProductSuccess` -> `testDeleteProductHardDeleteSuccess` (tạo tên theo timestamp, tự Hard Delete giữ sạch DB).
  - **Chụp ảnh khi fail (`TestListener.onTestFailure`):** ảnh thực tế `screenshots/testStaffLoginDataDriven_20261126_215317_513.png` (48.510 bytes) ghi lại popup SweetAlert2 khi sai mật khẩu.

### Slide 6 — Tự động hóa CI/CD với GitHub Actions (Y5)
- Workflow `.github/workflows/test.yml` (`CI Automation Test Suite`) trên `ubuntu-latest`, JDK 17 Temurin.
- 2 bước chạy:
  1. `mvn clean test -Dtest=*ControllerTest` -> chạy **105/105 Unit Test**.
  2. `mvn test -Dgroups=smoke -Dheadless=true` -> chạy nhóm `smoke` qua Chrome Headless (`--headless=new`, `--no-sandbox`, `--disable-dev-shm-usage`, `--disable-gpu`), bỏ qua an toàn bằng `SkipException` khi không có Tomcat/SQL Server.
- Đóng gói Artifact **`test-execution-results`** (`target/surefire-reports/` + `screenshots/`) — Tab **Actions báo Xanh (Success)**.

### Slide 7 — Minh chứng sử dụng AI (Y6 - Đủ 6/6 File Logs)
- Đủ 6 nhật ký trong `docs/ai-logs/` theo cấu trúc 4 phần (*Ngữ cảnh -> Prompt -> Kết quả AI -> Chỉnh sửa của mình*):
  1. `01_test_design_ai.md` — Thiết kế Test Plan & Test Case
  2. `02_junit_script_ai.md` — Viết & chuẩn hóa Unit Test Controller JUnit 5
  3. `03_selenium_pom_ai.md` — Xây dựng Selenium POM & nâng cấp TestNG
  4. `04_debug_logs_ai.md` — Ghi lại 5 ca debug thực tế cùng AI
  5. `05_github_actions_ai.md` — Cấu hình Chrome Headless & GitHub Actions
  6. `06_code_review_ai.md` — Review code & tối ưu lại test

### Slide 8 — Kịch bản Demo Trực tiếp tại lớp (3 phút)
1. **Bước 1 (45 giây — Unit Test):** Chạy `mvn test "-Dtest=*ControllerTest"` cho thấy **105/105 PASS** trong vài giây.
2. **Bước 2 (90 giây — Selenium TestNG UI):** Bật Tomcat local và chạy `mvn test "-Dgroups=smoke"` hoặc `CrudTest` minh họa trình duyệt tự đăng nhập -> tìm kiếm -> thêm -> sửa -> xóa sạch.
3. **Bước 3 (45 giây — GitHub Actions):** Mở tab **Actions** trên GitHub trình chiếu dấu tích Xanh và tải thử Artifact `test-execution-results`.

### Slide 9 — Chuẩn bị Câu hỏi Vấn đáp (3 câu trọng tâm)
1. **Cách phân tích giá trị biên trong Test Case:**
   - Dựa trực tiếp trên rule thực tế của form và DB: SĐT `6` số vs `10–11` số (`register.jsp` regex `0\d{9,10}`), mật khẩu `5` vs `8` ký tự, thời gian hẹn lấy Click & Collect `12` phút vs `>= 13` phút (`DonHangServiceImpl.validateThoiGianHenLay`), mốc chi tiêu thăng hạng `499.999đ / 500.000đ / 2.000.000đ / 5.000.000đ`.
2. **Cấu trúc Page Object Model & cách tổ chức Locator:**
   - Toàn bộ `By` locator đặt `private final` trong `ui/pages/` (`LoginPage`, `RegisterPage`, `ProductPage`, `PortalMenuPage`), kế thừa `BasePage` (chứa `WebDriverWait`, `scrollIntoView`, xử lý SweetAlert2). Các class trong `ui/tests/` chỉ gọi hàm nghiệp vụ và assert, **0** `By.` và **0** `Thread.sleep()`.
3. **Điểm nào AI làm sai mà mình đã tự sửa lại:**
   - **Locator đoán sai:** AI ban đầu dùng `By.id("username")`, `#error-message`, trong khi Tea POS dùng `By.name("username")` và hiển thị lỗi qua **SweetAlert2** (`.swal2-popup .swal2-html-container`) + HTML5 `validationMessage`.
   - **Sai lệch logic nghiệp vụ:** AI tính điểm CRM trên `billBeforeTax` và đặt cứng biên `15` phút; sau khi đọc lại `DonHangServiceImpl.java` và `schema.sql`, mình sửa lại tính điểm theo `tong_phai_tra` sau VAT 8%, gọi trực tiếp `validateThoiGianHenLay` (`>= 13` phút), thêm `--window-size=1920,1080` xử lý class `d-none d-lg-block`, và thêm `isProductNotDisplayed` để không bị đứng chờ 10 giây timeout.
