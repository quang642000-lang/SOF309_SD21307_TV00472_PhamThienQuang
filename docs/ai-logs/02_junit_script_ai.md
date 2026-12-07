# NHẬT KÝ AI (TUẦN 2): VIẾT UNIT TEST CONTROLLER VỚI JUNIT 5
> **Môn học:** SOF309 - Kiểm thử nâng cao cùng AI (FPT Polytechnic)  
> **Sinh viên:** Phạm Thiện Quang | **MSSV:** TV00472 | **Lớp:** SD21307  
> **Đề tài:** Hệ thống bán hàng TEA POS & Click & Collect  
> **GVHD:** ThS. Trần Quang Bình  
> **Công cụ AI sử dụng:** Gemini / ChatGPT  
> **Thời gian:** Tuần 2 (11/11/2026) — Cập nhật đồng bộ DB ngày 27/11/2026

---

## 1. Ngữ cảnh & Mục tiêu
Sang Tuần 2, mình cần chuyển toàn bộ kịch bản trong `docs/TEST_CASES.md` thành các class Unit Test JUnit 5 trong `src/test/java/com/poly/sof309/controllers/`, đáp ứng đủ:
1. `@ParameterizedTest` + `@CsvSource` để kiểm tra nhiều bộ dữ liệu biên.
2. `assertThrows()` để kiểm tra ngoại lệ khi vi phạm nghiệp vụ.
3. `@Timeout(value = 2, unit = TimeUnit.SECONDS)` để kiểm tra thời gian xử lý.
4. Chạy độc lập không phụ thuộc kết nối SQL Server bên ngoài để chạy được trên cả máy local và GitHub Actions.

---

## 2. Câu lệnh đã gửi cho AI (Prompt)

```text
Bạn là kỹ sư kiểm thử Java chuyên JUnit 5. Hãy giúp mình viết bộ Unit Test cho các phân hệ Controller của dự án TEA POS (Java 17) trong package com.poly.sof309.controllers:
1. AuthControllerTest.java: validation đăng nhập, đăng ký (SĐT 10-11 số, pass >= 8 ký tự), khóa Brute-Force 5 lần/300s, trùng SĐT/Email, băm Salted SHA-256.
2. BanHangPOSControllerTest.java: VAT 8%, tiền thừa, đơn 0đ không sinh QR, VietQR đơn > 0đ, tích điểm CRM.
3. VoucherControllerTest.java: chiết khấu tiền mặt vs % có trần giamToiDa và donToiThieu, đổi điểm CRM.
4. SanPhamControllerTest.java: validation form tạo món, bắt buộc có ít nhất 1 size, Soft Delete vs Hard Delete.
5. PortalCheckoutControllerTest.java: kiểm tra giờ hẹn lấy Click & Collect, chống double checkout bằng UUID token, luồng Buy Now giữ giỏ hàng DB.

Yêu cầu dùng @ParameterizedTest + @CsvSource, assertThrows(), @Timeout(2s) và không kết nối SQL Server trực tiếp trong Unit Test.
```

---

## 3. Kết quả do AI trả về (Raw Output)

AI sinh ra bộ khung JUnit 5 cho các class test trong `controllers/` với đầy đủ annotation `@ParameterizedTest`, `@CsvSource`, `@Test`, `@DisplayName`, `@Timeout`, `@BeforeEach` và các hàm mô phỏng nghiệp vụ trong bộ nhớ.

---

## 4. Chỉnh sửa lại của mình & Kết quả kiểm chứng

Sau khi ghép code vào dự án và đối chiếu kỹ với code thật trong `src/main/` cùng `schema.sql`, mình đã sửa lại các điểm sau:

1. **Sửa lỗi cú pháp & thông báo ngoại lệ:**
   * Trong `SanPhamControllerTest.java`, một dòng `@CsvSource` bị thiếu dấu ngoặc kép đóng gây lỗi biên dịch nên mình đã sửa lại.
   * Chuẩn hóa lại message ngoại lệ của test tạo sản phẩm thiếu size thành `"Sản phẩm mới bắt buộc phải cấu hình tối thiểu một kích cỡ và giá bán đi kèm!"` cho khớp đúng chuỗi trong `SanPhamController.java`.
2. **Xóa file mẫu thừa & bổ sung ca thiếu:**
   * Xóa `SampleControllerTest.java` (file mẫu ban đầu bị trùng mã `TC_AUTH_02`).
   * Bổ sung `TC_AUTH_09`, `TC_PAY_04`, `TC_VOUCHER_03` và đồng bộ dữ liệu test theo seed trong `schema.sql` (`admin`, `staff`, `DM00001`, `SP00001`, `HAPPYHOUR20`, `TEA_WELCOME10`).
3. **Đồng bộ thêm theo `schema.sql` và Service thật (cập nhật 27/11/2026):**
   * Sửa `TC_PAY_05` tính điểm theo `tong_phai_tra` sau VAT 8% (`DonHangServiceImpl.java:117`).
   * Trong `PortalCheckoutControllerTest`, gọi trực tiếp hàm thật `DonHangServiceImpl.getInstance().validateThoiGianHenLay(...)` (biên `>= 13` phút) thay vì tự viết lại hàm tính ngày giờ.
   * Bổ sung các test case ràng buộc `CHECK` (`DON_HANG >= 0`, `CHI_TIET_DON_HANG`, `CHUONG_TRINH_KHUYEN_MAI`, `KHACH_HANG.diem_tich_luy >= 0`) và `UNIQUE` (`SAN_PHAM.ten_sp`, `NHAN_VIEN`), nâng tổng số test lên **105/105 PASS**:
     ```text
     AuthControllerTest:           30/30 PASS
     BanHangPOSControllerTest:     26/26 PASS
     PortalCheckoutControllerTest: 13/13 PASS
     SanPhamControllerTest:        17/17 PASS
     VoucherControllerTest:        19/19 PASS
     ----------------------------------------
     Tổng cộng:                   105/105 PASS (0 Failure, 0 Error)
     ```
