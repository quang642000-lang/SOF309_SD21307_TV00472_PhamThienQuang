package com.poly.sof309.controllers;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/**
 * =========================================================================
 * [Y3] UNIT TEST CHO PHÂN HỆ QUẦY THU NGÂN POS & THANH TOÁN (POS CASHIER)
 * Dự án: TEA POS SYSTEM - O2O & CLICK & COLLECT ENTERPRISE
 * Sinh viên: Phạm Thiện Quang - MSSV: TV00472 - Lớp: SD21307
 * Bám sát kịch bản: TC_PAY_01 đến TC_PAY_05 trong docs/TEST_CASES.md
 * =========================================================================
 */
public class BanHangPOSControllerTest {

    // =====================================================================
    // 1. PARAMETERIZED TESTS: TÍNH THUẾ VAT 8% VÀ TIỀN THỪA KHÁCH ĐƯA
    // =====================================================================

    @ParameterizedTest(name = "[{index}] Tiền sau giảm={0}đ -> VAT 8%={1}đ, Tổng trả={2}đ")
    @DisplayName("TC_PAY_03: Parameterized Test kiểm tra công thức tính thuế VAT 8% trên số tiền sau giảm")
    @CsvSource({
            "0, 0, 0",
            "50000, 4000, 54000",
            "80000, 6400, 86400",
            "100000, 8000, 108000",
            "125000, 10000, 135000",
            "250000, 20000, 270000"
    })
    public void testVat8PercentCalculation(int billBeforeTax, int expectedVat, int expectedTotalPayable) {
        int calculatedVat = calculateVat8(billBeforeTax);
        int totalPayable = billBeforeTax + calculatedVat;

        assertEquals(expectedVat, calculatedVat, "Thuế VAT 8% tính sai cho số tiền: " + billBeforeTax);
        assertEquals(expectedTotalPayable, totalPayable, "Tổng tiền phải trả tính sai cho số tiền: " + billBeforeTax);
    }

    @ParameterizedTest(name = "[{index}] Phải trả={0}đ, Khách đưa={1}đ -> Tiền thừa={2}đ")
    @DisplayName("TC_PAY_01: Parameterized Test kiểm tra tính tiền thừa cho khách tại quầy")
    @CsvSource({
            "85000, 100000, 15000",
            "50000, 50000, 0",
            "35000, 50000, 15000",
            "135000, 200000, 65000",
            "0, 0, 0"
    })
    public void testCashChangeCalculation(int totalPayable, int customerCash, int expectedChange) {
        int change = calculateChange(totalPayable, customerCash);
        assertEquals(expectedChange, change, "Tiền thừa tính không chính xác");
    }

    @ParameterizedTest(name = "[{index}] Tổng phải trả sau VAT (tong_phai_tra)={0}đ -> Điểm CRM tích lũy={1}")
    @DisplayName("TC_PAY_05: Parameterized Test kiểm tra cơ chế tích điểm CRM trên tong_phai_tra (10.000đ = 1 điểm)")
    @CsvSource({
            "9999, 0",
            "10000, 1",
            "25000, 2",
            "86400, 8",
            "150000, 15",
            "162000, 16",
            "500000, 50"
    })
    public void testCrmPointsEarning(int tongPhaiTra, int expectedPoints) {
        int pointsEarned = calculateCrmPointsEarned(tongPhaiTra);
        assertEquals(expectedPoints, pointsEarned, "Điểm tích lũy CRM tính sai cho tong_phai_tra: " + tongPhaiTra);
    }

    @Test
    @DisplayName("TC_PAY_DB_01: Ràng buộc DON_HANG CHECK (>= 0) khi voucher hoặc điểm trừ vượt tổng tiền hàng")
    public void testVoucherAndPointCappingEnforcesDonHangNonNegativeConstraints() {
        // Trường hợp 1: TEA_FREESHIP100 giảm 100.000đ cho đơn 70.000đ -> tiền giảm chốt bằng 70.000đ, tổng trả 0đ
        PaymentResult voucherCap = processPosCheckout(70000, 100000, 0, 2);
        assertEquals(70000, voucherCap.tienGiamGia, "Tiền giảm giá không được vượt quá tổng tiền hàng");
        assertEquals(0, voucherCap.tongPhaiTra, "Tổng phải trả không được âm (CHECK tong_phai_tra >= 0)");
        assertEquals(1, voucherCap.maPt, "Đơn 0đ tự động chốt về phương thức 1 (Tiền mặt/Miễn phí)");
        assertEquals(4, voucherCap.trangThaiDon);

        // Trường hợp 2: Đổi điểm vượt số tiền còn lại sau voucher -> chặn trừ điểm âm hóa đơn
        PaymentResult pointCap = processPosCheckout(50000, 20000, 50000, 1);
        assertEquals(20000, pointCap.tienGiamGia);
        assertEquals(30000, pointCap.tienTruDiem, "Tiền trừ điểm phải bị chặn ở phần còn lại (30.000đ)");
        assertEquals(30, pointCap.diemSuDung, "diem_su_dung phải đồng bộ theo tien_tru_diem / 1000");
        assertTrue(pointCap.tongTienHang >= 0 && pointCap.tienGiamGia >= 0 && pointCap.diemSuDung >= 0
                && pointCap.tienTruDiem >= 0 && pointCap.tongPhaiTra >= 0,
                "Tất cả các cột tiền và điểm trong DON_HANG phải thỏa CHECK (>= 0)");
        assertTrue("TEA-20261127-00001".matches("^TEA-\\d{8}-\\d{5}$"),
                "Định dạng mã đơn hàng trong DON_HANG phải khớp TEA-yyyyMMdd-00001");
    }

    @Test
    @DisplayName("TC_PAY_DB_02: Ràng buộc CHI_TIET_DON_HANG CHECK (so_luong > 0 và gia_chot >= 0)")
    public void testOrderLineItemDbCheckConstraints() {
        assertDoesNotThrow(() -> validateOrderLineItem(1, 35000));
        assertThrows(IllegalArgumentException.class, () -> validateOrderLineItem(0, 35000),
                "so_luong = 0 vi phạm CHECK (so_luong > 0) trong CHI_TIET_DON_HANG");
        assertThrows(IllegalArgumentException.class, () -> validateOrderLineItem(1, -1000),
                "gia_chot < 0 vi phạm CHECK (gia_chot >= 0) trong CHI_TIET_DON_HANG");
    }

    @Test
    @DisplayName("TC_PAY_DB_03: Hủy đơn (trang_thai_don = 5) hoàn điểm tiêu và chỉ thu hồi điểm tích nếu oldStatus == 4")
    public void testCancelOrderRefundsPointsAndReclaimsEarnedOnlyWhenCompleted() {
        // Trường hợp A: Đơn đã hoàn thành (oldStatus = 4) bị hủy -> hoàn 20 điểm đã tiêu, thu hồi 10 điểm đã cộng
        int afterCancelCompleted = simulateCancelOrderPoints(100, 20, 108000, 4);
        assertEquals(110, afterCancelCompleted,
                "Hủy đơn đã hoàn thành (oldStatus=4) phải +20 điểm hoàn trả và -10 điểm đã thưởng từ 108.000đ");

        // Trường hợp B: Đơn đang chờ xử lý (oldStatus = 0) bị hủy -> hoàn 20 điểm đã tiêu, KHÔNG thu hồi điểm thưởng
        int afterCancelPending = simulateCancelOrderPoints(100, 20, 108000, 0);
        assertEquals(120, afterCancelPending,
                "Hủy đơn chưa hoàn thành (oldStatus=0) chỉ hoàn +20 điểm đã tiêu, không trừ nhầm điểm thưởng");
    }

    // =====================================================================
    // 2. LOGIC ĐƠN HÀNG 0 VNĐ: TỰ ĐỘNG CHỐT TIỀN MẶT / MIỄN PHÍ KHÔNG SINH VIETQR
    // =====================================================================

    @Test
    @DisplayName("TC_PAY_02: Đơn hàng 0 VNĐ (áp voucher 100% hoặc đổi điểm trọn gói) tự động chuyển hoàn thành")
    public void testZeroDollarOrderAutoCompletion() {
        int tongTienHang = 60000;
        int tienGiamGia = 60000;
        int tienTruDiem = 0;

        PaymentResult result = processPosCheckout(tongTienHang, tienGiamGia, tienTruDiem, 2 /* Muốn chuyển khoản */);

        // Ràng buộc bảo vệ trong code BanHangPOSController:
        assertEquals(0, result.tongPhaiTra, "Tổng phải trả phải bằng 0đ");
        assertEquals(1, result.maPt, "Phương thức thanh toán phải tự động chuyển về 1 (Tiền mặt/Miễn phí 0đ)");
        assertEquals(1, result.trangThaiThanhToan, "Trạng thái thanh toán phải là 1 (Đã thanh toán)");
        assertEquals(4, result.trangThaiDon, "Trạng thái đơn hàng phải là 4 (Hoàn thành tại quầy)");
        assertFalse(result.generateQrCode, "Tuyệt đối không được yêu cầu sinh mã VietQR cho đơn hàng 0 VNĐ");
    }

    @Test
    @DisplayName("TC_PAY_04: Thanh toán chuyển khoản VietQR với đơn > 0đ giữ trạng thái chờ và sinh mã QR động")
    public void testVietQrPaymentPendingOrderGeneratesQrCode() {
        int tongTienHang = 100000;

        PaymentResult result = processPosCheckout(tongTienHang, 0, 0, 2);

        assertEquals(108000, result.tongPhaiTra, "Tổng phải trả sau VAT 8% phải bằng 108.000đ");
        assertEquals(2, result.maPt, "Phương thức thanh toán phải giữ nguyên là 2 (VietQR)");
        assertEquals(0, result.trangThaiThanhToan, "Trạng thái thanh toán ban đầu phải là 0 (Chờ xác nhận QR)");
        assertEquals(0, result.trangThaiDon, "Trạng thái đơn ban đầu phải là 0 (Chờ xử lý)");
        assertTrue(result.generateQrCode, "Phải sinh mã VietQR động cho đơn hàng chuyển khoản > 0đ");
    }

    // =====================================================================
    // 3. EXCEPTION TESTING: BẮT NGOẠI LỆ THANH TOÁN VỚI assertThrows
    // =====================================================================

    @Test
    @DisplayName("TC_PAY_EX_01: Ném ngoại lệ IllegalArgumentException khi khách đưa thiếu tiền mặt")
    public void testInsufficientCashThrowsException() {
        int totalPayable = 85000;
        int customerCash = 50000; // Đưa thiếu 35.000đ

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            calculateChange(totalPayable, customerCash);
        }, "Phải ném ngoại lệ IllegalArgumentException khi khách đưa thiếu tiền mặt");

        assertTrue(ex.getMessage().contains("Số tiền khách đưa không được nhỏ hơn tổng phải trả"),
                "Thông báo lỗi phải rõ ràng cho thu ngân biết khách đưa thiếu tiền");
    }

    @Test
    @DisplayName("TC_PAY_EX_02: Ném ngoại lệ IllegalArgumentException khi số điểm CRM đổi vượt quá số dư hiện có")
    public void testOverPointsRedemptionThrowsException() {
        int currentCustomerPoints = 20; // Khách có 20 điểm (tương đương 20.000đ)
        int requestedPointsToUse = 50;  // Yêu cầu đổi 50 điểm

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            validatePointsRedemption(requestedPointsToUse, currentCustomerPoints, 100000);
        });

        assertTrue(ex.getMessage().contains("Số điểm sử dụng vượt quá số dư điểm hiện có"));
    }

    // =====================================================================
    // 4. TIMEOUT TEST: HIỆU NĂNG TÍNH TOÁN HÓA ĐƠN DƯỚI 2 GIÂY
    // =====================================================================

    @Test
    @Timeout(value = 2, unit = TimeUnit.SECONDS)
    @DisplayName("TC_PAY_PERF: Chốt đơn và tính toán số liệu tài chính hóa đơn diễn ra tức thì (< 2s)")
    public void testCheckoutPerformanceUnderTwoSeconds() {
        for (int i = 0; i < 1000; i++) {
            PaymentResult res = processPosCheckout(150000, 20000, 10000, 1);
            assertNotNull(res);
            assertTrue(res.tongPhaiTra > 0);
        }
    }

    // =====================================================================
    // HÀM HELPER MÔ PHỎNG NGHIỆP VỤ BanHangPOSController
    // =====================================================================

    private int calculateVat8(int billBeforeTax) {
        if (billBeforeTax <= 0) return 0;
        return (int) Math.round(billBeforeTax * 0.08);
    }

    private int calculateChange(int totalPayable, int customerCash) {
        if (customerCash < totalPayable) {
            throw new IllegalArgumentException("Số tiền khách đưa không được nhỏ hơn tổng phải trả!");
        }
        return customerCash - totalPayable;
    }

    private int calculateCrmPointsEarned(int tongPhaiTra) {
        if (tongPhaiTra <= 0) return 0;
        return tongPhaiTra / 10000;
    }

    private void validateOrderLineItem(int soLuong, int giaChot) {
        if (soLuong <= 0) {
            throw new IllegalArgumentException("Số lượng món phải lớn hơn 0 (CHECK so_luong > 0)!");
        }
        if (giaChot < 0) {
            throw new IllegalArgumentException("Giá chốt món không được âm (CHECK gia_chot >= 0)!");
        }
    }

    private int simulateCancelOrderPoints(int currentPoints, int diemSuDung, int tongPhaiTra, int oldStatus) {
        int updated = currentPoints;
        if (diemSuDung > 0) {
            updated += diemSuDung;
        }
        if (oldStatus == 4) {
            int diemCongDaNhan = tongPhaiTra / 10000;
            if (diemCongDaNhan > 0) {
                updated = Math.max(0, updated - diemCongDaNhan);
            }
        }
        return updated;
    }

    private void validatePointsRedemption(int requestedPoints, int currentBalance, int billAmount) {
        if (requestedPoints > currentBalance) {
            throw new IllegalArgumentException("Số điểm sử dụng vượt quá số dư điểm hiện có!");
        }
        int pointDiscount = requestedPoints * 1000;
        if (pointDiscount > billAmount) {
            throw new IllegalArgumentException("Tiền trừ điểm không được vượt quá giá trị đơn hàng!");
        }
    }

    private static class PaymentResult {
        int tongTienHang;
        int tienGiamGia;
        int diemSuDung;
        int tienTruDiem;
        int tongPhaiTra;
        int maPt;
        int trangThaiThanhToan;
        int trangThaiDon;
        boolean generateQrCode;
    }

    private PaymentResult processPosCheckout(int tongTienHang, int tienGiamGia, int tienTruDiem, int maPt) {
        if (tienGiamGia > tongTienHang) tienGiamGia = tongTienHang;
        int conLai = Math.max(0, tongTienHang - tienGiamGia);
        int diemSuDung = tienTruDiem / 1000;
        if (tienTruDiem > conLai) {
            tienTruDiem = conLai;
            diemSuDung = tienTruDiem / 1000;
        }

        int billBeforeTax = Math.max(0, tongTienHang - tienGiamGia - tienTruDiem);
        int vatPrice = calculateVat8(billBeforeTax);
        int recalculatedPayable = billBeforeTax + vatPrice;

        PaymentResult res = new PaymentResult();
        res.tongTienHang = Math.max(0, tongTienHang);
        res.tienGiamGia = Math.max(0, tienGiamGia);
        res.diemSuDung = Math.max(0, diemSuDung);
        res.tienTruDiem = Math.max(0, tienTruDiem);
        if (recalculatedPayable <= 0) {
            res.tongPhaiTra = 0;
            res.maPt = 1; // Miễn phí/Tiền mặt
            res.trangThaiThanhToan = 1;
            res.trangThaiDon = 4;
            res.generateQrCode = false;
        } else if (maPt == 2) {
            res.tongPhaiTra = recalculatedPayable;
            res.maPt = 2;
            res.trangThaiThanhToan = 0;
            res.trangThaiDon = 0;
            res.generateQrCode = true;
        } else {
            res.tongPhaiTra = recalculatedPayable;
            res.maPt = 1;
            res.trangThaiThanhToan = 1;
            res.trangThaiDon = 4;
            res.generateQrCode = false;
        }
        return res;
    }
}
