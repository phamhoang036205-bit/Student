package qltt.net;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Gói tin trao đổi giữa máy client và máy server.
 *
 * <p>Đây là đơn vị duy nhất đi qua đường truyền TCP. Một phiên làm việc luôn
 * theo nhịp <em>hỏi — đáp</em>: client gửi một gói {@code lenh} kèm danh sách
 * tham số, server trả lại đúng một gói kết quả rồi chờ lệnh tiếp theo.
 *
 * <p>Vì sao truyền chuỗi chứ không truyền thẳng đối tượng {@code SinhVien},
 * {@code YeuCau}…: các lớp mô hình gắn quan hệ hai chiều với nhau (sinh viên
 * giữ danh sách yêu cầu, yêu cầu giữ ngược lại sinh viên), nên nếu
 * serialize một đối tượng thì Java sẽ kéo theo gần như toàn bộ đồ thị dữ
 * liệu qua mạng. Ở đây server chỉ gửi phần chữ mà client cần in ra.
 */
public class GoiTin implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Tên lệnh, ví dụ {@code SV_DS}. Xem {@link Lenh} để biết danh sách. */
    private final String lenh;

    /**
     * Tham số của lệnh (client gửi) hoặc dòng kết quả (server trả).
     *
     * <p>Khai kiểu {@link ArrayList} chứ không phải {@link List}: giao diện
     * {@code List} không kế thừa {@code Serializable}, nên trường kiểu
     * {@code List} chỉ serialize được nhờ đối tượng thực tế tình cờ hỗ trợ.
     * Ghi rõ lớp cài đặt để việc gửi qua mạng là bảo đảm, không phải may rủi.
     */
    private final ArrayList<String> thamSo;

    /** Chỉ có nghĩa ở gói server trả về: lệnh chạy thành công hay không. */
    private final boolean thanhCong;

    /** Lời nhắn kèm theo — thường là thông báo lỗi khi {@code thanhCong} sai. */
    private final String thongDiep;

    private GoiTin(String lenh, List<String> thamSo, boolean thanhCong, String thongDiep) {
        this.lenh = lenh;
        this.thamSo = thamSo == null ? new ArrayList<>() : new ArrayList<>(thamSo);
        this.thanhCong = thanhCong;
        this.thongDiep = thongDiep == null ? "" : thongDiep;
    }

    // ==================== Gói do client tạo ====================

    /** Tạo gói yêu cầu gửi lên server. */
    public static GoiTin yeuCau(String lenh, String... thamSo) {
        return new GoiTin(lenh, List.of(thamSo), true, "");
    }

    // ==================== Gói do server tạo ====================

    /** Server trả về: chạy xong, kèm lời nhắn cho người dùng. */
    public static GoiTin ok(String thongDiep) {
        return new GoiTin("KQ", List.of(), true, thongDiep);
    }

    /** Server trả về: chạy xong, kèm danh sách dòng để client in ra. */
    public static GoiTin okDanhSach(List<String> dong) {
        return new GoiTin("KQ", dong, true, "");
    }

    /** Server trả về: chạy xong, vừa có lời nhắn vừa có danh sách. */
    public static GoiTin okDanhSach(String thongDiep, List<String> dong) {
        return new GoiTin("KQ", dong, true, thongDiep);
    }

    /**
     * Server trả về: lệnh thất bại. Dùng cho cả lỗi nghiệp vụ
     * ({@code NghiepVuException}) lẫn lỗi lưu trữ ({@code LuuTruException}) —
     * client chỉ cần in thông điệp ra, không cần phân biệt.
     */
    public static GoiTin loi(String thongDiep) {
        return new GoiTin("KQ", List.of(), false, thongDiep);
    }

    // ==================== Đọc dữ liệu ====================

    public String getLenh() {
        return lenh;
    }

    public List<String> getThamSo() {
        return Collections.unmodifiableList(thamSo);
    }

    /**
     * Lấy tham số thứ {@code i}, trả về chuỗi rỗng nếu client gửi thiếu.
     * Nhờ vậy server không vỡ vì {@code IndexOutOfBounds} khi gặp gói tin sai
     * định dạng — một máy khác trên mạng hoàn toàn có thể gửi rác tới cổng này.
     */
    public String thamSo(int i) {
        return i >= 0 && i < thamSo.size() ? thamSo.get(i) : "";
    }

    public int soThamSo() {
        return thamSo.size();
    }

    public boolean laThanhCong() {
        return thanhCong;
    }

    public String getThongDiep() {
        return thongDiep;
    }

    /** Các dòng kết quả server gửi về (cùng chỗ chứa với tham số). */
    public List<String> getDong() {
        return Collections.unmodifiableList(thamSo);
    }

    @Override
    public String toString() {
        return String.format("GoiTin[%s, %d tham so, %s]",
                lenh, thamSo.size(), thanhCong ? "OK" : "LOI");
    }
}
