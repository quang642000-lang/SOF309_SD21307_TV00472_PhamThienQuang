# MINH CHỨNG SỬ DỤNG AI: TỰ ĐỘNG HÓA CI/CD VỚI GITHUB ACTIONS (TUẦN 5)
> **Môn học:** SOF309 - Kiểm thử nâng cao cùng AI (FPT Polytechnic)  
> **Sinh viên thực hiện:** Phạm Thiện Quang | **MSSV:** TV00472 | **Lớp:** SD21307  
> **Dự án:** TEA POS SYSTEM - O2O & CLICK & COLLECT ENTERPRISE  
> **Giảng viên hướng dẫn:** ThS. Trần Quang Bình  
> **Công cụ AI:** Gemini / Antigravity AI  
> **Thời gian thực hiện:** Tuần 5 (06/12/2026)

---

## 1. Ngữ cảnh & Mục tiêu (Context & Goal)
* **Ngữ cảnh:** Bước sang Tuần 5 (Y5), dự án cần nâng cấp pipeline tự động hóa CI/CD trên **GitHub Actions** (`.github/workflows/test.yml`) và lớp cấu hình trình duyệt (`DriverManager.java`) để mỗi lần `push` hoặc `pull_request` lên nhánh `main`/`master`:
  1. Tự động biên dịch và chạy toàn bộ bộ **Unit Test Controller (JUnit 5 — 105 test)** trong môi trường `ubuntu-latest` + JDK 17.
  2. Tự động kích hoạt nhóm **`smoke` (TestNG)** với chế độ **Chrome Headless** (`--headless=new`, `--no-sandbox`, `--disable-dev-shm-usage`, `--disable-gpu`) khi biến môi trường `CI` được bật, và bỏ qua an toàn qua `SkipException` nếu máy chủ Tomcat/SQL Server không tồn tại trên runner CI để không làm fail build sai.
  3. Đóng gói cả báo cáo kết quả kiểm thử (`target/surefire-reports/`) lẫn thư mục ảnh chụp màn hình lỗi (`screenshots/`) thành Artifact tên `test-execution-results`.

---

## 2. Câu lệnh đã gửi cho AI (Prompt)

```text
Bạn là DevOps & QA Automation Engineer cho dự án Java 17 Maven WAR (JUnit 5 + TestNG 7.10.2 + Selenium 4.20.0).
Hiện tại pom.xml của tôi có 2 execution trong maven-surefire-plugin:
- default-test: chạy **/controllers/*Test.java (JUnit 5)
- testng-ui-tests: chạy testng.xml (TestNG Selenium UI)
DriverManager.java quản lý ChromeDriver qua ThreadLocal, và BaseUiTest tự ném SkipException nếu máy chủ Tomcat local không chạy.

Hãy giúp tôi hoàn thiện Tuần 5 (Y5):
1. Tinh chỉnh DriverManager.java nhận diện chính xác môi trường CI (biến môi trường CI hoặc -Dheadless=true) với các cờ --headless=new, --no-sandbox, --disable-dev-shm-usage, --disable-gpu.
2. Viết lại file .github/workflows/test.yml chạy trên ubuntu-latest + Temurin JDK 17 + Maven cache:
   - Chạy bộ Unit Test Controller (mvn clean test -Dtest=*ControllerTest).
   - Chạy bộ Smoke Test TestNG chế độ headless (mvn test -Dgroups=smoke -Dheadless=true).
   - Upload đồng thời target/surefire-reports/ và screenshots/ lên Artifact tên test-execution-results với điều kiện if: always().
```

---

## 3. Kết quả do AI sinh ra (Raw Output)

AI đề xuất 2 phần cập nhật chính:
1. **`DriverManager.java`:** Chuẩn hóa kiểm tra `System.getenv("CI")` (bất kỳ giá trị khác rỗng và khác `"false"`) hoặc `-Dheadless=true` để tự động bật Chrome Headless đầy đủ cờ an toàn cho Linux container (`--headless=new`, `--no-sandbox`, `--disable-dev-shm-usage`, `--disable-gpu`) cùng `--window-size=1920,1080`.
2. **`.github/workflows/test.yml` (`CI Automation Test Suite`):**
   * Kích hoạt trên `push`, `pull_request` (nhánh `main`, `master`) và `workflow_dispatch`.
   * Dùng `actions/checkout@v4` và `actions/setup-java@v4` (`java-version: '17'`, `distribution: 'temurin'`, `cache: maven`).
   * Tách bước `mvn clean test -Dtest=*ControllerTest` và `mvn test -Dgroups=smoke -Dheadless=true` (bước sau không dùng `clean` để không xóa mất báo cáo XML/TXT của 105 Unit Test vừa sinh ở bước 1).
   * Dùng `actions/upload-artifact@v4` (`if: always()`) xuất `target/surefire-reports/` và `screenshots/` thành `test-execution-results`.

---

## 4. Chỉnh sửa của Sinh viên & Nghiệm thu thực tế

* **Kiểm tra tách biệt môi trường CI vs Local:**
  * Đảm bảo `application.properties` chứa thông tin SQL Server thật của máy cá nhân không bị commit; bộ 105 Unit Test trong `controllers/` chạy độc lập không cần SQL Server.
  * Không dùng `mvn clean` ở bước thứ hai của `.github/workflows/test.yml` để giữ nguyên toàn bộ file kết quả Surefire từ cả JUnit 5 lẫn TestNG khi đóng gói Artifact `test-execution-results`.
* **Kết quả chạy kiểm chứng thực tế trên máy local (trước khi push lên GitHub Actions):**
  1. Lệnh Unit Test (`mvn test "-Dtest=*ControllerTest"`):
     ```text
     [INFO] Tests run: 105, Failures: 0, Errors: 0, Skipped: 0
     [INFO] BUILD SUCCESS (Total time: 7.808 s)
     ```
  2. Lệnh Smoke Test chế độ Headless (`mvn test "-Dgroups=smoke" "-Dheadless=true"` khi server chưa bật):
     ```text
     [TestNG SKIP] testCustomerPortalLoginSuccessUI / testStaffLoginDataDriven / testAdminProductListDisplayed / testPortalMenuSearchWorksEndToEnd
     [INFO] BUILD SUCCESS (Total time: 4.406 s)
     ```
  3. Mô phỏng biến môi trường `CI=true` (như GitHub Actions runner `ubuntu-latest`): toàn bộ TestNG Smoke group tự bỏ qua an toàn qua `SkipException` (`Failures: 0, Errors: 0`, `BUILD SUCCESS` trong `4.244 s`), đồng thời thư mục `target/surefire-reports/` lưu đủ báo cáo XML của cả JUnit 5 lẫn TestNG và `screenshots/` chứa ảnh minh chứng lỗi để đóng gói thành Artifact `test-execution-results`.
