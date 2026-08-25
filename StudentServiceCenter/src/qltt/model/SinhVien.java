package qltt.model;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Lớp con của {@link NguoiDung} — kết quả của chuyên biệt hoá NGUOI_DUNG.
 *
 * <p>Mã sinh viên chính là mã người dùng kế thừa từ lớp cha, nên ở đây chỉ cần
 * thêm các thuộc tính riêng: NgaySinh, GioiTinh, Lop, Khoa.
 *
 * <p>Theo quy tắc chuyển đổi số 3, quan hệ 1:N thì phía "1" giữ một
 * {@code List}: {@code dsYeuCau} cho quan hệ GUI và {@code dsPhieuMuon} cho
 * quan hệ DUOC_MUON_BOI (đã được khử N:M qua {@link PhieuMuon}).
 */
public class SinhVien extends NguoiDung {

    private static final DateTimeFormatter DINH_DANG_NGAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private LocalDate ngaySinh;
    private GioiTinh gioiTinh;
    private String lop;
    private String khoa;

    private final List<YeuCau> dsYeuCau = new ArrayList<>();
    private final List<PhieuMuon> dsPhieuMuon = new ArrayList<>();

    public SinhVien(String maSV, String hoTen, LocalDate ngaySinh, GioiTinh gioiTinh,
                    String lop, String khoa, String email, String soDienThoai) {
        super(maSV, hoTen, email, soDienThoai);
        this.ngaySinh = ngaySinh;
        this.gioiTinh = gioiTinh;
        this.lop = lop;
        this.khoa = khoa;
    }

    /** Bí danh cho {@code getMa()} — sinh viên dùng mã sinh viên làm mã người dùng. */
    public String getMaSV() {
        return getMa();
    }

    public LocalDate getNgaySinh() {
        return ngaySinh;
    }

    public void setNgaySinh(LocalDate ngaySinh) {
        this.ngaySinh = ngaySinh;
    }

    public GioiTinh getGioiTinh() {
        return gioiTinh;
    }

    public void setGioiTinh(GioiTinh gioiTinh) {
        this.gioiTinh = gioiTinh;
    }

    public String getLop() {
        return lop;
    }

    public void setLop(String lop) {
        this.lop = lop;
    }

    public String getKhoa() {
        return khoa;
    }

    public void setKhoa(String khoa) {
        this.khoa = khoa;
    }

    public List<YeuCau> getDsYeuCau() {
        return Collections.unmodifiableList(dsYeuCau);
    }

    public List<PhieuMuon> getDsPhieuMuon() {
        return Collections.unmodifiableList(dsPhieuMuon);
    }

    /** Gắn hai đầu của quan hệ GUI: sinh viên nhớ yêu cầu, yêu cầu nhớ người gửi. */
    public void guiYeuCau(YeuCau yeuCau) {
        if (yeuCau == null || dsYeuCau.contains(yeuCau)) {
            return;
        }
        dsYeuCau.add(yeuCau);
        yeuCau.setNguoiGui(this);
    }

    public void themPhieuMuon(PhieuMuon phieu) {
        if (phieu != null && !dsPhieuMuon.contains(phieu)) {
            dsPhieuMuon.add(phieu);
        }
    }

    /** Số thiết bị sinh viên đang giữ mà chưa trả. */
    public long soThietBiDangGiu() {
        return dsPhieuMuon.stream().filter(p -> !p.daTra()).count();
    }

    @Override
    public String vaiTro() {
        return "Sinh viên";
    }

    @Override
    public String hienThiThongTin() {
        return String.format("[%s] %s | %s | %s - %s | NS: %s | %s | %s",
                getMa(), getHoTen(), gioiTinh, lop, khoa,
                ngaySinh == null ? "?" : ngaySinh.format(DINH_DANG_NGAY),
                getEmail(), getSoDienThoai());
    }
}
