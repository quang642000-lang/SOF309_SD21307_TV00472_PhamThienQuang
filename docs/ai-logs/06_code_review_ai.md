# NHẬT KÝ AI (TUẦN 6): REVIEW CODE & TỐI ƯU HÓA MÃ NGUỒN TEST
> **Môn học:** SOF309 - Kiểm thử nâng cao cùng AI (FPT Polytechnic)  
> **Sinh viên:** Phạm Thiện Quang | **MSSV:** TV00472 | **Lớp:** SD21307  
> **Đề tài:** Hệ thống bán hàng TEA POS & Click & Collect  
> **GVHD:** ThS. Trần Quang Bình  
> **Công cụ AI sử dụng:** Gemini / ChatGPT  
> **Thời gian:** Tuần 6 (07/12/2026)

---

## 1. Ngữ cảnh & Mục tiêu
Trước khi đóng gói dự án nộp bài ở Tuần 6, mình nhờ AI rà soát lại toàn bộ 16 file code kiểm thử trong `src/test/java/com/poly/sof309/` (`controllers/`, `ui/pages/`, `ui/tests/`, `ui/utils/`, `ui/listeners/`) để phát hiện đoạn code lặp, tối ưu bộ locator và kiểm tra tính gọn sạch của mã nguồn test.

---

## 2. Câu lệnh đã gửi cho AI (Prompt)

```text
Hãy giúp mình review toàn bộ 16 file test Java trong src/test/java/com/poly/sof309/ của dự án TEA POS:
1. Chỉ ra các đoạn code bị lặp lại trong Test Scripts và Page Objects.
2. Kiểm tra Locator: chỗ nào có thể chuyển từ XPath sang CSS Selector gọn và nhanh hơn, và kiểm tra lỗi chuỗi động khi tìm tên sản phẩm.
3. Rà soát kỷ luật POM: không còn Thread.sleep(), không có By locator trong ui/tests/, dùng Explicit Wait hợp lý.
4. Đề xuất phương án refactor gọn mà không làm sai lệch hành vi test cũ.
```

---

## 3. Kết quả Review của AI (Raw Output)

AI chỉ ra 4 vấn đề chính cần chỉnh:
1. **Lặp code đăng nhập Admin trong `CrudTest.java`:** Đoạn khởi tạo `LoginPage` -> mở trang `/login` -> `loginAsAdminAndWait` -> tạo `ProductPage` lặp lại ở cả 6 hàm test. Đề xuất gom thành helper `loginAsAdminAndInitProductPage()`.
2. **Lặp prefix XPath động trong `ProductPage.java`:** Đoạn `//tbody[@id='productTableBody']//tr[contains(@class,'product-row') and @data-tensp='...']` viết lại 3 lần ở `rowByProductName`, `editBtnByProductName`, `deleteBtnByProductName`, và chưa escape nếu tên sản phẩm chứa dấu nháy đơn `'`. Đề xuất tách `productRowXpath()` kết hợp `escapeXpathLiteral()`.
3. **Chuyển nút submit sang CSS Selector:**
   * `LoginPage.java`: `By.xpath("//form//button[@type='submit']")` -> `By.cssSelector("form button[type='submit']")`.
   * `RegisterPage.java`: `By.xpath("//form[@id='registerForm']//button[@type='submit']")` -> `By.cssSelector("#registerForm button[type='submit']")`.
   * `ProductPage.java`: `By.xpath("//form[@id='productForm']//button[@type='submit']")` -> `By.cssSelector("#productForm button[type='submit']")`.
4. **Đề xuất bỏ `waitForClickable` trong `BasePage.click()`:** AI cho rằng `waitForVisibility` trước khi `scrollIntoView` là đủ.

---

## 4. Chỉnh sửa của mình & Kết quả kiểm chứng sau Refactor

* **Phần mình chấp nhận sửa:**
  * Sửa [CrudTest.java](../../src/test/java/com/poly/sof309/ui/tests/CrudTest.java) dùng chung helper `loginAsAdminAndInitProductPage()`.
  * Sửa [ProductPage.java](../../src/test/java/com/poly/sof309/ui/pages/ProductPage.java) tách `escapeXpathLiteral()` + `productRowXpath()`, đồng thời chuyển `btnSaveProduct` sang CSS Selector.
  * Sửa [LoginPage.java](../../src/test/java/com/poly/sof309/ui/pages/LoginPage.java) và [RegisterPage.java](../../src/test/java/com/poly/sof309/ui/pages/RegisterPage.java) chuyển nút submit sang CSS Selector.
* **Phần mình giữ lại khác với AI:**
  * Mình vẫn **giữ nguyên** `waitForClickable(locator)` trong `BasePage.click()` sau `scrollIntoView`, vì khi trang vừa cuộn xong hoặc modal đang đóng mở, `waitForClickable` giúp tránh lỗi click hụt (`ElementClickInterceptedException`).
* **Kết quả kiểm tra sau Refactor:**
  * Quét toàn bộ `src/test/java/`: **0** lệnh `Thread.sleep()`, **0** `By.` trong `ui/tests/`.
  * Chạy `mvn test "-Dtest=*ControllerTest"`: **105/105 PASS** (`Failures: 0, Errors: 0`, `7.011 s`, `BUILD SUCCESS`).
  * Chạy `mvn test "-Dgroups=smoke" "-Dheadless=true"`: tự skip an toàn khi Tomcat chưa bật, `Failures: 0, Errors: 0` (`4.521 s`, `BUILD SUCCESS`).
