package qltt.persistence;

/**
 * Lỗi ở tầng lưu trữ — không kết nối được MongoDB, truy vấn thất bại,
 * dữ liệu trong collection bị sai khuôn...
 *
 * <p>Là checked exception để tầng giao diện buộc phải bắt và in thông báo
 * thân thiện thay vì để chương trình dừng giữa buổi demo.
 */
public class LuuTruException extends Exception {

    private static final long serialVersionUID = 1L;

    public LuuTruException(String thongDiep) {
        super(thongDiep);
    }

    public LuuTruException(String thongDiep, Throwable nguyenNhan) {
        super(thongDiep, nguyenNhan);
    }
}
