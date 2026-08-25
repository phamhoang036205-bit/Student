package qltt.service;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import qltt.model.CoMa;
import qltt.model.GiayTo;
import qltt.model.HocVu;
import qltt.model.LoaiYeuCau;
import qltt.model.MuonThietBi;
import qltt.model.NhanVien;
import qltt.model.PhanHoi;
import qltt.model.PhieuMuon;
import qltt.model.SinhVien;
import qltt.model.ThietBi;
import qltt.model.TrangThaiYeuCau;
import qltt.model.YeuCau;
import qltt.repo.InMemoryRepository;
import qltt.repo.Repository;

/**
 * Tầng nghiệp vụ của trung tâm dịch vụ sinh viên. Giao diện console chỉ nhận
 * dữ liệu vào rồi gọi các phương thức ở đây; toàn bộ quy tắc kiểm tra nằm gọn
 * trong lớp này.
 */
public class TrungTamService {

    private final Repository<SinhVien> khoSinhVien = new InMemoryRepository<>("Sinh viên");
    private final Repository<NhanVien> khoNhanVien = new InMemoryRepository<>("Nhân viên");
    private final Repository<LoaiYeuCau> khoLoai = new InMemoryRepository<>("Loại yêu cầu");
    private final Repository<ThietBi> khoThietBi = new InMemoryRepository<>("Thiết bị");
    private final Repository<YeuCau> khoYeuCau = new InMemoryRepository<>("Yêu cầu");
    private final Repository<PhanHoi> khoPhanHoi = new InMemoryRepository<>("Phản hồi");
    private final Repository<PhieuMuon> khoPhieuMuon = new InMemoryRepository<>("Phiếu mượn");

    // ==================== Truy cập kho ====================

    public Repository<SinhVien> khoSinhVien() {
        return khoSinhVien;
    }

    public Repository<NhanVien> khoNhanVien() {
        return khoNhanVien;
    }

    public Repository<LoaiYeuCau> khoLoai() {
        return khoLoai;
    }

    public Repository<ThietBi> khoThietBi() {
        return khoThietBi;
    }

    public Repository<YeuCau> khoYeuCau() {
        return khoYeuCau;
    }

    public Repository<PhanHoi> khoPhanHoi() {
        return khoPhanHoi;
    }

    public Repository<PhieuMuon> khoPhieuMuon() {
        return khoPhieuMuon;
    }

    // ==================== Sinh mã tự động ====================

    /** Sinh mã dạng TIENTO + số thứ tự 3 chữ số, tiếp nối mã lớn nhất đang có. */
    public String sinhMa(String tienTo, Repository<? extends CoMa> kho) {
        int lonNhat = 0;
        for (CoMa x : kho.tatCa()) {
            String ma = x.getMa();
            if (ma != null && ma.startsWith(tienTo)) {
                try {
                    lonNhat = Math.max(lonNhat, Integer.parseInt(ma.substring(tienTo.length())));
                } catch (NumberFormatException bqua) {
                    // mã không theo khuôn số thứ tự, bỏ qua khi tính mã kế tiếp
                }
            }
        }
        return tienTo + String.format("%03d", lonNhat + 1);
    }

    // ==================== Danh mục ====================

    public void themSinhVien(SinhVien sv) throws NghiepVuException {
        if (!khoSinhVien.them(sv)) {
            throw new NghiepVuException("Mã sinh viên " + sv.getMa() + " đã tồn tại.");
        }
    }

    public void themNhanVien(NhanVien nv) throws NghiepVuException {
        if (!khoNhanVien.them(nv)) {
            throw new NghiepVuException("Mã nhân viên " + nv.getMa() + " đã tồn tại.");
        }
    }

    public void themLoaiYeuCau(LoaiYeuCau loai) throws NghiepVuException {
        if (!khoLoai.them(loai)) {
            throw new NghiepVuException("Mã loại " + loai.getMa() + " đã tồn tại.");
        }
    }

    public void themThietBi(ThietBi tb) throws NghiepVuException {
        if (!khoThietBi.them(tb)) {
            throw new NghiepVuException("Mã thiết bị " + tb.getMa() + " đã tồn tại.");
        }
    }

    public void xoaSinhVien(String maSV) throws NghiepVuException {
        SinhVien sv = laySinhVien(maSV);
        if (!sv.getDsYeuCau().isEmpty()) {
            throw new NghiepVuException(String.format(
                    "Không thể xoá %s: sinh viên còn %d yêu cầu trong hệ thống.",
                    maSV, sv.getDsYeuCau().size()));
        }
        khoSinhVien.xoa(maSV);
    }

    public void xoaNhanVien(String maNV) throws NghiepVuException {
        NhanVien nv = layNhanVien(maNV);
        if (nv.soViecDangLam() > 0) {
            throw new NghiepVuException(String.format(
                    "Không thể xoá %s: nhân viên còn %d việc chưa xong.", maNV, nv.soViecDangLam()));
        }
        khoNhanVien.xoa(maNV);
    }

    public void xoaThietBi(String maTB) throws NghiepVuException {
        ThietBi tb = layThietBi(maTB);
        if (tb.phieuDangMo() != null) {
            throw new NghiepVuException("Không thể xoá " + maTB + ": thiết bị đang được cho mượn.");
        }
        khoThietBi.xoa(maTB);
    }

    public void xoaLoaiYeuCau(String maLoai) throws NghiepVuException {
        LoaiYeuCau loai = layLoai(maLoai);
        if (!loai.getDsYeuCau().isEmpty()) {
            throw new NghiepVuException(String.format(
                    "Không thể xoá %s: còn %d yêu cầu thuộc loại này.",
                    maLoai, loai.getDsYeuCau().size()));
        }
        khoLoai.xoa(maLoai);
    }

    // ==================== Tra cứu có kiểm tra ====================

    public SinhVien laySinhVien(String maSV) throws NghiepVuException {
        return khoSinhVien.tim(maSV)
                .orElseThrow(() -> new NghiepVuException("Không tìm thấy sinh viên " + maSV));
    }

    public NhanVien layNhanVien(String maNV) throws NghiepVuException {
        return khoNhanVien.tim(maNV)
                .orElseThrow(() -> new NghiepVuException("Không tìm thấy nhân viên " + maNV));
    }

    public LoaiYeuCau layLoai(String maLoai) throws NghiepVuException {
        return khoLoai.tim(maLoai)
                .orElseThrow(() -> new NghiepVuException("Không tìm thấy loại yêu cầu " + maLoai));
    }

    public ThietBi layThietBi(String maTB) throws NghiepVuException {
        return khoThietBi.tim(maTB)
                .orElseThrow(() -> new NghiepVuException("Không tìm thấy thiết bị " + maTB));
    }

    public YeuCau layYeuCau(String maYC) throws NghiepVuException {
        return khoYeuCau.tim(maYC)
                .orElseThrow(() -> new NghiepVuException("Không tìm thấy yêu cầu " + maYC));
    }

    public PhieuMuon layPhieuMuon(String maPhieu) throws NghiepVuException {
        return khoPhieuMuon.tim(maPhieu)
                .orElseThrow(() -> new NghiepVuException("Không tìm thấy phiếu mượn " + maPhieu));
    }

    // ==================== Gửi yêu cầu ====================

    public HocVu guiYeuCauHocVu(String maSV, String maLoai, String noiDung,
                                String monHoc, String hocKy) throws NghiepVuException {
        SinhVien sv = laySinhVien(maSV);
        LoaiYeuCau loai = layLoai(maLoai);
        HocVu yc = new HocVu(sinhMa("YC", khoYeuCau), LocalDate.now(), noiDung, loai, monHoc, hocKy);
        dangKyYeuCau(sv, yc);
        return yc;
    }

    public GiayTo guiYeuCauGiayTo(String maSV, String maLoai, String noiDung,
                                  String loaiGiay, int soBan) throws NghiepVuException {
        SinhVien sv = laySinhVien(maSV);
        LoaiYeuCau loai = layLoai(maLoai);
        GiayTo yc = new GiayTo(sinhMa("YC", khoYeuCau), LocalDate.now(), noiDung, loai, loaiGiay, soBan);
        dangKyYeuCau(sv, yc);
        return yc;
    }

    public MuonThietBi guiYeuCauMuonThietBi(String maSV, String maLoai, String noiDung,
                                            LocalDate ngayMuon, LocalDate ngayTra)
            throws NghiepVuException {
        if (ngayMuon != null && ngayTra != null && ngayTra.isBefore(ngayMuon)) {
            throw new NghiepVuException("Ngày trả dự kiến không được trước ngày mượn.");
        }
        SinhVien sv = laySinhVien(maSV);
        LoaiYeuCau loai = layLoai(maLoai);
        MuonThietBi yc = new MuonThietBi(sinhMa("YC", khoYeuCau), LocalDate.now(), noiDung, loai,
                ngayMuon, ngayTra);
        dangKyYeuCau(sv, yc);
        return yc;
    }

    /** Dùng chung cho cả ba loại: lưu vào kho và gắn hai quan hệ GUI, THUOC_LOAI. */
    private void dangKyYeuCau(SinhVien sv, YeuCau yc) {
        khoYeuCau.them(yc);
        sv.guiYeuCau(yc);
        if (yc.getLoai() != null) {
            yc.getLoai().themYeuCau(yc);
        }
    }

    // ==================== Phân công ====================

    /**
     * Phân công nhân viên xử lý yêu cầu. Chỉ thành công khi bộ phận của nhân
     * viên phù hợp với loại yêu cầu — đây là chỗ phương thức đa hình
     * {@code coTheXuLy()} được dùng.
     */
    public void phanCong(String maYC, String maNV) throws NghiepVuException {
        YeuCau yc = layYeuCau(maYC);
        NhanVien nv = layNhanVien(maNV);

        if (yc.getTrangThai().laKetThuc()) {
            throw new NghiepVuException(String.format(
                    "Yêu cầu %s đã ở trạng thái \"%s\", không thể phân công lại.",
                    maYC, yc.getTrangThai().getNhan()));
        }
        if (!nv.coTheXuLy(yc)) {
            throw new NghiepVuException(String.format(
                    "%s (%s) không xử lý được yêu cầu loại \"%s\" — %s nhận %s.",
                    nv.getHoTen(), nv.getBoPhan(), yc.tenLoaiYeuCau(),
                    nv.getBoPhan(), nv.phamViXuLy()));
        }

        nv.nhanXuLy(yc);
        yc.capNhatTrangThai(TrangThaiYeuCau.DANG_XU_LY);
    }

    /** Gợi ý những nhân viên đủ điều kiện xử lý một yêu cầu, ít việc nhất trước. */
    public List<NhanVien> nhanVienPhuHop(YeuCau yc) {
        return khoNhanVien.loc(nv -> nv.coTheXuLy(yc)).stream()
                .sorted(Comparator.comparingLong(NhanVien::soViecDangLam))
                .collect(Collectors.toList());
    }

    // ==================== Phản hồi ====================

    public PhanHoi taoPhanHoi(String maYC, String maNV, String noiDung,
                              TrangThaiYeuCau trangThaiMoi) throws NghiepVuException {
        YeuCau yc = layYeuCau(maYC);
        NhanVien nv = layNhanVien(maNV);

        if (yc.getNguoiXuLy() == null) {
            throw new NghiepVuException(
                    "Yêu cầu " + maYC + " chưa được phân công, hãy phân công trước khi phản hồi.");
        }
        if (!yc.getNguoiXuLy().equals(nv)) {
            throw new NghiepVuException(String.format(
                    "Yêu cầu %s do %s phụ trách, %s không thể phản hồi.",
                    maYC, yc.getNguoiXuLy().getHoTen(), nv.getHoTen()));
        }
        if (noiDung == null || noiDung.isBlank()) {
            throw new NghiepVuException("Nội dung phản hồi không được để trống.");
        }

        PhanHoi ph = new PhanHoi(sinhMa("PH", khoPhanHoi), LocalDate.now(), noiDung,
                trangThaiMoi, yc, nv);
        khoPhanHoi.them(ph);
        yc.themPhanHoi(ph);
        nv.themPhanHoi(ph);
        return ph;
    }

    // ==================== Mượn / trả thiết bị ====================

    /**
     * Cấp một thiết bị cho yêu cầu mượn thiết bị — tạo {@link PhieuMuon},
     * là hiện thực của class trung gian khử quan hệ N:M.
     */
    public PhieuMuon capThietBi(String maYC, String maTB) throws NghiepVuException {
        YeuCau yc = layYeuCau(maYC);
        if (!(yc instanceof MuonThietBi ycMuon)) {
            throw new NghiepVuException(String.format(
                    "Yêu cầu %s là loại \"%s\", không phải yêu cầu mượn thiết bị.",
                    maYC, yc.tenLoaiYeuCau()));
        }
        if (yc.getTrangThai() == TrangThaiYeuCau.TU_CHOI) {
            throw new NghiepVuException("Yêu cầu " + maYC + " đã bị từ chối.");
        }

        ThietBi tb = layThietBi(maTB);
        if (!tb.khaDung()) {
            throw new NghiepVuException(String.format(
                    "Thiết bị %s (%s) đang ở tình trạng \"%s\", không thể cho mượn.",
                    tb.getMa(), tb.getTenTB(), tb.getTinhTrang().getNhan()));
        }

        SinhVien sv = ycMuon.getNguoiGui();
        if (sv == null) {
            throw new NghiepVuException("Yêu cầu " + maYC + " chưa xác định được người gửi.");
        }

        LocalDate ngayMuon = ycMuon.getNgayMuonDuKien() == null
                ? LocalDate.now() : ycMuon.getNgayMuonDuKien();
        LocalDate ngayTra = ycMuon.getNgayTraDuKien() == null
                ? ngayMuon.plusDays(7) : ycMuon.getNgayTraDuKien();

        PhieuMuon phieu = new PhieuMuon(sinhMa("PM", khoPhieuMuon), tb, sv, ycMuon, ngayMuon, ngayTra);
        khoPhieuMuon.them(phieu);

        // Gắn cả bốn đầu của quan hệ đã khử
        tb.themPhieuMuon(phieu);
        sv.themPhieuMuon(phieu);
        ycMuon.themPhieuMuon(phieu);
        tb.danhDauDangMuon();

        return phieu;
    }

    public PhieuMuon traThietBi(String maPhieu) throws NghiepVuException {
        PhieuMuon phieu = layPhieuMuon(maPhieu);
        if (phieu.daTra()) {
            throw new NghiepVuException(String.format(
                    "Phiếu %s đã được trả ngày %s.", maPhieu, phieu.getNgayTraThucTe()));
        }
        phieu.setNgayTraThucTe(LocalDate.now());
        if (phieu.getThietBi() != null) {
            phieu.getThietBi().danhDauTraVe();
        }
        return phieu;
    }

    public void doiTinhTrangThietBi(String maTB, qltt.model.TinhTrangThietBi tinhTrang)
            throws NghiepVuException {
        ThietBi tb = layThietBi(maTB);
        if (tb.phieuDangMo() != null && tinhTrang != qltt.model.TinhTrangThietBi.DANG_MUON) {
            throw new NghiepVuException(
                    "Thiết bị đang có phiếu mượn chưa trả, hãy nhận trả thiết bị trước.");
        }
        tb.setTinhTrang(tinhTrang);
    }

    // ==================== Tra cứu & thống kê ====================

    public List<YeuCau> yeuCauTheoTrangThai(TrangThaiYeuCau trangThai) {
        return khoYeuCau.loc(yc -> yc.getTrangThai() == trangThai);
    }

    public List<YeuCau> yeuCauCuaSinhVien(String maSV) throws NghiepVuException {
        return List.copyOf(laySinhVien(maSV).getDsYeuCau());
    }

    public List<YeuCau> yeuCauQuaHan() {
        return khoYeuCau.loc(YeuCau::quaHan).stream()
                .sorted(Comparator.comparingLong(YeuCau::soNgayTre).reversed())
                .collect(Collectors.toList());
    }

    public List<YeuCau> yeuCauChuaPhanCong() {
        return khoYeuCau.loc(yc -> yc.getNguoiXuLy() == null && !yc.getTrangThai().laKetThuc());
    }

    public List<PhieuMuon> phieuChuaTra() {
        return khoPhieuMuon.loc(p -> !p.daTra());
    }

    public List<PhieuMuon> phieuTreHan() {
        return khoPhieuMuon.loc(PhieuMuon::treHan);
    }

    public List<ThietBi> thietBiKhaDung() {
        return khoThietBi.loc(ThietBi::khaDung);
    }

    /** Đếm số yêu cầu theo từng trạng thái, giữ đúng thứ tự khai báo enum. */
    public Map<TrangThaiYeuCau, Long> thongKeTheoTrangThai() {
        Map<TrangThaiYeuCau, Long> ketQua = new LinkedHashMap<>();
        for (TrangThaiYeuCau tt : TrangThaiYeuCau.values()) {
            ketQua.put(tt, (long) yeuCauTheoTrangThai(tt).size());
        }
        return ketQua;
    }

    /** Đếm số yêu cầu theo từng loại yêu cầu cụ thể (Học vụ / Giấy tờ / Mượn thiết bị). */
    public Map<String, Long> thongKeTheoLoai() {
        return khoYeuCau.tatCa().stream().collect(Collectors.groupingBy(
                YeuCau::tenLoaiYeuCau, LinkedHashMap::new, Collectors.counting()));
    }

    /** Khối lượng công việc của từng nhân viên: đang làm / tổng đã nhận. */
    public Map<NhanVien, long[]> thongKeTheoNhanVien() {
        Map<NhanVien, long[]> ketQua = new LinkedHashMap<>();
        for (NhanVien nv : khoNhanVien.tatCa()) {
            ketQua.put(nv, new long[] { nv.soViecDangLam(), nv.getDsYeuCau().size() });
        }
        return ketQua;
    }

    public Optional<NhanVien> nhanVienNhieuViecNhat() {
        return khoNhanVien.tatCa().stream()
                .max(Comparator.comparingInt(nv -> nv.getDsYeuCau().size()));
    }

    public boolean rong() {
        return khoSinhVien.soLuong() == 0
                && khoNhanVien.soLuong() == 0
                && khoThietBi.soLuong() == 0
                && khoLoai.soLuong() == 0
                && khoYeuCau.soLuong() == 0;
    }

    public void xoaToanBoDuLieu() {
        khoPhieuMuon.xoaTatCa();
        khoPhanHoi.xoaTatCa();
        khoYeuCau.xoaTatCa();
        khoThietBi.xoaTatCa();
        khoLoai.xoaTatCa();
        khoNhanVien.xoaTatCa();
        khoSinhVien.xoaTatCa();
    }
}
