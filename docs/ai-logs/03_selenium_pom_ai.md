# NHẬT KÝ AI (TUẦN 3–4): SELENIUM PAGE OBJECT MODEL & TESTNG
> **Môn học:** SOF309 - Kiểm thử nâng cao cùng AI (FPT Polytechnic)  
> **Sinh viên:** Phạm Thiện Quang | **MSSV:** TV00472 | **Lớp:** SD21307  
> **Đề tài:** Hệ thống bán hàng TEA POS & Click & Collect  
> **GVHD:** ThS. Trần Quang Bình  
> **Công cụ AI sử dụng:** Gemini / ChatGPT  
> **Thời gian:** Tuần 3 (20/11/2026) & Tuần 4 (26/11/2026)

---

## 1. Ngữ cảnh & Mục tiêu
* **Tuần 3 (Y4 - Phần 1):** Xây dựng bộ khung Selenium WebDriver 4 theo mô hình Page Object Model (POM), tách riêng phần tử DOM vào `ui/pages/` (`BasePage`, `LoginPage`, `RegisterPage`, `ProductPage`, `PortalMenuPage`) và kịch bản test vào `ui/tests/` (`BaseUiTest`, `LoginTest`, `RegisterTest`, `CrudTest`), chỉ dùng `WebDriverWait` (không dùng `Thread.sleep()`).
* **Tuần 4 (Y4 - Phần 2):** Nâng cấp tầng UI test sang **TestNG 7.10.2**, cấu hình chạy song song với JUnit 5 trong `pom.xml`, phân nhóm `groups` (`smoke` / `regression`), ràng buộc `dependsOnMethods`, dùng `@DataProvider`, tạo `DriverManager` (`ThreadLocal`), `TestListener` (`ITestListener` tự chụp ảnh màn hình lỗi vào `screenshots/`) và `testng.xml`.

---

## 2. Câu lệnh đã gửi cho AI (Prompt)

```text
Mình đang xây dựng UI Automation cho web TEA POS bằng Selenium 4.20.0 + Java 17 + TestNG 7.10.2.
Cấu trúc giao diện JSP thực tế:
- /login & /customer/login: input có name="username", name="password" (HTML5 required), nút submit dạng form button[type='submit'], lỗi server hiện bằng SweetAlert2 (.swal2-popup .swal2-html-container).
- /register: id tenKh, soDienThoai, email, password, confirmPassword, checkbox dongYDieuKhoan, cảnh báo lỗi qua SweetAlert2.
- /admin/sanpham & form tạo/sửa: bảng desktop nằm trong .d-none.d-lg-block (#productTable, #productTableBody tr.product-row), lọc qua #productSearchInput; form #productForm (#tenSp, #maDm, #sizesConfigTableBody).
- /products: thanh tìm kiếm #portalFilterSidebar input[name='search'], danh sách món .product-card.

Hãy giúp mình:
1. Viết BasePage và 4 Page Class (LoginPage, RegisterPage, ProductPage, PortalMenuPage) dùng 100% WebDriverWait, không dùng Thread.sleep().
2. Nâng cấp LoginTest, RegisterTest, CrudTest sang TestNG: dùng @DataProvider, gắn groups ("smoke", "regression"), dùng dependsOnMethods cho luồng Thêm -> Sửa -> Xóa sản phẩm.
3. Tạo DriverManager (ThreadLocal), TestListener (ITestListener chụp ảnh khi fail vào screenshots/) và testng.xml ở gốc dự án; cấu hình pom.xml chạy được cả JUnit 5 lẫn TestNG.
```

---

## 3. Kết quả do AI trả về (Raw Output)

AI sinh ra bộ khung gồm:
* `ui/pages/`: `BasePage.java`, `LoginPage.java`, `RegisterPage.java`, `ProductPage.java`, `PortalMenuPage.java`.
* `ui/utils/DriverManager.java` và `ui/listeners/TestListener.java`.
* `ui/tests/`: `BaseUiTest.java`, `LoginTest.java` (dùng `@DataProvider("staffLoginData")`), `RegisterTest.java` (dùng `@DataProvider("registerInvalidAlertData")`), `CrudTest.java` (dùng `dependsOnMethods`: `testCreateProductSuccess` -> `testEditProductSuccess` -> `testDeleteProductHardDeleteSuccess`).
* Cấu hình `pom.xml` tách 2 execution Surefire (`default-test` và `testng-ui-tests`) cùng `testng.xml`.

---

## 4. Chỉnh sửa lại của mình & Kết quả chạy thực tế

Khi chạy thử trên Chrome kết hợp Tomcat 11 và SQL Server, mình phát hiện và tự sửa các lỗi sau của code AI:

1. **Sửa Locator không khớp DOM thật:** File mẫu cũ dùng `By.id("username")`, `#error-message`, nhưng thực tế JSP dùng `By.name("username")` và hiển thị thông báo lỗi bằng **SweetAlert2** + thuộc tính HTML5 `validationMessage`. Mình cập nhật toàn bộ về đúng selector của Tea POS.
2. **Sửa lỗi ẩn bảng khi chạy viewport hẹp & cuộn form:** Do Bootstrap gắn class `d-none d-lg-block` cho `#productTable` và `#portalFilterSidebar`, khi mở cửa sổ nhỏ sẽ không thấy phần tử. Mình thêm `--window-size=1920,1080` trong `DriverManager.java` và thêm `scrollIntoView({block: 'center', inline: 'nearest'})` trong `BasePage.java`.
3. **Tránh khóa tài khoản Admin & tự dọn dữ liệu test:**
   * Trong ca test sai mật khẩu, mình đổi sang username `"invalid_qa_user"` thay vì dùng `"admin"` để tránh cơ chế Brute-Force khóa tài khoản `admin` trong 5 phút.
   * Ở `CrudTest`, mình gắn timestamp vào tên sản phẩm mới để không đụng ràng buộc `UNIQUE ten_sp`, cuối chuỗi test gọi xóa cứng (Hard Delete) để giữ sạch DB.
   * Gắn `alwaysRun = true` cho `@BeforeSuite`, `@BeforeMethod`, `@AfterMethod` để khi lọc chạy riêng `-Dgroups=smoke` không bị bỏ qua phần khởi tạo `driver`.
4. **Kết quả kiểm thử thực tế (Chrome 158 + Tomcat 11 + SQL Server):**
   * Chạy nhóm Smoke (`mvn test "-Dgroups=smoke"`): **7/7 PASS** (`22.11 s`, `BUILD SUCCESS`).
   * Chạy toàn bộ Suite UI (`testng.xml`): **18/18 PASS** (`0 Failure, 0 Error`).
   * Kiểm chứng `TestListener.onTestFailure()`: giả lập sai mật khẩu qua `-Dtest.admin.pass=WrongPassDemoFail`, hệ thống tự động lưu ảnh chụp màn hình tại `screenshots/testStaffLoginDataDriven_20261126_215317_513.png` (`48.510 bytes`).
   * Khi chạy ở môi trường chưa bật Tomcat (như GitHub Actions), `BaseUiTest` ném `SkipException` để test UI bỏ qua an toàn, không báo lỗi giả.
