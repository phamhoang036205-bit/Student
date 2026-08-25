package qltt.service;

/**
 * Lỗi vi phạm quy tắc nghiệp vụ — ví dụ phân công sai bộ phận, mượn thiết bị
 * đang hỏng, phản hồi một yêu cầu chưa được phân công.
 *
 * <p>Là checked exception để tầng giao diện buộc phải bắt và in thông báo
 * thân thiện cho người dùng thay vì để chương trình dừng.
 */
public class NghiepVuException extends Exception {

    private static final long serialVersionUID = 1L;

    public NghiepVuException(String thongDiep) {
        super(thongDiep);
    }
}
