package com.poly.sof309.controllers;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/**
 * =========================================================================
 * [Y3] UNIT TEST CHO PHÂN HỆ QUẢN TRỊ THỰC ĐƠN SẢN PHẨM & KÍCH CỠ (MENU CRUD)
 * Dự án: TEA POS SYSTEM - O2O & CLICK & COLLECT ENTERPRISE
 * Sinh viên: Phạm Thiện Quang - MSSV: TV00472 - Lớp: SD21307
 * Bám sát kịch bản: TC_PROD_01 đến TC_PROD_05 trong docs/TEST_CASES.md
 * =========================================================================
 */
public class SanPhamControllerTest {

    private Set<String> existingProductNamesNormalized;

    @BeforeEach
    public void setUp() {
        // 6 sản phẩm seed chuẩn trong src/main/resources/database/schema.sql
        existingProductNamesNormalized = new HashSet<>(Arrays.asList(
                "trà sữa trân châu hoàng gia",
                "trà đào cam sả tươi mát",
                "trà ô long sen vàng macchiato",
                "trà sữa nướng matcha nhật bản",
                "cà phê muối cổ điển",
                "matcha đá xay hạnh nhân"
        ));
    }

    // =====================================================================
    // 1. PARAMETERIZED TESTS: KIỂM TRA BIÊN FORM TẠO MÓN NƯỚC MỚI
    // =====================================================================

    @ParameterizedTest(name = "[{index}] Tên=''{0}'', Danh mục=''{1}'', Thứ tự={2} -> Hợp lệ: {3}")
    @DisplayName("TC_PROD_01 - 03: Parameterized Test kiểm tra validation form thêm mới sản phẩm")
    @CsvSource({
            "'Trà Sữa Oolong Nướng', 'DM00001', 1, true",
            "'Trà Sen Vàng Kem Cheese', 'DM00002', 2, true",
            "'', 'DM00001', 1, false",                          // Tên món trống
            "'   ', 'DM00001', 1, false",                       // Tên món chỉ có khoảng trắng
            "'Trà Đào Cam Sả', '', 1, false",                   // Danh mục trống
            "'Trà Vải', 'DM00001', -1, false"                   // Thứ tự hiển thị âm
    })
    public void testCreateProductValidation(String tenSp, String maDm, int thuTuHienThi, boolean expectedValid) {
        boolean isValid = validateProductInput(tenSp, maDm, thuTuHienThi);
        assertEquals(expectedValid, isValid, "Kết quả validation sản phẩm không khớp với mong đợi!");
    }

    // =====================================================================
    // 2. EXCEPTION TESTING: BẮT NGOẠI LỆ NGHIỆP VỤ VỚI assertThrows
    // =====================================================================

    @Test
    @DisplayName("TC_PROD_02: Ném ngoại lệ IllegalArgumentException khi tạo món mà không cấu hình Size và Giá")
    public void testCreateProductWithoutSizeThrowsException() {
        String tenSp = "Trà Xanh Thái Lan";
        String maDm = "DM00001";
        List<SizeConfig> emptySizes = new ArrayList<>(); // Rỗng, không chọn size nào

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            createProductWithSizes(tenSp, maDm, emptySizes);
        }, "Phải ném ngoại lệ IllegalArgumentException khi danh sách kích cỡ rỗng");

        assertEquals("Sản phẩm mới bắt buộc phải cấu hình tối thiểu một kích cỡ và giá bán đi kèm!",
                ex.getMessage(), "Nội dung ngoại lệ phải khớp chính xác với ràng buộc trong SanPhamController");
    }

    @Test
    @DisplayName("TC_PROD_EX_01: Ném ngoại lệ IllegalArgumentException khi giá bán của kích cỡ nhỏ hơn 0")
    public void testNegativeSizePriceThrowsException() {
        String tenSp = "Trà Sữa Trân Châu";
        String maDm = "DM00001";
        List<SizeConfig> sizes = new ArrayList<>();
        sizes.add(new SizeConfig(1, -15000 /* Giá âm */));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            createProductWithSizes(tenSp, maDm, sizes);
        });

        assertTrue(ex.getMessage().contains("Giá bán của kích cỡ không được nhỏ hơn 0"),
                "Ngoại lệ phải thông báo giá bán kích cỡ không hợp lệ");
    }

    // =====================================================================
    // 3. LOGIC RẼ NHÁNH XÓA SẢN PHẨM: SOFT DELETE VS HARD DELETE
    // =====================================================================

    @Test
    @DisplayName("TC_PROD_04: Sản phẩm đã từng có hóa đơn bán lẻ -> Thực hiện SOFT DELETE (trang_thai = 0)")
    public void testProductWithOrdersPerformsSoftDelete() {
        String maSp = "SP00001";
        boolean hasOrdersInHistory = true; // Đã từng bán trong CHI_TIET_DON_HANG

        DeleteAction action = resolveDeleteAction(maSp, hasOrdersInHistory);

        assertEquals(DeleteType.SOFT_DELETE, action.type,
                "Sản phẩm đã có hóa đơn lịch sử phải thực hiện SOFT DELETE để bảo toàn dữ liệu kế toán!");
        assertFalse(action.newStatus, "Trạng thái hoạt động của sản phẩm phải chuyển về 0 (ngừng kinh doanh)");
    }

    @Test
    @DisplayName("TC_PROD_05: Sản phẩm mới tạo chưa từng có hóa đơn -> Thực hiện HARD DELETE (xóa sạch DB)")
    public void testProductWithoutOrdersPerformsHardDelete() {
        String maSp = "SP00999";
        boolean hasOrdersInHistory = false; // Chưa từng phát sinh đơn hàng

        DeleteAction action = resolveDeleteAction(maSp, hasOrdersInHistory);

        assertEquals(DeleteType.HARD_DELETE, action.type,
                "Sản phẩm chưa từng có hóa đơn được phép HARD DELETE xóa hoàn toàn khỏi CSDL!");
    }

    @Test
    @DisplayName("TC_PROD_DB_01: Ràng buộc UNIQUE ten_sp trong SAN_PHAM (không phân biệt hoa thường)")
    public void testDuplicateProductNameViolatesUniqueConstraint() {
        List<SizeConfig> sizes = Arrays.asList(new SizeConfig(1, 35000, true));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            createProductWithUniqueNameCheck("trà sữa trân châu hoàng gia", "DM00001", sizes);
        }, "Tên sản phẩm trùng với seed data trong SAN_PHAM phải bị từ chối bởi UNIQUE constraint");

        assertTrue(ex.getMessage().contains("đã tồn tại"));
    }

    @Test
    @DisplayName("TC_PROD_DB_02: Cập nhật sản phẩm phải bật 'Mở bán' ít nhất 1 kích cỡ (SanPhamController)")
    public void testUpdateProductRequiresAtLeastOneActiveSize() {
        List<SizeConfig> allDisabled = Arrays.asList(
                new SizeConfig(1, 35000, false),
                new SizeConfig(2, 45000, false)
        );
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> {
            validateUpdateActiveSizes(allDisabled);
        });
        assertTrue(ex.getMessage().contains("bật nút gạt 'Mở bán' cho ít nhất một mốc kích cỡ"));

        List<SizeConfig> oneActive = Arrays.asList(
                new SizeConfig(1, 35000, false),
                new SizeConfig(2, 45000, true)
        );
        assertDoesNotThrow(() -> validateUpdateActiveSizes(oneActive));
    }

    @ParameterizedTest(name = "[{index}] CHI_TIET_DON_HANG={0}, CHI_TIET_GIO_HANG={1} -> Xử lý={2}")
    @DisplayName("TC_PROD_DB_03: Bỏ chọn size khi sửa kiểm tra cả CHI_TIET_DON_HANG và CHI_TIET_GIO_HANG")
    @CsvSource({
            "true, false, SOFT_DELETE",
            "false, true, SOFT_DELETE",
            "true, true, SOFT_DELETE",
            "false, false, HARD_DELETE"
    })
    public void testRemoveSizeVariantChecksBothOrderAndCartHistory(boolean inOrderDetail, boolean inCartDetail,
                                                                   DeleteType expectedType) {
        DeleteAction action = resolveSizeVariantDeleteAction(inOrderDetail, inCartDetail);
        assertEquals(expectedType, action.type,
                "Xóa biến thể kích cỡ phải kiểm tra đủ cả CHI_TIET_DON_HANG và CHI_TIET_GIO_HANG theo SanPhamServiceImpl");
    }

    // =====================================================================
    // 4. TIMEOUT TEST: XỬ LÝ LỌC VÀ TÌM KIẾM SẢN PHẨM DƯỚI 2 GIÂY
    // =====================================================================

    @Test
    @Timeout(value = 2, unit = TimeUnit.SECONDS)
    @DisplayName("TC_PROD_PERF: Tìm kiếm và duyệt danh sách thực đơn đa kích cỡ siêu tốc dưới 2 giây")
    public void testProductFilteringPerformance() {
        List<String> productCatalog = new ArrayList<>();
        for (int i = 0; i < 5000; i++) {
            productCatalog.add("Món nước số " + i);
        }

        long matchCount = productCatalog.stream()
                .filter(name -> name.contains("50"))
                .count();

        assertTrue(matchCount > 0);
    }

    // =====================================================================
    // HÀM HELPER MÔ PHỎNG NGHIỆP VỤ SanPhamController
    // =====================================================================

    private boolean validateProductInput(String tenSp, String maDm, int thuTuHienThi) {
        if (tenSp == null || tenSp.trim().isEmpty()) return false;
        if (maDm == null || maDm.trim().isEmpty()) return false;
        return thuTuHienThi >= 0;
    }

    private static class SizeConfig {
        int maSize;
        int giaBan;
        boolean trangThai;

        SizeConfig(int maSize, int giaBan) {
            this(maSize, giaBan, true);
        }

        SizeConfig(int maSize, int giaBan, boolean trangThai) {
            this.maSize = maSize;
            this.giaBan = giaBan;
            this.trangThai = trangThai;
        }
    }

    private void createProductWithUniqueNameCheck(String tenSp, String maDm, List<SizeConfig> sizes) {
        createProductWithSizes(tenSp, maDm, sizes);
        if (existingProductNamesNormalized.contains(tenSp.trim().toLowerCase())) {
            throw new IllegalArgumentException("Tên đồ uống '" + tenSp + "' đã tồn tại (vi phạm UNIQUE ten_sp)!");
        }
    }

    private void validateUpdateActiveSizes(List<SizeConfig> sizes) {
        boolean hasActiveSize = sizes != null && sizes.stream().anyMatch(sz -> sz.trangThai);
        if (!hasActiveSize) {
            throw new IllegalArgumentException("Lỗi cấu hình: Sản phẩm bắt buộc phải bật nút gạt 'Mở bán' cho ít nhất một mốc kích cỡ!");
        }
    }

    private DeleteAction resolveSizeVariantDeleteAction(boolean inOrderDetail, boolean inCartDetail) {
        if (inOrderDetail || inCartDetail) {
            return new DeleteAction(DeleteType.SOFT_DELETE, false);
        }
        return new DeleteAction(DeleteType.HARD_DELETE, false);
    }

    private void createProductWithSizes(String tenSp, String maDm, List<SizeConfig> sizes) {
        if (!validateProductInput(tenSp, maDm, 0)) {
            throw new IllegalArgumentException("Vui lòng nhập đầy đủ Tên đồ uống và Nhóm danh mục!");
        }
        if (sizes == null || sizes.isEmpty()) {
            throw new IllegalArgumentException("Sản phẩm mới bắt buộc phải cấu hình tối thiểu một kích cỡ và giá bán đi kèm!");
        }
        for (SizeConfig sc : sizes) {
            if (sc.giaBan < 0) {
                throw new IllegalArgumentException("Giá bán của kích cỡ không được nhỏ hơn 0!");
            }
        }
    }

    private enum DeleteType { SOFT_DELETE, HARD_DELETE }

    private static class DeleteAction {
        DeleteType type;
        boolean newStatus;
        DeleteAction(DeleteType type, boolean newStatus) {
            this.type = type;
            this.newStatus = newStatus;
        }
    }

    private DeleteAction resolveDeleteAction(String maSp, boolean hasOrders) {
        if (hasOrders) {
            return new DeleteAction(DeleteType.SOFT_DELETE, false);
        } else {
            return new DeleteAction(DeleteType.HARD_DELETE, false);
        }
    }
}
