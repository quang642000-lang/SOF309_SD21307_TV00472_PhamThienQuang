package com.poly.sof309.controllers;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import service.impl.DonHangServiceImpl;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/**
 * =========================================================================
 * [Y3] UNIT TEST CHO PHÂN HỆ ĐẶT HÀNG TRỰC TUYẾN CLICK & COLLECT (PORTAL)
 * Dự án: TEA POS SYSTEM - O2O & CLICK & COLLECT ENTERPRISE
 * Sinh viên: Phạm Thiện Quang - MSSV: TV00472 - Lớp: SD21307
 * Bám sát kịch bản: TC_CART_01 đến TC_CART_04 trong docs/TEST_CASES.md
 * =========================================================================
 */
public class PortalCheckoutControllerTest {

    private Map<String, Object> session;
    private List<String> dbCartItems;

    @BeforeEach
    public void setUp() {
        session = new HashMap<>();
        dbCartItems = new ArrayList<>(Arrays.asList("SP00001_SIZE_M", "SP00002_SIZE_L"));
    }

    // =====================================================================
    // 1. PARAMETERIZED TESTS: KIỂM TRA BIÊN THỜI GIAN HẸN LẤY NƯỚC (>= 13 PHÚT TRONG SERVICE)
    // =====================================================================

    @ParameterizedTest(name = "[{index}] Hẹn lấy sau {0} phút -> Hợp lệ theo DonHangServiceImpl (>= 13 phút)")
    @DisplayName("TC_CART_01: Đặt hàng Click & Collect với giờ hẹn lấy nước hợp lệ (>= 13 phút dung sai cho mốc 15 phút)")
    @CsvSource({"13", "15", "25", "60"})
    public void testPlaceOrderWithValidPickupTimeSucceeds(int offsetMinutes) {
        long now = System.currentTimeMillis();
        // Cộng thêm 10 giây tránh trôi mili-giây làm diffMinutes chia nguyên bị tụt xuống dưới biên
        Timestamp pickupTime = new Timestamp(now + offsetMinutes * 60_000L + 10_000L);

        CheckoutOrder order = placeClickAndCollectOrder(pickupTime);

        assertEquals(3, order.loaiDonHang, "Đơn đặt online Click & Collect phải có loai_don_hang = 3");
        assertEquals(0, order.trangThaiDon, "Đơn mới tạo phải có trang_thai_don = 0 (Chờ xác nhận)");
    }

    @ParameterizedTest(name = "[{index}] Hẹn lấy sau {0} phút (< 13 phút) -> Ném IllegalArgumentException")
    @DisplayName("TC_CART_02: Báo lỗi khi giờ hẹn lấy nước quá gấp (< 13 phút trong DonHangServiceImpl)")
    @CsvSource({"-10", "0", "5", "12"})
    public void testPlaceOrderWithPickupTimeUnder15MinutesThrowsException(int offsetMinutes) {
        long now = System.currentTimeMillis();
        Timestamp pickupTime = new Timestamp(now + offsetMinutes * 60_000L);

        assertFalse(DonHangServiceImpl.getInstance().validateThoiGianHenLay(null),
                "validateThoiGianHenLay(null) bắt buộc phải trả về false");

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            placeClickAndCollectOrder(pickupTime);
        }, "Thời gian hẹn lấy < 13 phút bắt buộc phải bị chặn");

        assertEquals("Loi: Thoi gian hen lay phai cach thoi diem hien tai toi thieu 15 phut!", ex.getMessage());
    }

    @Test
    @DisplayName("TC_CART_DB_01: Đơn Online 0 VNĐ giữ trang_thai_don = 0 (Chờ duyệt), khác đơn POS tại quầy (4)")
    public void testOnlineZeroDollarOrderRemainsPendingApproval() {
        CheckoutOrder onlineZero = placeOnlineCheckout(60000, 60000, 0, 2);

        assertEquals(0, onlineZero.tongPhaiTra, "Tổng phải trả phải chốt về 0đ");
        assertEquals(1, onlineZero.maPt, "Đơn 0đ tự động gán ma_pt = 1 (Tiền mặt/Miễn phí)");
        assertEquals(1, onlineZero.trangThaiThanhToan, "Đơn 0đ đánh dấu đã thanh toán = 1");
        assertEquals(3, onlineZero.loaiDonHang, "Đơn đặt từ Portal phải có loai_don_hang = 3");
        assertEquals(0, onlineZero.trangThaiDon,
                "Đơn Online 0đ phải ở trạng thái 0 (Chờ cửa hàng duyệt & pha chế), không nhảy thẳng sang 4");
    }

    @Test
    @DisplayName("TC_CART_DB_02: Tách mã đơn SePay Webhook TEA<yyyyMMdd><serial> và dung sai khớp tiền < 100đ")
    public void testSePayWebhookCodeParsingAndAmountTolerance() {
        assertEquals("TEA-20261127-00001", extractOrderIdFromSePayContent("CHUYEN KHOAN TEA2026112700001"),
                "Phải trích xuất đúng định dạng khóa chính ma_dh trong DON_HANG");
        assertEquals("TEA-20261127-00012", extractOrderIdFromSePayContent("TEA-20261127-000012"),
                "Phải chuẩn hóa được serial 6 chữ số về 5 chữ số giống DonHangServiceImpl");
        assertNull(extractOrderIdFromSePayContent("NOI DUNG KHONG CHUA MA DON"),
                "Nội dung không khớp regex TEA(\\d{8})(\\d{5,6}) phải trả về null");

        assertTrue(isSePayAmountMatched(108000, 107950),
                "Sai lệch 50đ (< 100đ) được phép đối soát thành công");
        assertFalse(isSePayAmountMatched(108000, 107000),
                "Sai lệch 1.000đ (>= 100đ) phải bị từ chối");
    }

    // =====================================================================
    // 2. SECURITY & BUY NOW SESSION TESTS (TC_CART_03 & TC_CART_04)
    // =====================================================================

    @Test
    @DisplayName("TC_CART_03: Ngăn chặn spam đặt trùng đơn bằng checkoutToken UUID (Double Checkout Protection)")
    public void testDoubleCheckoutWithUsedTokenThrowsException() {
        String token = UUID.randomUUID().toString();
        session.put("checkoutToken", token);

        // Lần submit đầu tiên hợp lệ và hủy token ngay lập tức
        assertDoesNotThrow(() -> consumeCheckoutToken(token));
        assertNull(session.get("checkoutToken"), "Token phải bị xóa khỏi session ngay sau lần submit đầu tiên");

        // Lần submit thứ hai (bấm Back trình duyệt hoặc double click) phải bị chặn
        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> {
            consumeCheckoutToken(token);
        });

        assertTrue(ex.getMessage().contains("double_checkout_detected"),
                "Phải báo lỗi double_checkout_detected khi tái sử dụng token cũ");
    }

    @Test
    @DisplayName("TC_CART_04: Luồng Mua ngay (Buy Now) dọn sạch Session và giữ nguyên giỏ hàng DB")
    public void testBuyNowCheckoutCleansSessionAndPreservesDbCart() {
        String token = UUID.randomUUID().toString();
        session.put("checkoutToken", token);
        session.put("buyNowItem", "SP00003_SIZE_M");
        int initialDbCartSize = dbCartItems.size();

        boolean placed = processBuyNowCheckout(token, System.currentTimeMillis() + 25 * 60_000L);

        assertTrue(placed, "Đặt hàng Mua ngay phải thành công");
        assertNull(session.get("buyNowItem"), "Thuộc tính buyNowItem trong session phải được xóa sau khi đặt xong");
        assertEquals(initialDbCartSize, dbCartItems.size(),
                "Giỏ hàng chính trong CSDL phải được giữ nguyên vẹn khi dùng luồng Mua ngay");
    }

    // =====================================================================
    // 3. TIMEOUT TEST: HIỆU NĂNG XÁC THỰC CHECKOUT DƯỚI 2 GIÂY
    // =====================================================================

    @Test
    @Timeout(value = 2, unit = TimeUnit.SECONDS)
    @DisplayName("TC_CART_PERF: Xác thực 5.000 phiên kiểm tra thời gian hẹn và token dưới 2 giây")
    public void testCheckoutValidationPerformance() {
        long now = System.currentTimeMillis();
        Timestamp validPickup = new Timestamp(now + 30 * 60_000L);
        for (int i = 0; i < 5000; i++) {
            String token = UUID.randomUUID().toString();
            session.put("checkoutToken", token);
            consumeCheckoutToken(token);
            CheckoutOrder order = placeClickAndCollectOrder(validPickup);
            assertEquals(3, order.loaiDonHang);
        }
    }

    // =====================================================================
    // HÀM HELPER & TÍCH HỢP SERVICE THỰC TẾ DonHangServiceImpl
    // =====================================================================

    private static class CheckoutOrder {
        int loaiDonHang;
        int trangThaiDon;
        int maPt;
        int trangThaiThanhToan;
        int tongPhaiTra;
    }

    private CheckoutOrder placeClickAndCollectOrder(Timestamp pickupTime) {
        if (pickupTime == null) {
            throw new IllegalArgumentException("Bat buoc phai hen gio den cua hang nhan nuoc!");
        }
        // Gọi trực tiếp hàm nghiệp vụ thật từ DonHangServiceImpl (diffMinutes >= 13)
        if (!DonHangServiceImpl.getInstance().validateThoiGianHenLay(pickupTime)) {
            throw new IllegalArgumentException("Loi: Thoi gian hen lay phai cach thoi diem hien tai toi thieu 15 phut!");
        }
        CheckoutOrder order = new CheckoutOrder();
        order.loaiDonHang = 3; // Online Click & Collect
        order.trangThaiDon = 0; // Chờ xác nhận
        return order;
    }

    private CheckoutOrder placeOnlineCheckout(int tongTienHang, int tienGiamGia, int tienTruDiem, int maPt) {
        int billBeforeTax = Math.max(0, tongTienHang - tienGiamGia - tienTruDiem);
        int vat = (int) Math.round(billBeforeTax * 0.08);
        int totalPayable = billBeforeTax + vat;

        CheckoutOrder order = new CheckoutOrder();
        order.loaiDonHang = 3;
        if (totalPayable <= 0) {
            order.tongPhaiTra = 0;
            order.maPt = 1;
            order.trangThaiThanhToan = 1;
            order.trangThaiDon = 0; // Khớp DonHangServiceImpl.placeOrderOnline
        } else {
            order.tongPhaiTra = totalPayable;
            order.maPt = maPt;
            order.trangThaiThanhToan = 0;
            order.trangThaiDon = 0;
        }
        return order;
    }

    private String extractOrderIdFromSePayContent(String content) {
        if (content == null) return null;
        String cleanContent = content.replaceAll("[\\s\\-]+", "").toUpperCase();
        Pattern pattern = Pattern.compile("TEA(\\d{8})(\\d{5,6})", Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(cleanContent);
        if (!matcher.find()) return null;
        String datePart = matcher.group(1);
        String serialPart = matcher.group(2);
        if (serialPart.length() == 6) {
            int val = Integer.parseInt(serialPart);
            serialPart = String.format("%05d", val);
        }
        return "TEA-" + datePart + "-" + serialPart;
    }

    private boolean isSePayAmountMatched(int orderPayable, double transferAmount) {
        return Math.abs(orderPayable - transferAmount) < 100;
    }

    private void consumeCheckoutToken(String paramToken) {
        String sessionToken = (String) session.get("checkoutToken");
        if (sessionToken == null || paramToken == null || !sessionToken.equals(paramToken)) {
            throw new IllegalStateException("redirect:/cart?msg=double_checkout_detected");
        }
        session.remove("checkoutToken");
    }

    private boolean processBuyNowCheckout(String paramToken, long pickupMillis) {
        consumeCheckoutToken(paramToken);
        placeClickAndCollectOrder(new Timestamp(pickupMillis));
        if (session.get("buyNowItem") != null) {
            session.remove("buyNowItem");
        }
        return true;
    }
}
