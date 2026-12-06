# MINH CHỨNG SỬ DỤNG AI: NHẬT KÝ DEBUG LỖI CÙNG AI (TUẦN 5)
> **Môn học:** SOF309 - Kiểm thử nâng cao cùng AI (FPT Polytechnic)  
> **Sinh viên thực hiện:** Phạm Thiện Quang | **MSSV:** TV00472 | **Lớp:** SD21307  
> **Dự án:** TEA POS SYSTEM - O2O & CLICK & COLLECT ENTERPRISE  
> **Giảng viên hướng dẫn:** ThS. Trần Quang Bình  
> **Công cụ AI:** Gemini / Antigravity AI  
> **Thời gian thực hiện:** Tuần 5 (06/12/2026)

---

## 1. Ngữ cảnh & Mục tiêu (Context & Goal)
* **Ngữ cảnh:** Trong quá trình vận hành bộ JUnit 5 Unit Test (105 test) và TestNG Selenium POM (18 kịch bản UI) trên máy local (Tomcat 11 + SQL Server + Chrome 158) cũng như chuẩn bị chạy trên môi trường CI/CD Ubuntu, nhóm test phát sinh nhiều lỗi thực tế liên quan đến `TimeoutException`, xung đột TestNG/JUnit provider, viewport responsive, sai lệch nghiệp vụ DB/Service và cơ chế chụp ảnh lỗi.
* **Mục tiêu (Y6):** Gửi log lỗi, stack trace và bối cảnh code thật cho AI phân tích nguyên nhân gốc rễ, từ đó kiểm chứng và áp dụng bản sửa lỗi chuẩn xác vào mã nguồn test.

---

## 2. Câu lệnh đã gửi cho AI (Prompt)

```text
Bạn là Senior QA Automation Engineer. Dưới đây là 5 vấn đề thực tế tôi gặp khi chạy bộ kiểm thử TEA POS (Java 17, JUnit 5, TestNG 7.10.2, Selenium 4.20.0):
1. Trong CrudTest.testDeleteProductHardDeleteSuccess, sau khi xóa cứng sản phẩm thành công, bước kiểm tra Assert.assertFalse(productPage.isProductDisplayed(updatedProductName)) bị đứng yên đúng 10 giây rồi mới pass.
2. Khi chạy mvn test -Dgroups=smoke trong cấu hình Surefire có cả JUnit 5 và TestNG, các hàm @BeforeMethod / @AfterMethod trong BaseUiTest bị bỏ qua nếu quên alwaysRun = true, dẫn tới NullPointerException ở biến driver.
3. Khi chạy Chrome Headless (--headless=new), một số nút trên bảng #productTable bị ẩn do Bootstrap d-none d-lg-block hoặc nằm ngoài khung nhìn trong .admin-content gây ElementClickInterceptedException.
4. Một số Unit Test ở Tuần 2 tự mô phỏng công thức (ví dụ TC_PAY_05 tính điểm trên billBeforeTax và TC_CART_01/02 tự chặn mốc 15 phút) chưa khớp 100% với code Service thực tế (DonHangServiceImpl) và ràng buộc CHECK/UNIQUE của schema.sql.
5. Cần kiểm chứng TestListener.onTestFailure() tự động chụp ảnh màn hình vào thư mục screenshots/ khi có AssertionError thật.

Hãy phân tích từng nguyên nhân gốc rễ và đề xuất hướng sửa triệt để, không ảnh hưởng dữ liệu thật và vẫn giữ xanh pipeline CI.
```

---

## 3. Kết quả phân tích & Đề xuất của AI (Raw Output)

1. **Lỗi chờ 10 giây khi kiểm tra xóa (`TimeoutException` nội bộ):**
   * `isProductDisplayed` sử dụng `ExpectedConditions.visibilityOfElementLocated(...)`. Khi sản phẩm đã bị xóa khỏi DOM, Selenium luôn chờ hết toàn bộ `Duration.ofSeconds(10)` trước khi văng `TimeoutException` và trả về `false`.
   * **Đề xuất:** Bổ sung hàm phủ định chuyên biệt `isProductNotDisplayed(String productName)` dùng `ExpectedConditions.invisibilityOfElementLocated(...)` để xác nhận phần tử biến mất ngay lập tức.
2. **Xung đột JUnit 5 / TestNG và `alwaysRun = true` khi lọc `-Dgroups=smoke`:**
   * Khi tách 2 `<execution>` trong `pom.xml` (`default-test` cho `**/controllers/*Test.java` và `testng-ui-tests` cho `testng.xml`), TestNG sẽ bỏ qua các method `@BeforeSuite`, `@BeforeMethod`, `@AfterMethod` nếu chạy `-Dgroups=smoke` mà các method cấu hình không có `alwaysRun = true`.
3. **Responsive viewport & container cuộn nội bộ `.admin-content`:**
   * Thêm `--window-size=1920,1080` trong `DriverManager.initDriver()` để bật breakpoint `lg` (`>= 992px`) ngay cả khi chạy Headless Chrome trên Ubuntu, kết hợp `scrollIntoView({block: 'center', inline: 'nearest'})` trong `BasePage.java` trước khi click.
4. **Đối chiếu trực tiếp Service & `schema.sql`:**
   * Sửa `TC_PAY_05` tính điểm trên `tong_phai_tra` sau VAT 8% (`DonHangServiceImpl.java:117`).
   * Sửa `PortalCheckoutControllerTest` gọi trực tiếp `DonHangServiceImpl.getInstance().validateThoiGianHenLay(...)` (biên dung sai `diffMinutes >= 13`).
   * Bổ sung các ca kiểm tra ràng buộc `CHECK` (`DON_HANG >= 0`, `CHI_TIET_DON_HANG`, `CHUONG_TRINH_KHUYEN_MAI`, `KHACH_HANG.diem_tich_luy >= 0`) và `UNIQUE` (`SAN_PHAM.ten_sp`, `NHAN_VIEN`).
5. **Chụp ảnh màn hình thất bại qua `ITestListener`:**
   * Truy cập `WebDriver` an toàn theo luồng qua `DriverManager.getDriver()` (dùng `ThreadLocal`), chụp `OutputType.FILE` và lưu vào `screenshots/<methodName>_<timestamp>.png` trước khi `tearDownDriver()` đóng trình duyệt.

---

## 4. Chỉnh sửa của Sinh viên & Kết quả kiểm chứng

* **Các file đã được sinh viên kiểm chứng và cập nhật:**
  * `src/test/java/com/poly/sof309/ui/pages/ProductPage.java` & `CrudTest.java`: Tách `isProductNotDisplayed` dùng `invisibilityOfElementLocated` -> Suite TestNG (18/18 PASS) rút ngắn thời gian chạy từ `66.29 s` xuống `58.97 s`.
  * `src/test/java/com/poly/sof309/ui/tests/BaseUiTest.java`, `LoginTest.java`, `RegisterTest.java`: Gắn `alwaysRun = true` cho toàn bộ hook `@BeforeSuite`, `@BeforeMethod`, `@AfterMethod` -> `mvn test "-Dgroups=smoke"` chạy sạch không còn `NullPointerException`.
  * `src/test/java/com/poly/sof309/ui/utils/DriverManager.java` & `BasePage.java`: Chuẩn hóa `--window-size=1920,1080`, `--headless=new`, `--no-sandbox`, `--disable-dev-shm-usage`, `--disable-gpu` và `scrollIntoView`.
  * 5 file Unit Test trong `src/test/java/com/poly/sof309/controllers/` & `docs/TEST_CASES.md`: Đồng bộ theo `schema.sql` và Service thực tế, nâng tổng số Unit Test lên **105/105 PASS**.
  * `screenshots/testStaffLoginDataDriven_20261126_215317_513.png` (`48.510 bytes`): Ảnh lỗi thật được `TestListener.onTestFailure()` lưu lại khi giả lập sai mật khẩu bằng `-Dtest.admin.pass=WrongPassDemoFail`.
