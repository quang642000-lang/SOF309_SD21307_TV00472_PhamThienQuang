# MINH CHỨNG SỬ DỤNG AI: CODE REVIEW & TỐI ƯU HÓA MÃ NGUỒN TEST (TUẦN 6)
> **Môn học:** SOF309 - Kiểm thử nâng cao cùng AI (FPT Polytechnic)  
> **Sinh viên thực hiện:** Phạm Thiện Quang | **MSSV:** TV00472 | **Lớp:** SD21307  
> **Dự án:** TEA POS SYSTEM - O2O & CLICK & COLLECT ENTERPRISE  
> **Giảng viên hướng dẫn:** ThS. Trần Quang Bình  
> **Công cụ AI:** Gemini / Antigravity AI (Automated Test Code Review & Refactoring)  
> **Thời gian thực hiện:** Tuần 6 (07/12/2026)

---

## 1. Ngữ cảnh & Mục tiêu (Context & Goal)
* **Ngữ cảnh:** Trước khi đóng gói hồ sơ bảo vệ (Tuần 6 - Y6), toàn bộ mã nguồn kiểm thử gồm 5 class Unit Test JUnit 5 (`controllers/`), 5 class Page Object (`ui/pages/`), 4 class TestNG UI (`ui/tests/`), `DriverManager`, và `TestListener` cần được AI review toàn diện để loại bỏ code trùng lặp, tối ưu CSS/XPath selector và kiểm tra tính sạch sẽ của bộ khung tự động hóa.

---

## 2. Câu lệnh đã gửi cho AI (Prompt)

```text
Bạn là Principal QA Automation Reviewer. Hãy review toàn bộ mã nguồn kiểm thử trong src/test/java/com/poly/sof309/ của dự án TEA POS (16 file Java gồm controllers/, ui/pages/, ui/tests/, ui/utils/, ui/listeners/):
1. Phát hiện code trùng lặp (duplication) ở Test Scripts và Page Objects.
2. Đánh giá chất lượng Locator: thay các XPath đơn giản bằng CSS Selector nhanh và gọn hơn, kiểm tra xử lý ký tự đặc biệt trong dynamic XPath.
3. Kiểm tra kỷ luật Selenium POM: 0 Thread.sleep(), 0 By locator rò rỉ trong ui/tests/, 100% Explicit Wait, an toàn ThreadLocal DriverManager và TestNG hooks.
4. Đề xuất refactor gọn nhất, không làm thay đổi hành vi mong đợi của kịch bản kiểm thử.
```

---

## 3. Kết quả Review & Đề xuất của AI (Raw Output)

AI rà soát toàn bộ 16 file kiểm thử và chỉ ra 5 điểm:

1. **Code trùng lặp trong `CrudTest.java`:** Đoạn 5 dòng đăng nhập Admin và khởi tạo `ProductPage` lặp lại nguyên vẹn ở cả 6 test method (`testAdminProductListDisplayed`, `testCreateProductWithoutSizeShowsSwalWarning`, `testCreateProductEmptyNameBlockedByHtml5Validation`, `testCreateProductSuccess`, `testEditProductSuccess`, `testDeleteProductHardDeleteSuccess`).
   * **Đề xuất:** Tách thành helper private `loginAsAdminAndInitProductPage()`.
2. **XPath động lặp 3 lần & thiếu escape nháy đơn trong `ProductPage.java`:** Biểu thức `//tbody[@id='productTableBody']//tr[contains(@class,'product-row') and @data-tensp='...']` lặp lại trong `rowByProductName`, `editBtnByProductName`, `deleteBtnByProductName`.
   * **Đề xuất:** Tách `productRowXpath(String productName)` kèm `escapeXpathLiteral(String value)` để dùng chung và phòng ngừa lỗi syntax XPath nếu tên đồ uống có dấu `'`.
3. **Nút Submit đang dùng XPath dù CSS Selector ngắn và nhanh hơn:**
   * `LoginPage.java`: `By.xpath("//form//button[@type='submit']")` $\rightarrow$ `By.cssSelector("form button[type='submit']")`.
   * `RegisterPage.java`: `By.xpath("//form[@id='registerForm']//button[@type='submit']")` $\rightarrow$ `By.cssSelector("#registerForm button[type='submit']")`.
   * `ProductPage.java`: `By.xpath("//form[@id='productForm']//button[@type='submit']")` $\rightarrow$ `By.cssSelector("#productForm button[type='submit']")`.
4. **Kiểm tra tuân thủ POM & Wait:**
   * Đã kiểm tra **0** lệnh `Thread.sleep()`, **0** `By.` bên trong `ui/tests/`, `isProductNotDisplayed` dùng `invisibilityOfElementLocated`, và `alwaysRun = true` trên mọi `@BeforeSuite`/`@BeforeMethod`/`@AfterMethod`.
5. **Đánh đổi thiết kế có chủ đích trong `BasePage.click(By)`:**
   * AI đề xuất bỏ `waitForClickable` vì đã gọi `waitForVisibility` trước khi `scrollIntoView`, nhưng sinh viên quyết định **giữ lại** `waitForClickable(locator)` trong `click()` để bảo vệ khỏi `StaleElementReferenceException` hoặc hiệu ứng transition sau khi trang vừa cuộn.

---

## 4. Chỉnh sửa của Sinh viên & Kết quả kiểm chứng sau Refactor

* **Các file đã refactor:**
  * [LoginPage.java](../../src/test/java/com/poly/sof309/ui/pages/LoginPage.java): tối ưu `btnLogin` sang CSS Selector.
  * [RegisterPage.java](../../src/test/java/com/poly/sof309/ui/pages/RegisterPage.java): tối ưu `btnRegister` sang CSS Selector.
  * [ProductPage.java](../../src/test/java/com/poly/sof309/ui/pages/ProductPage.java): tối ưu `btnSaveProduct` sang CSS Selector, thêm `escapeXpathLiteral()` + `productRowXpath()` dùng chung cho 3 dynamic locators.
  * [CrudTest.java](../../src/test/java/com/poly/sof309/ui/tests/CrudTest.java): gom 6 khối đăng nhập Admin lặp lại về `loginAsAdminAndInitProductPage()`.
* **Kết quả chạy lại kiểm chứng sau khi Refactor:**
  * Kiểm tra quét mã nguồn (`Select-String`): **0** lệnh `Thread.sleep()` trong toàn bộ `src/test/java/` và **0** locator `By.` rò rỉ trong `ui/tests/`.
  * Biên dịch toàn bộ 16 file test (`target 17`) và chạy `mvn test "-Dtest=*ControllerTest"`:
    ```text
    [INFO] Tests run: 105, Failures: 0, Errors: 0, Skipped: 0
    [INFO] BUILD SUCCESS (Total time: 7.011 s)
    ```
  * Chạy `mvn test "-Dgroups=smoke" "-Dheadless=true"` (khi Tomcat chưa bật): tự skip sạch qua `SkipException`, `Failures: 0, Errors: 0`, `BUILD SUCCESS (Total time: 4.521 s)`.
