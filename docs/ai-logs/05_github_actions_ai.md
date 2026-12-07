# NHẬT KÝ AI (TUẦN 5): CẤU HÌNH CI/CD VỚI GITHUB ACTIONS
> **Môn học:** SOF309 - Kiểm thử nâng cao cùng AI (FPT Polytechnic)  
> **Sinh viên:** Phạm Thiện Quang | **MSSV:** TV00472 | **Lớp:** SD21307  
> **Đề tài:** Hệ thống bán hàng TEA POS & Click & Collect  
> **GVHD:** ThS. Trần Quang Bình  
> **Công cụ AI sử dụng:** Gemini / ChatGPT  
> **Thời gian:** Tuần 5 (06/12/2026)

---

## 1. Ngữ cảnh & Mục tiêu
Ở Tuần 5 (Y5), mình cần cấu hình pipeline GitHub Actions (`.github/workflows/test.yml`) và `DriverManager.java` để mỗi lần `push` hoặc tạo `pull_request` lên nhánh `main`/`master`:
1. Hệ thống tự build và chạy đủ bộ **Unit Test Controller (JUnit 5 — 105 test)** trên runner `ubuntu-latest` + JDK 17.
2. Chạy nhóm **`smoke` (TestNG)** với chế độ Chrome Headless (`--headless=new`, `--no-sandbox`, `--disable-dev-shm-usage`, `--disable-gpu`), đồng thời bỏ qua an toàn qua `SkipException` khi không có Tomcat/SQL Server trên máy chủ CI.
3. Đóng gói báo cáo Surefire (`target/surefire-reports/`) và thư mục ảnh chụp lỗi (`screenshots/`) vào Artifact tên `test-execution-results`.

---

## 2. Câu lệnh đã gửi cho AI (Prompt)

```text
Dự án Maven của mình (Java 17) dùng JUnit 5 (**/controllers/*Test.java) và TestNG (testng.xml) trong maven-surefire-plugin.
DriverManager dùng ThreadLocal quản lý ChromeDriver, còn BaseUiTest tự ném SkipException khi máy chủ Tomcat chưa chạy.

Hãy giúp mình cấu hình Tuần 5:
1. Sửa DriverManager.java để tự bật Chrome Headless (--headless=new, --no-sandbox, --disable-dev-shm-usage, --disable-gpu) khi có biến môi trường CI hoặc -Dheadless=true.
2. Viết file .github/workflows/test.yml chạy trên ubuntu-latest + JDK 17 Temurin:
   - Bước 1 chạy Unit Test: mvn clean test -Dtest=*ControllerTest
   - Bước 2 chạy Smoke Test: mvn test -Dgroups=smoke -Dheadless=true
   - Bước 3 upload target/surefire-reports/ và screenshots/ thành Artifact tên test-execution-results (if: always()).
```

---

## 3. Kết quả do AI trả về (Raw Output)

AI đưa ra cấu hình gồm 2 phần:
1. **`DriverManager.java`:** kiểm tra `System.getenv("CI")` (khác rỗng và khác `"false"`) hoặc `-Dheadless=true` để thêm nhóm cờ chạy headless ổn định trên Linux kèm kích thước cửa sổ `1920x1080`.
2. **`.github/workflows/test.yml`:** workflow tên `CI Automation Test Suite`, chạy 2 lệnh Maven tách biệt và xuất Artifact `test-execution-results` bằng `actions/upload-artifact@v4`.

---

## 4. Chỉnh sửa của mình & Kết quả chạy thực tế

* **Điểm mình tự kiểm soát thêm:**
  * Ở bước thứ 2 trong `test.yml`, mình dùng `mvn test` chứ **không** dùng `mvn clean test` để giữ lại toàn bộ file báo cáo XML của 105 Unit Test vừa chạy ở bước 1 trước khi upload Artifact.
  * Giữ file `application.properties` chứa cấu hình DB máy cá nhân ở local (chỉ dùng bản đã xóa thông tin nhạy cảm trên Git) để không lộ mật khẩu.
* **Kết quả chạy kiểm chứng ở local & trên GitHub Actions:**
  1. Local (`mvn test "-Dtest=*ControllerTest"`): **105/105 PASS** (`7.808 s`, `BUILD SUCCESS`).
  2. Local mô phỏng `CI=true` (offline): TestNG nhóm `smoke` skip an toàn qua `SkipException`, `Failures: 0, Errors: 0`, `BUILD SUCCESS` (`4.244 s`).
  3. Trên GitHub Actions thật (`https://github.com/quang642000-lang/SOF309_SD21307_TV00472_PhamThienQuang/actions/runs/47770645043`): job `test` báo **Success** màu xanh, xuất thành công Artifact **`test-execution-results`**.
