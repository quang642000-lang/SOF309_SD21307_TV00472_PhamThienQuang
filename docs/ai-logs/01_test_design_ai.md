# NHẬT KÝ AI (TUẦN 1): THIẾT KẾ TEST PLAN & TEST CASE BẰNG RAG
> **Môn học:** SOF309 - Kiểm thử nâng cao cùng AI (FPT Polytechnic)  
> **Sinh viên:** Phạm Thiện Quang | **MSSV:** TV00472 | **Lớp:** SD21307  
> **Đề tài:** Hệ thống bán hàng TEA POS & Click & Collect  
> **GVHD:** ThS. Trần Quang Bình  
> **Công cụ AI sử dụng:** Gemini / ChatGPT  
> **Thời gian:** Tuần 1 (08/11/2026)

---

## 1. Ngữ cảnh & Mục tiêu
Trong Tuần 1, mình nạp toàn bộ tài liệu đặc tả nghiệp vụ của hệ thống TEA POS (`docs/SPECIFICATIONS.md`) làm ngữ cảnh cho AI (theo cách RAG) để nhờ hỗ trợ:
1. Phân tích chuỗi **Error -> Defect -> Failure** cho tình huống thanh toán đơn 0 VNĐ.
2. Lập Kế hoạch kiểm thử (`TEST_PLAN.md`) gồm 5 mục tiêu chính, phân loại rõ **Verification** và **Validation**.
3. Lập bảng Test Case chi tiết (`TEST_CASES.md`) theo kỹ thuật Phân vùng tương đương (EP) và Phân tích giá trị biên (BVA).

---

## 2. Câu lệnh đã gửi cho AI (Prompt)

```text
Bạn là QA Lead kiểm thử phần mềm Java Web. Dưới đây là đặc tả nghiệp vụ tóm tắt dự án bán hàng TEA POS của mình (Java 17, Jakarta EE 10, SQL Server):
- Auth: Đăng nhập Admin/Thu ngân (băm Salted SHA-256), sai 5 lần liên tiếp khóa 5 phút (300 giây). Đăng ký khách hàng kiểm tra SĐT 10-11 số, email hợp lệ, mật khẩu >= 8 ký tự khớp xác nhận, tick đồng ý điều khoản.
- POS & Payment:
  + Giá món lưu theo từng size trong bảng SAN_PHAM_KICH_CO, tùy chọn đường/đá/topping.
  + Đổi điểm CRM: 1 điểm = 1.000 VNĐ, không trừ vượt tổng tiền hàng.
  + Thuế VAT 8% trên phần tiền sau giảm giá và trừ điểm.
  + Đơn 0 VNĐ: tổng phải trả <= 0 tự động chuyển tiền mặt/miễn phí (maPt = 1, trangThaiThanhToan = 1, trangThaiDon = 4), không sinh VietQR.
- Sản phẩm CRUD: Bắt buộc có tên, danh mục và ít nhất 1 size kèm giá; xóa rẽ nhánh Soft Delete (nếu đã có trong CHI_TIET_DON_HANG) vs Hard Delete.
- Click & Collect Portal: Bắt buộc chọn giờ hẹn lấy nước, chống đặt trùng đơn bằng checkoutToken UUID.

Dựa trên đặc tả trên, hãy giúp mình:
1. Phân tích Error -> Defect -> Failure với trường hợp áp voucher 100% về đơn 0 VNĐ.
2. Viết bảng Test Plan gồm 5 mục tiêu.
3. Tạo bảng Test Case gồm cả Positive và Negative theo EP và BVA.
```

---

## 3. Kết quả do AI trả về (Raw Output)

AI trả về đầy đủ 3 phần:
1. **Phân tích Error -> Defect -> Failure cho đơn 0 VNĐ:**
   * **Error:** Lập trình viên mặc định hóa đơn chuyển khoản luôn có giá trị lớn hơn 0đ nên đưa thẳng qua luồng tạo mã QR.
   * **Defect:** Thiếu điều kiện kiểm tra `if (recalculatedPayable <= 0 || tongPhaiTra <= 0)` trong `performCheckout()` để ép phương thức thanh toán về tiền mặt/miễn phí 0đ.
   * **Failure:** Khi khách dùng voucher 100% đưa đơn về 0đ và bấm thanh toán chuyển khoản, hệ thống gọi API VietQR với số tiền 0đ dẫn tới báo lỗi và không xuất được hóa đơn.
2. **Bảng Test Plan & Bộ Test Case:** AI sinh khung kế hoạch 5 mục tiêu (Auth, POS/VAT, CRUD sản phẩm, UI Selenium, CI/CD) và danh sách các ca Positive/Negative cơ bản.

---

## 4. Chỉnh sửa lại của mình & Lý do
Khi đối chiếu câu trả lời của AI với mã nguồn thực tế trong `src/main/`, mình sửa lại 4 điểm sau:
1. Ban đầu AI viết Test Case lấy cột `giaBan` trực tiếp trong bảng `SAN_PHAM`. Mình sửa lại đúng cấu trúc bảng thực tế là giá nằm trong `SAN_PHAM_KICH_CO`, nên ca kiểm thử `TC_PROD_02` kiểm tra danh sách kích cỡ rỗng (`selectedSizes.isEmpty()`).
2. Ở phần xóa sản phẩm, AI chỉ viết 1 ca xóa chung chung; mình tách rõ `TC_PROD_04` (Soft Delete khi đã bán trong `CHI_TIET_DON_HANG`) và `TC_PROD_05` (Hard Delete khi chưa từng có hóa đơn).
3. Bổ sung ca `TC_AUTH_05` kiểm tra khóa Brute-Force 300 giây sau 5 lần sai liên tiếp đúng theo `NhanVienServiceImpl`.
4. Ở phần Click & Collect, mình bổ sung đủ `TC_CART_01` đến `TC_CART_04` (giờ hẹn lấy, double checkout token, luồng Buy Now) rồi lưu toàn bộ vào `docs/TEST_PLAN.md` và `docs/TEST_CASES.md`.
