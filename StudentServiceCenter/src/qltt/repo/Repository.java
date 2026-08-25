package qltt.repo;

import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

import qltt.model.CoMa;

/**
 * Kho lưu trữ tổng quát cho mọi thực thể có mã.
 *
 * <p>Dùng generic {@code <T extends CoMa>} để không phải viết lại cùng một đoạn
 * CRUD cho từng thực thể — một kho duy nhất phục vụ SinhVien, NhanVien, YeuCau...
 */
public interface Repository<T extends CoMa> {

    /** Thêm mới. Trả về false nếu mã đã tồn tại. */
    boolean them(T doiTuong);

    /** Xoá theo mã. Trả về false nếu không tìm thấy. */
    boolean xoa(String ma);

    Optional<T> tim(String ma);

    boolean tonTai(String ma);

    List<T> tatCa();

    List<T> loc(Predicate<T> dieuKien);

    int soLuong();

    void xoaTatCa();
}
