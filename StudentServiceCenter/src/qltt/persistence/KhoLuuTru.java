package qltt.persistence;

import java.util.Map;

import qltt.service.TrungTamService;

/**
 * Tầng lưu trữ toàn bộ {@link TrungTamService} — nạp/lưu một lần cho tất cả các
 * kho con, không phải CRUD từng bản ghi như {@link qltt.repo.Repository}.
 *
 * <p>Cho phép {@link qltt.ui.ConsoleMenu} thao tác với bất kỳ công nghệ lưu trữ
 * nào (MongoDB, db4o...) mà không cần biết đang dùng cái nào. Xem
 * {@link MongoStore} và {@link Db4oStore} — hai cách cài đặt cho cùng một dữ liệu.
 */
public interface KhoLuuTru extends AutoCloseable {

    /** Có bản ghi nào chưa, dùng để quyết định nạp dữ liệu cũ hay khởi tạo dữ liệu mẫu. */
    boolean coDuLieu() throws LuuTruException;

    /** Ghi toàn bộ dữ liệu trong {@code tt} xuống kho, đè lên dữ liệu cũ. */
    void luu(TrungTamService tt) throws LuuTruException;

    /** Nạp toàn bộ dữ liệu từ kho vào {@code tt}, thay cho dữ liệu đang có trong bộ nhớ. */
    void nap(TrungTamService tt) throws LuuTruException;

    /** Xoá sạch dữ liệu trong kho (dữ liệu trong bộ nhớ không bị ảnh hưởng). */
    void xoaSachDatabase() throws LuuTruException;

    /** Số bản ghi của từng loại thực thể, dùng cho chức năng xem trạng thái kho. */
    Map<String, Long> demTungCollection() throws LuuTruException;

    /** Chuỗi mô tả nguồn dữ liệu để in ra menu (đường dẫn file, hoặc host/db...). */
    String moTaNguon();

    @Override
    void close();
}
