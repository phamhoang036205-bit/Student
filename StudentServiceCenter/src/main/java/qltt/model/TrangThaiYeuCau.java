package qltt.model;

/**
 * Thuộc tính TrangThai vốn là thuộc tính của quan hệ XU_LY trong mô hình EER.
 * Theo quy tắc chuyển đổi số 5, nó được chuyển vào class phía N là {@link YeuCau}.
 */
public enum TrangThaiYeuCau {
    CHO_XU_LY("Chờ xử lý"),
    DANG_XU_LY("Đang xử lý"),
    DA_XU_LY("Đã xử lý"),
    TU_CHOI("Từ chối");

    private final String nhan;

    TrangThaiYeuCau(String nhan) {
        this.nhan = nhan;
    }

    public String getNhan() {
        return nhan;
    }

    /** Trạng thái cuối, không thể phân công hay xử lý thêm. */
    public boolean laKetThuc() {
        return this == DA_XU_LY || this == TU_CHOI;
    }

    @Override
    public String toString() {
        return nhan;
    }
}
