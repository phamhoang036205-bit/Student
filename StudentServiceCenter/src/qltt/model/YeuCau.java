package qltt.model;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Thực thể trung tâm của sơ đồ EER: nối SINH_VIEN, NHAN_VIEN, LOAI_YEU_CAU,
 * PHAN_HOI và THIET_BI.
 *
 * <p>Áp dụng các quy tắc chuyển đổi:
 * <ul>
 *   <li><b>QT3</b> — là phía "N" của GUI, XU_LY và THUOC_LOAI nên giữ tham chiếu đơn
 *       {@code nguoiGui}, {@code nguoiXuLy}, {@code loai}; là phía "1" của CO nên
 *       giữ {@code dsPhanHoi}.</li>
 *   <li><b>QT5</b> — {@code trangThai} là thuộc tính của quan hệ XU_LY, được chuyển
 *       vào class phía N chính là class này.</li>
 * </ul>
 *
 * <p>Lớp {@code abstract} vì mỗi loại yêu cầu có thời hạn xử lý và cách mô tả riêng.
 */
public abstract class YeuCau implements CoMa {

    protected static final DateTimeFormatter DINH_DANG_NGAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private String maYC;
    private LocalDate ngayGui;
    private String noiDung;
    private TrangThaiYeuCau trangThai;
    private LocalDate hanXuLy;

    private SinhVien nguoiGui;
    private NhanVien nguoiXuLy;
    private LoaiYeuCau loai;

    private final List<PhanHoi> dsPhanHoi = new ArrayList<>();

    protected YeuCau(String maYC, LocalDate ngayGui, String noiDung, LoaiYeuCau loai) {
        this.maYC = maYC;
        this.ngayGui = ngayGui;
        this.noiDung = noiDung;
        this.trangThai = TrangThaiYeuCau.CHO_XU_LY;
        // Gán trực tiếp, không gọi setLoai(): tránh để 'this' thoát ra ngoài khi
        // lớp con còn chưa khởi tạo xong. Đầu "1" của quan hệ THUOC_LOAI được
        // tầng nghiệp vụ gắn bằng LoaiYeuCau.themYeuCau().
        this.loai = loai;
        // hanXuLy cũng được tính lười trong getHanXuLy() vì soNgayXuLyToiDa()
        // là phương thức trừu tượng do lớp con cài đặt.
    }

    // ---------- Phương thức trừu tượng: mỗi lớp con cài đặt riêng ----------

    /** Mô tả đầy đủ nội dung yêu cầu, bao gồm các thuộc tính riêng của lớp con. */
    public abstract String moTaChiTiet();

    /** Số ngày tối đa được phép xử lý, quyết định hạn xử lý. */
    public abstract int soNgayXuLyToiDa();

    /** Tên loại ngắn gọn dùng khi in bảng. */
    public abstract String tenLoaiYeuCau();

    // ---------- Getter / Setter ----------

    @Override
    public String getMa() {
        return maYC;
    }

    public String getMaYC() {
        return maYC;
    }

    public void setMaYC(String maYC) {
        this.maYC = maYC;
    }

    public LocalDate getNgayGui() {
        return ngayGui;
    }

    public void setNgayGui(LocalDate ngayGui) {
        this.ngayGui = ngayGui;
        // Hạn xử lý được tính lười từ ngày gửi và nhớ lại ở lần gọi đầu. Đổi
        // ngày gửi mà giữ hạn cũ thì hai giá trị lệch nhau, làm quaHan() sai.
        // Xoá bộ nhớ đệm để getHanXuLy() tính lại theo ngày mới.
        this.hanXuLy = null;
    }

    public String getNoiDung() {
        return noiDung;
    }

    public void setNoiDung(String noiDung) {
        this.noiDung = noiDung;
    }

    public TrangThaiYeuCau getTrangThai() {
        return trangThai;
    }

    /** Mặc định = ngày gửi + {@link #soNgayXuLyToiDa()}, tính lười ở lần gọi đầu. */
    public LocalDate getHanXuLy() {
        if (hanXuLy == null && ngayGui != null) {
            hanXuLy = ngayGui.plusDays(soNgayXuLyToiDa());
        }
        return hanXuLy;
    }

    public void setHanXuLy(LocalDate hanXuLy) {
        this.hanXuLy = hanXuLy;
    }

    public SinhVien getNguoiGui() {
        return nguoiGui;
    }

    void setNguoiGui(SinhVien nguoiGui) {
        this.nguoiGui = nguoiGui;
    }

    public NhanVien getNguoiXuLy() {
        return nguoiXuLy;
    }

    void setNguoiXuLy(NhanVien nguoiXuLy) {
        this.nguoiXuLy = nguoiXuLy;
    }

    public LoaiYeuCau getLoai() {
        return loai;
    }

    /** Đổi loại yêu cầu, gắn luôn cả hai đầu của quan hệ THUOC_LOAI. */
    public void setLoai(LoaiYeuCau loai) {
        this.loai = loai;
        if (loai != null) {
            loai.themYeuCau(this);
        }
    }

    public List<PhanHoi> getDsPhanHoi() {
        return Collections.unmodifiableList(dsPhanHoi);
    }

    // ---------- Nghiệp vụ ----------

    public void capNhatTrangThai(TrangThaiYeuCau trangThaiMoi) {
        if (trangThaiMoi != null) {
            this.trangThai = trangThaiMoi;
        }
    }

    /** Gắn hai đầu của quan hệ CO. */
    public void themPhanHoi(PhanHoi phanHoi) {
        if (phanHoi == null || dsPhanHoi.contains(phanHoi)) {
            return;
        }
        dsPhanHoi.add(phanHoi);
        // Chỉ đổi trạng thái khi yêu cầu chưa kết thúc. Nếu không kiểm tra,
        // nạp lại dữ liệu từ MongoDB sẽ lần lượt áp trạng thái của từng phản
        // hồi cũ, khiến một yêu cầu "Đã xử lý" quay ngược về "Đang xử lý".
        if (phanHoi.getTrangThaiCapNhat() != null && !trangThai.laKetThuc()) {
            capNhatTrangThai(phanHoi.getTrangThaiCapNhat());
        }
    }

    /** Quá hạn khi chưa kết thúc mà đã qua ngày hạn xử lý. */
    public boolean quaHan() {
        LocalDate han = getHanXuLy();
        return han != null
                && !trangThai.laKetThuc()
                && LocalDate.now().isAfter(han);
    }

    public long soNgayTre() {
        if (!quaHan()) {
            return 0;
        }
        return java.time.temporal.ChronoUnit.DAYS.between(getHanXuLy(), LocalDate.now());
    }

    /** Một dòng gọn để in trong bảng danh sách. */
    public String dongTomTat() {
        return String.format("%-8s | %-14s | %-10s | %-22s | %-13s | %s",
                maYC,
                tenLoaiYeuCau(),
                ngayGui == null ? "?" : ngayGui.format(DINH_DANG_NGAY),
                nguoiGui == null ? "(chưa rõ)" : nguoiGui.getHoTen(),
                trangThai.getNhan(),
                nguoiXuLy == null ? "(chưa phân công)" : nguoiXuLy.getHoTen());
    }

    @Override
    public String toString() {
        return moTaChiTiet();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof YeuCau khac)) {
            return false;
        }
        return Objects.equals(maYC, khac.maYC);
    }

    @Override
    public int hashCode() {
        return Objects.hash(maYC);
    }
}
