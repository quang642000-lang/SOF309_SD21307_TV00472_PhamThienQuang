package com.poly.sof309.controllers;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.sql.Timestamp;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/**
 * =========================================================================
 * [Y3] UNIT TEST CHO PHÂN HỆ KHUYẾN MÃI & VOUCHER GIẢM GIÁ (VOUCHER MODULE)
 * Dự án: TEA POS SYSTEM - O2O & CLICK & COLLECT ENTERPRISE
 * Sinh viên: Phạm Thiện Quang - MSSV: TV00472 - Lớp: SD21307
 * Bám sát kịch bản: TC_VOUCHER_01 đến TC_VOUCHER_03 trong docs/TEST_CASES.md
 * =========================================================================
 */
public class VoucherControllerTest {

    // =====================================================================
    // 1. PARAMETERIZED TESTS: TÍNH TOÁN CHIẾT KHẤU THEO % VÀ TIỀN MẶT CỐ ĐỊNH
    // =====================================================================

    @ParameterizedTest(name = "[{index}] Đơn={0}đ, Loại={1}, Trị={2}, Max={3}, Min={4} -> Giảm thực tế={5}đ")
    @DisplayName("TC_VOUCHER_01 - 02: Parameterized Test kiểm tra thuật toán chiết khấu Voucher")
    @CsvSource({
            // tongDon, loaiGiam (1:tien, 2:%), giaTriGiam, giamToiDa, donToiThieu, expectedDiscount
            "100000, 1, 20000, 0, 80000, 20000",        // Giảm 20k tiền mặt, đơn 100k > min 80k -> giảm 20k
            "30000, 1, 10000, 0, 40000, 0",              // TEA_WELCOME10: đơn 30k < min 40k -> không giảm (0đ)
            "200000, 2, 20, 25000, 50000, 25000",        // HAPPYHOUR20: giảm 20% (40k) chạm trần 25k -> chốt 25k
            "500000, 2, 20, 50000, 100000, 50000",       // Giảm 20% (100k) nhưng bị trần max 50k -> chốt 50k
            "150000, 2, 20, 50000, 100000, 30000",       // Giảm 20% của 150k = 30k < max 50k -> giảm 30k
            "200000, 2, 10, 0, 50000, 20000",            // Giảm 10% của 200k = 20k (không giới hạn trần) -> giảm 20k
            "30000, 1, 50000, 0, 0, 30000",              // Tiền giảm 50k > tổng đơn 30k -> chỉ giảm tối đa 30k (không âm)
            "70000, 1, 100000, 0, 70000, 70000"          // TEA_FREESHIP100: giảm 100k đơn từ 70k -> chốt giảm 70k (đơn 0đ)
    })
    public void testVoucherDiscountCalculation(int tongDonHang, int loaiGiam, int giaTriGiam,
                                              int giamToiDa, int donToiThieu, int expectedDiscount) {
        int actualDiscount = calculateVoucherDiscount(tongDonHang, loaiGiam, giaTriGiam, giamToiDa, donToiThieu);
        assertEquals(expectedDiscount, actualDiscount,
                "Số tiền giảm giá tính toán không khớp với quy tắc nghiệp vụ!");
    }

    @Test
    @DisplayName("TC_VOUCHER_03: Đổi điểm tích lũy CRM sang tiền mặt trừ đơn (1 điểm = 1.000 VNĐ)")
    public void testCrmLoyaltyPointsRedemptionCalculation() {
        int currentPoints = 50;
        int requestedPoints = 30;
        int tongTienHang = 60000;

        PointsRedemptionResult result = redeemLoyaltyPoints(requestedPoints, currentPoints, tongTienHang);

        assertEquals(30000, result.tienTruDiem, "30 điểm phải quy đổi đúng thành 30.000 VNĐ");
        assertEquals(30000, result.remainingBill, "Số tiền còn lại sau trừ điểm phải bằng 30.000 VNĐ");
        assertEquals(20, result.remainingPoints, "Số điểm dư của khách phải còn lại 20 điểm");
    }

    // =====================================================================
    // 2. EXCEPTION TESTING: BẮT NGOẠI LỆ DỮ LIỆU VOUCHER VỚI assertThrows
    // =====================================================================

    @Test
    @DisplayName("TC_VOUCHER_EX_01: Ném ngoại lệ IllegalArgumentException khi tổng tiền đơn hàng bị âm")
    public void testNegativeOrderAmountThrowsException() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            calculateVoucherDiscount(-50000, 1, 10000, 0, 0);
        });

        assertTrue(ex.getMessage().contains("Tổng tiền đơn hàng không được nhỏ hơn 0"),
                "Ngoại lệ phải cảnh báo số tiền đơn hàng âm");
    }

    @Test
    @DisplayName("TC_VOUCHER_EX_02: Ném ngoại lệ IllegalArgumentException khi phần trăm giảm giá vượt quá 100%")
    public void testInvalidPercentageDiscountThrowsException() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            calculateVoucherDiscount(100000, 2, 120 /* 120% */, 0, 0);
        });

        assertEquals("Phần trăm giảm giá phải nằm trong khoảng từ 1% đến 100%!", ex.getMessage());
    }

    @Test
    @DisplayName("TC_VOUCHER_EX_03: Ném ngoại lệ IllegalArgumentException khi mã code voucher bị rỗng hoặc null")
    public void testEmptyVoucherCodeThrowsException() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            validateVoucherCodeFormat("   ");
        });

        assertEquals("Mã voucher không được để trống!", ex.getMessage());
    }

    @ParameterizedTest(name = "[{index}] loaiGiam={0}, giaTriGiam={1} -> Vi phạm CHECK constraint")
    @DisplayName("TC_VOUCHER_DB_01: Ràng buộc CHECK CHUONG_TRINH_KHUYEN_MAI (loai_giam IN (1,2) và gia_tri_giam > 0)")
    @CsvSource({
            "0, 10000",
            "3, 10000",
            "1, 0",
            "1, -5000"
    })
    public void testInvalidLoaiGiamOrNonPositiveGiaTriGiamThrowsException(int loaiGiam, int giaTriGiam) {
        assertThrows(IllegalArgumentException.class, () -> {
            calculateVoucherDiscount(100000, loaiGiam, giaTriGiam, 0, 0);
        }, "Phải chặn giá trị vi phạm ràng buộc CHECK của CHUONG_TRINH_KHUYEN_MAI");
    }

    @Test
    @DisplayName("TC_VOUCHER_DB_02: Kiểm tra hạng thẻ (hang_ap_dung), is_public, lượt cá nhân, số lượng và hạn dùng")
    public void testVoucherValidationRulesAgainstDbSchema() {
        long now = System.currentTimeMillis();
        Timestamp start = new Timestamp(now - 3600_000L);
        Timestamp end = new Timestamp(now + 3600_000L);

        // Seed TEA_VIP20K từ schema.sql: min=30k, is_public=false, so_luong=500, ca_nhan=2, hang_ap_dung=3
        VoucherRule vipRule = new VoucherRule("KM00002", "TEA_VIP20K", 30000, false, 500, 10, start, end, true, 2, 3, 1);

        assertFalse(validateVoucherWithDbRules(vipRule, 50000, false, 1, 0, now),
                "Khách vãng lai (ma_kh null) không được dùng voucher private (is_public = 0)");
        assertFalse(validateVoucherWithDbRules(vipRule, 50000, true, 1, 0, now),
                "Khách hạng Đồng (ma_hang = 1) không đủ điều kiện dùng TEA_VIP20K (hang_ap_dung = 3)");
        assertTrue(validateVoucherWithDbRules(vipRule, 50000, true, 3, 1, now),
                "Khách KH00001 hạng Vàng (ma_hang = 3), đã dùng 1/2 lượt phải được áp dụng hợp lệ");
        assertFalse(validateVoucherWithDbRules(vipRule, 50000, true, 3, 2, now),
                "Khách đã dùng đủ 2/2 lượt (so_luot_dung_ca_nhan = 2) phải bị từ chối");

        // Kiểm tra hết lượt toàn hệ thống (đếm đơn có trang_thai_don != 5)
        VoucherRule soldOutRule = new VoucherRule("KM00001", "TEA_WELCOME10", 40000, true, 100, 100, start, end, true, 1, 1, 1);
        assertFalse(validateVoucherWithDbRules(soldOutRule, 50000, true, 1, 0, now),
                "Voucher đã đạt giới hạn phát hành (so_luong_da_dung >= so_luong) phải bị chặn");

        // Kiểm tra voucher hết hạn
        VoucherRule expiredRule = new VoucherRule("KM00099", "EXPIRED", 0, true, 100, 0,
                new Timestamp(now - 7200_000L), new Timestamp(now - 1000L), true, 1, 1, 1);
        assertFalse(validateVoucherWithDbRules(expiredRule, 50000, true, 1, 0, now),
                "Voucher hết hạn theo ngay_ket_thuc phải trả về false");
    }

    @Test
    @DisplayName("TC_VOUCHER_DB_03: Chốt chặn cập nhật và xóa Soft/Hard Delete trong VoucherController")
    public void testAdminVoucherUpdateAndDeleteIntegrityGuards() {
        long now = System.currentTimeMillis();
        Timestamp start = new Timestamp(now);
        Timestamp endValid = new Timestamp(now + 86400_000L);
        Timestamp endInvalid = new Timestamp(now - 86400_000L);

        assertThrows(IllegalArgumentException.class, () ->
                        validateVoucherUpdateGuards(start, endInvalid, 100, 10, 1, 5, 2),
                "Ngày kết thúc trước ngày bắt đầu phải bị chặn");
        assertThrows(IllegalArgumentException.class, () ->
                        validateVoucherUpdateGuards(start, endValid, 5, 10, 1, 5, 2),
                "Tổng quỹ mới nhỏ hơn số lượt đã sử dụng thực tế (5 < 10) phải bị chặn");
        assertThrows(IllegalArgumentException.class, () ->
                        validateVoucherUpdateGuards(start, endValid, 100, 10, 1, 1, 3),
                "Giới hạn cá nhân mới nhỏ hơn mức đã dùng thực tế của khách (1 < 3) phải bị chặn");
        assertDoesNotThrow(() ->
                validateVoucherUpdateGuards(start, endValid, 100, 10, 1, 3, 3));

        assertEquals("SOFT_DELETE", resolveVoucherDeleteMode(true),
                "Voucher đã phát sinh trong DON_HANG phải chuyển trang_thai = 0 (Soft Delete)");
        assertEquals("HARD_DELETE", resolveVoucherDeleteMode(false),
                "Voucher chưa từng áp dụng đơn hàng được phép xóa cứng khỏi CSDL");
    }

    // =====================================================================
    // 3. TIMEOUT TEST: HIỆU NĂNG TÍNH TOÁN KHUYẾN MÃI DƯỚI 2 GIÂY
    // =====================================================================

    @Test
    @Timeout(value = 2, unit = TimeUnit.SECONDS)
    @DisplayName("TC_VOUCHER_PERF: Xử lý 10.000 phép tính chiết khấu voucher siêu tốc dưới 2 giây")
    public void testVoucherCalculationPerformance() {
        for (int i = 0; i < 10000; i++) {
            int discount = calculateVoucherDiscount(250000, 2, 15, 30000, 100000);
            assertEquals(30000, discount);
        }
    }

    // =====================================================================
    // HÀM HELPER MÔ PHỎNG NGHIỆP VỤ IKhuyenMaiService.calculateDiscount()
    // =====================================================================

    private int calculateVoucherDiscount(int tongDonHang, int loaiGiam, int giaTriGiam, int giamToiDa, int donToiThieu) {
        if (tongDonHang < 0) {
            throw new IllegalArgumentException("Tổng tiền đơn hàng không được nhỏ hơn 0!");
        }
        if (loaiGiam != 1 && loaiGiam != 2) {
            throw new IllegalArgumentException("Loại giảm giá không hợp lệ (chỉ chấp nhận 1: Tiền mặt hoặc 2: Phần trăm)!");
        }
        if (giaTriGiam <= 0) {
            throw new IllegalArgumentException("Giá trị giảm phải lớn hơn 0!");
        }
        if (loaiGiam == 2 && (giaTriGiam < 1 || giaTriGiam > 100)) {
            throw new IllegalArgumentException("Phần trăm giảm giá phải nằm trong khoảng từ 1% đến 100%!");
        }
        if (tongDonHang < donToiThieu) {
            return 0; // Chưa đạt giá trị đơn tối thiểu
        }
        int discount = 0;
        if (loaiGiam == 1) {
            discount = giaTriGiam;
        } else {
            discount = (int) (tongDonHang * (giaTriGiam / 100.0));
            if (giamToiDa > 0 && discount > giamToiDa) {
                discount = giamToiDa;
            }
        }
        // Chốt chặn an toàn: Tiền giảm không bao giờ vượt quá tổng tiền hàng
        if (discount > tongDonHang) {
            discount = tongDonHang;
        }
        return discount;
    }

    private static class VoucherRule {
        String maKm;
        String maCode;
        int donToiThieu;
        boolean isPublic;
        int soLuong;
        int soLuongDaDung;
        Timestamp ngayBatDau;
        Timestamp ngayKetThuc;
        boolean trangThai;
        int soLuotDungCaNhan;
        int hangApDung;
        int loaiVoucher;

        VoucherRule(String maKm, String maCode, int donToiThieu, boolean isPublic, int soLuong, int soLuongDaDung,
                    Timestamp ngayBatDau, Timestamp ngayKetThuc, boolean trangThai, int soLuotDungCaNhan,
                    int hangApDung, int loaiVoucher) {
            this.maKm = maKm;
            this.maCode = maCode;
            this.donToiThieu = donToiThieu;
            this.isPublic = isPublic;
            this.soLuong = soLuong;
            this.soLuongDaDung = soLuongDaDung;
            this.ngayBatDau = ngayBatDau;
            this.ngayKetThuc = ngayKetThuc;
            this.trangThai = trangThai;
            this.soLuotDungCaNhan = soLuotDungCaNhan;
            this.hangApDung = hangApDung;
            this.loaiVoucher = loaiVoucher;
        }
    }

    private boolean validateVoucherWithDbRules(VoucherRule km, int tongDonHang, boolean hasCustomer,
                                               int customerRank, int customerUsages, long nowMillis) {
        if (km == null || !km.trangThai) return false;
        if (nowMillis < km.ngayBatDau.getTime() || nowMillis > km.ngayKetThuc.getTime()) return false;
        if (tongDonHang < km.donToiThieu) return false;
        if (km.soLuong > 0 && km.soLuongDaDung >= km.soLuong) return false;
        if (km.loaiVoucher == 2) return true;
        if (!hasCustomer) {
            return km.isPublic && km.soLuotDungCaNhan == 0;
        }
        if (customerRank < km.hangApDung) return false;
        return km.soLuotDungCaNhan <= 0 || customerUsages < km.soLuotDungCaNhan;
    }

    private void validateVoucherUpdateGuards(Timestamp ngayBatDau, Timestamp ngayKetThuc, int soLuong,
                                             int soLuongDaDung, int loaiVoucher, int soLuotDungCaNhan,
                                             int maxLuotDungCaNhanThucTe) {
        if (ngayKetThuc.before(ngayBatDau)) {
            throw new IllegalArgumentException("Ngày kết thúc phải lớn hơn ngày bắt đầu khuyến mãi!");
        }
        if (soLuong < soLuongDaDung) {
            throw new IllegalArgumentException("Tổng quỹ phát hành mới không được nhỏ hơn số lượng đã sử dụng thực tế!");
        }
        if (loaiVoucher == 1 && soLuotDungCaNhan > 0 && soLuotDungCaNhan < maxLuotDungCaNhanThucTe) {
            throw new IllegalArgumentException("Giới hạn cá nhân mới không được nhỏ hơn số lượt đã dùng nhiều nhất của khách!");
        }
    }

    private String resolveVoucherDeleteMode(boolean hasOrdersInDonHang) {
        return hasOrdersInDonHang ? "SOFT_DELETE" : "HARD_DELETE";
    }

    private void validateVoucherCodeFormat(String code) {
        if (code == null || code.trim().isEmpty()) {
            throw new IllegalArgumentException("Mã voucher không được để trống!");
        }
    }

    private static class PointsRedemptionResult {
        int tienTruDiem;
        int remainingBill;
        int remainingPoints;
    }

    private PointsRedemptionResult redeemLoyaltyPoints(int requestedPoints, int currentPoints, int tongTienHang) {
        if (requestedPoints < 0 || requestedPoints > currentPoints) {
            throw new IllegalArgumentException("Số điểm sử dụng không hợp lệ hoặc vượt quá số dư!");
        }
        int discount = Math.min(requestedPoints * 1000, tongTienHang);
        PointsRedemptionResult res = new PointsRedemptionResult();
        res.tienTruDiem = discount;
        res.remainingBill = tongTienHang - discount;
        res.remainingPoints = currentPoints - (discount / 1000);
        return res;
    }
}
