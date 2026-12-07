# NHẬT KÝ AI (TUẦN 5): DEBUG LỖI CÙNG AI
> **Môn học:** SOF309 - Kiểm thử nâng cao cùng AI (FPT Polytechnic)  
> **Sinh viên:** Phạm Thiện Quang | **MSSV:** TV00472 | **Lớp:** SD21307  
> **Đề tài:** Hệ thống bán hàng TEA POS & Click & Collect  
> **GVHD:** ThS. Trần Quang Bình  
> **Công cụ AI sử dụng:** Gemini / ChatGPT  
> **Thời gian:** Tuần 5 (06/12/2026)

---

## 1. Ngữ cảnh & Mục tiêu
Trong quá trình chạy bộ Unit Test (105 test) và Selenium TestNG (18 test) trên máy cá nhân (Tomcat 11, SQL Server, Chrome 158) cũng như chuẩn bị đưa lên GitHub Actions, bộ test gặp một số lỗi liên quan tới timeout khi kiểm tra xóa, `NullPointerException` khi chạy theo group, kích thước màn hình Headless, sai lệch công thức giữa test với DB thật và kiểm chứng chụp ảnh lỗi. Mình gửi log lỗi cùng bối cảnh code cho AI để tìm nguyên nhân và sửa dứt điểm.

---

## 2. Câu lệnh đã gửi cho AI (Prompt)

```text
Mình đang gặp 5 vấn đề khi chạy bộ test dự án TEA POS (Java 17, JUnit 5, TestNG 7.10.2, Selenium 4.20.0):
1. Trong CrudTest.testDeleteProductHardDeleteSuccess, sau khi xóa cứng sản phẩm thành công, dòng Assert.assertFalse(productPage.isProductDisplayed(updatedProductName)) bị đứng yên khoảng 10 giây rồi mới pass.
2. Khi chạy mvn test -Dgroups=smoke, các hàm @BeforeMethod / @AfterMethod trong BaseUiTest bị TestNG bỏ qua gây NullPointerException ở biến driver.
3. Khi chạy Chrome Headless (--headless=new), một số phần tử trên bảng #productTable bị ẩn hoặc bị che khi cuộn trong .admin-content gây ElementClickInterceptedException.
4. Một số Unit Test ở Tuần 2 viết theo giả định (TC_PAY_05 tính điểm trên billBeforeTax, TC_CART_01/02 tự chặn mốc 15 phút) bị lệch so với code thật trong DonHangServiceImpl và schema.sql.
5. Cần kiểm chứng chắc chắn TestListener.onTestFailure() lưu được ảnh chụp vào screenshots/ khi test fail.

Hãy phân tích nguyên nhân từng lỗi và chỉ ra cách sửa chuẩn nhất.
```

---

## 3. Kết quả phân tích của AI (Raw Output)

AI giải thích nguyên nhân và gợi ý cách xử lý cho từng trường hợp:
1. **Chờ 10 giây khi kiểm tra đã xóa:** Hàm `isProductDisplayed()` dùng `ExpectedConditions.visibilityOfElementLocated(...)`. Khi sản phẩm đã bị xóa khỏi bảng, Selenium luôn đợi đủ `10s` timeout rồi mới ném `TimeoutException` và trả về `false`. Cách đúng là viết riêng hàm kiểm tra phủ định `isProductNotDisplayed()` dùng `ExpectedConditions.invisibilityOfElementLocated(...)`.
2. **Bị bỏ qua `@BeforeMethod` khi lọc group:** TestNG chỉ chạy các hàm `@Before*` / `@After*` khi lọc `-Dgroups=smoke` nếu gắn thêm thuộc tính `alwaysRun = true`.
3. **Ẩn phần tử trên viewport hẹp:** Do giao diện dùng lớp Bootstrap `d-none d-lg-block` (chỉ hiện từ `992px` trở lên), nên khi chạy headless cần ép `--window-size=1920,1080` và cuộn tới phần tử trước khi click.
4. **Lệch nghiệp vụ so với code thật:** `DonHangServiceImpl.java` tính điểm CRM trên `tong_phai_tra` (sau VAT 8%) và kiểm tra giờ hẹn lấy qua `validateThoiGianHenLay()` với biên `diffMinutes >= 13`. Cần cập nhật test theo đúng code thật và bổ sung các ràng buộc `CHECK`/`UNIQUE` trong `schema.sql`.
5. **Chụp ảnh lỗi với `ITestListener`:** Giữ `WebDriver` theo từng luồng bằng `ThreadLocal` trong `DriverManager`, chụp ảnh ở `onTestFailure()` trước khi `@AfterMethod` gọi `quitDriver()`.

---

## 4. Chỉnh sửa của mình & Kết quả kiểm chứng

Mình đã áp dụng và chạy kiểm chứng từng sửa lỗi trong mã nguồn:
* `ProductPage.java` & `CrudTest.java`: thêm `isProductNotDisplayed(String productName)` dùng `invisibilityOfElementLocated` -> giúp suite TestNG (18/18 PASS) giảm thời gian chạy từ `66.29 s` xuống `58.97 s`.
* `BaseUiTest.java`, `LoginTest.java`, `RegisterTest.java`: thêm `alwaysRun = true` vào các method `@BeforeSuite`, `@BeforeMethod`, `@AfterMethod` -> `mvn test "-Dgroups=smoke"` chạy không còn lỗi `NullPointerException`.
* `DriverManager.java` & `BasePage.java`: cấu hình cố định `--window-size=1920,1080`, đầy đủ cờ headless và `scrollIntoView({block: 'center', inline: 'nearest'})`.
* 5 file trong `controllers/` & `docs/TEST_CASES.md`: sửa `TC_PAY_05` theo `tong_phai_tra`, cho `PortalCheckoutControllerTest` gọi trực tiếp `DonHangServiceImpl.getInstance().validateThoiGianHenLay(...)`, bổ sung các test ràng buộc DB `schema.sql` -> đạt **105/105 PASS**.
* `screenshots/testStaffLoginDataDriven_20261126_215317_513.png` (`48.510 bytes`): kiểm tra mở ảnh thấy chụp rõ trang đăng nhập TEA POS kèm popup SweetAlert2 khi cố tình truyền sai mật khẩu.
