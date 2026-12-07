# SLIDE THUYẾT TRÌNH & KỊCH BẢN BẢO VỆ ASSIGNMENT SOF309
> **Dự án:** TEA POS SYSTEM - O2O & CLICK & COLLECT ENTERPRISE  
> **Sinh viên thực hiện:** Phạm Thiện Quang | **MSSV:** TV00472 | **Lớp:** SD21307  
> **Giảng viên hướng dẫn:** ThS. Trần Quang Bình  
> **Tệp PowerPoint đi kèm:** `TV00472_PhamThienQuang_SOF309_Slide_BaoVe.pptx`

---

## 1. DÀN Ý 9 SLIDE BẢO VỆ (TỐI ĐA 3–5 PHÚT TRÌNH BÀY)

### Slide 1 — Trang bìa: Thông tin Sinh viên & Đề tài
- **Môn học:** SOF309 — Kiểm thử nâng cao cùng AI (FPT Polytechnic)
- **Đề tài:** Kiểm thử tự động toàn diện hệ thống **TEA POS Enterprise & Portal O2O Click & Collect** (Java 17 / Jakarta EE 10 / SQL Server)
- **Sinh viên:** Phạm Thiện Quang | **MSSV:** TV00472 | **Lớp:** SD21307
- **Repository:** `https://github.com/quang642000-lang/SOF309_SD21307_TV00472_PhamThienQuang`

### Slide 2 — Tổng quan Kiến trúc Kiểm thử (Multi-Layer Pyramid)
- **Tầng Tài liệu & Thiết kế (Y2):** Đặc tả `SPECIFICATIONS.md`, `TEST_PLAN.md`, `TEST_CASES.md` (áp dụng Phân vùng tương đương + Phân tích giá trị biên).
- **Tầng Unit Test Controller (Y3):** **JUnit 5 (5.10.2)** — 5 class (`Auth`, `BanHangPOS`, `PortalCheckout`, `SanPham`, `Voucher`), **105/105 PASS** không phụ thuộc DB thật.
- **Tầng UI Automation (Y4):** **Selenium WebDriver 4.20.0 + TestNG 7.10.2 + POM** — 5 Page Objects, 4 Test Classes, **18 kịch bản UI**, `testng.xml`, `DriverManager` (`ThreadLocal`), `TestListener` (`ITestListener`).
- **Tầng CI/CD & AI Logs (Y5 & Y6):** GitHub Actions (`ubuntu-latest`, JDK 17, Headless Chrome `--headless=new`), xuất Artifact `test-execution-results`, đủ 6/6 file trong `docs/ai-logs/`.

### Slide 3 — Kế hoạch Kiểm thử & Ma trận Test Case (Y2)
- Bao phủ **6 phân hệ chính:** Xác thực & Brute-Force (`TC_AUTH`), Quầy POS & Thuế VAT 8% (`TC_PAY`), Quản trị Sản phẩm & Size (`TC_PROD`), Voucher & Đổi điểm CRM (`TC_VOUCHER`), Đặt hàng Click & Collect + SePay Webhook (`TC_CART`), Ràng buộc CSDL `schema.sql` (`TC_*_DB`).
- Trọng tâm kỹ thuật:
  - Phân tích giá trị biên (BVA): mật khẩu `7/8` ký tự, SĐT `9/10/11/12` số, thời gian hẹn lấy `< 13` vs `>= 13` phút, hạn mức chi tiêu thăng hạng `500k / 2M / 5M`.
  - Bảng đồng bộ 1–1 giữa code thật (`DonHangServiceImpl`, `KhuyenMaiServiceImpl`, `SanPhamServiceImpl`, `schema.sql`) và `docs/TEST_CASES.md`.

### Slide 4 — Kết quả Unit Test & Parameterized Test (Y3)
- Tổng **105 Unit Test (100% PASS, < 1 giây/lần chạy)**:
  - `AuthControllerTest`: **30 test** (Salted SHA-256, Brute-Force 5 lần khóa 5 phút, `NHAN_VIEN UNIQUE`, `diem_tich_luy >= 0`, thăng hạng CRM).
  - `BanHangPOSControllerTest`: **26 test** (VAT 8%, tiền thừa, đơn 0đ, tích điểm `tong_phai_tra / 10000`, `DON_HANG >= 0`, hoàn điểm khi hủy đơn).
  - `PortalCheckoutControllerTest`: **13 test** (gọi trực tiếp `DonHangServiceImpl.validateThoiGianHenLay`, Double Checkout UUID, Buy Now, SePay regex & dung sai `< 100đ`).
  - `SanPhamControllerTest`: **17 test** (`UNIQUE ten_sp`, bắt buộc kích cỡ, Soft vs Hard Delete kiểm tra `CHI_TIET_DON_HANG` & `CHI_TIET_GIO_HANG`).
  - `VoucherControllerTest`: **19 test** (`TEA_WELCOME10`, `HAPPYHOUR20`, `TEA_VIP20K`, `TEA_FREESHIP100`, `CHECK loai_giam / gia_tri_giam`).

### Slide 5 — Selenium POM, TestNG Data-Driven & Chụp ảnh lỗi (Y4)
- **Tách lớp POM chuẩn:** 0 dòng `Thread.sleep()`, 0 `By.` rò rỉ trong `ui/tests/`, 100% `WebDriverWait` (có `isProductNotDisplayed` dùng `invisibilityOfElementLocated`).
- **TestNG Nâng cao (`testng.xml`):**
  - `@DataProvider`: `staffLoginData` (4 bộ tài khoản), `registerInvalidAlertData` (4 bộ dữ liệu sai).
  - `groups = {"smoke", "regression"}` & `dependsOnMethods`: `testCreateProductSuccess` $\rightarrow$ `testEditProductSuccess` $\rightarrow$ `testDeleteProductHardDeleteSuccess` (tạo tên động theo timestamp, tự Hard Delete sạch DB).
  - **Minh chứng `TestListener.onTestFailure`:** ảnh chụp thật `screenshots/testStaffLoginDataDriven_20261126_215317_513.png` (48.510 bytes) bắt lỗi SweetAlert2.

### Slide 6 — Tự động hóa CI/CD với GitHub Actions (Y5)
- Workflow `.github/workflows/test.yml` (`CI Automation Test Suite`) trên `ubuntu-latest`, JDK 17 Temurin.
- 2 bước thực thi tách biệt:
  1. `mvn clean test -Dtest=*ControllerTest` $\rightarrow$ chạy toàn bộ **105/105 Unit Test**.
  2. `mvn test -Dgroups=smoke -Dheadless=true` $\rightarrow$ kích hoạt nhóm `smoke` qua Headless Chrome (`--headless=new`, `--no-sandbox`, `--disable-dev-shm-usage`, `--disable-gpu`), tự skip an toàn bằng `SkipException` khi không có Tomcat/SQL Server.
- Xuất Artifact **`test-execution-results`** (`target/surefire-reports/` + `screenshots/`) — Tab **Actions sáng Xanh (Success)**.

### Slide 7 — Minh chứng sử dụng AI (Y6 - Đủ 6/6 File Logs)
- Hệ thống 6 nhật ký trong `docs/ai-logs/` theo cấu trúc 4 phần (*Ngữ cảnh $\rightarrow$ Prompt $\rightarrow$ Raw Output $\rightarrow$ Sinh viên chỉnh sửa & kiểm chứng*):
  1. `01_test_design_ai.md` — AI + RAG sinh Test Plan & Test Case
  2. `02_junit_script_ai.md` — Sinh & chuẩn hóa Unit Test Controller JUnit 5
  3. `03_selenium_pom_ai.md` — Sinh khung Selenium POM & nâng cấp TestNG
  4. `04_debug_logs_ai.md` — Debug 5 lỗi/sai lệch thực tế cùng AI
  5. `05_github_actions_ai.md` — Thiết kế Headless Chrome & GitHub Actions
  6. `06_code_review_ai.md` — AI Code Review & Refactoring

### Slide 8 — Kịch bản Demo Trực tiếp tại lớp (3 phút)
1. **Bước 1 (45 giây — Unit Test):** Chạy `mvn test "-Dtest=*ControllerTest"` tại Terminal cho thấy **105/105 PASS** dưới 8 giây.
2. **Bước 2 (1 phút 30 giây — Selenium TestNG UI):** Bật Tomcat local và chạy `mvn test "-Dgroups=smoke"` (7 test) hoặc mở `CrudTest` minh họa luồng Chrome tự động đăng nhập $\rightarrow$ tìm kiếm $\rightarrow$ thêm $\rightarrow$ sửa $\rightarrow$ Hard Delete sạch sẽ.
3. **Bước 3 (45 giây — GitHub Actions & Artifacts):** Mở tab **Actions** trên GitHub trình chiếu dấu tích Xanh và gói `test-execution-results`.

### Slide 9 — Chuẩn bị Câu hỏi Vấn đáp (3 câu trọng tâm)
1. **Cách phân tích giá trị biên trong Test Case:**
   - Ví dụ SĐT `9 / 10 / 11 / 12` ký tự (`register.jsp` regex `0\d{9,10}`), mật khẩu `7 / 8` ký tự, thời gian hẹn lấy Click & Collect `< 13` vs `>= 13` phút (`DonHangServiceImpl.validateThoiGianHenLay`), mốc chi tiêu thăng hạng `499.999đ / 500.000đ / 2.000.000đ / 5.000.000đ`.
2. **Cấu trúc Page Object Model & cách tổ chức Locator:**
   - Mọi `By` locator nằm `private final` trong `ui/pages/` (`LoginPage`, `RegisterPage`, `ProductPage`, `PortalMenuPage`), kế thừa `BasePage` (chứa `WebDriverWait`, `scrollIntoView`, SweetAlert2 helper). `ui/tests/` chỉ gọi hành động nghiệp vụ cấp cao và assert kết quả, **0** `By.` và **0** `Thread.sleep()`.
3. **Điểm nào AI làm sai mà sinh viên đã tự tay chỉnh sửa lại:**
   - **Locator giả định:** AI từng sinh `By.id("username")`, `#error-message`, nhưng thực tế Tea POS dùng `By.name("username")` và hiển thị lỗi động bằng **SweetAlert2** (`.swal2-popup .swal2-html-container`) + HTML5 `validationMessage`.
   - **Sai lệch công thức nghiệp vụ & Service:** AI viết test tích điểm trên `billBeforeTax` và hẹn lấy cứng `15` phút; sau khi đối chiếu `DonHangServiceImpl.java` và `schema.sql`, sinh viên sửa lại tích điểm theo `tong_phai_tra` sau VAT 8%, gọi trực tiếp `validateThoiGianHenLay` (`>= 13` phút), thêm `--window-size=1920,1080` khắc phục `d-none d-lg-block`, và tách `isProductNotDisplayed` tránh chờ 10s timeout.
