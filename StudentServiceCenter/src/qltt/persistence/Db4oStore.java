package qltt.persistence;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.db4o.ObjectSet;
import com.db4o.Db4oEmbedded;
import com.db4o.EmbeddedObjectContainer;
import com.db4o.config.EmbeddedConfiguration;
import com.db4o.ext.Db4oException;

import qltt.model.GiayTo;
import qltt.model.GioiTinh;
import qltt.model.HanhChinh;
import qltt.model.HoTroKyThuat;
import qltt.model.HocVu;
import qltt.model.LoaiYeuCau;
import qltt.model.MuonThietBi;
import qltt.model.NhanVien;
import qltt.model.PhanHoi;
import qltt.model.PhieuMuon;
import qltt.model.SinhVien;
import qltt.model.ThietBi;
import qltt.model.TinhTrangThietBi;
import qltt.model.TrangThaiYeuCau;
import qltt.model.YeuCau;
import qltt.service.TrungTamService;

/**
 * Lưu và nạp toàn bộ dữ liệu vào một file db4o cục bộ.
 *
 * <p>db4o là cơ sở dữ liệu hướng đối tượng: về nguyên tắc có thể {@code store()}
 * thẳng các đối tượng {@code SinhVien}, {@code YeuCau}... Nhưng các lớp mô hình
 * ở đây tham chiếu vòng qua lại (sinh viên giữ danh sách yêu cầu, yêu cầu giữ
 * lại sinh viên gửi...), nên lưu trực tiếp sẽ phụ thuộc vào độ sâu duyệt đồ thị
 * mặc định của db4o và dễ vỡ khi đồ thị thay đổi. Để chắc chắn và dễ kiểm soát,
 * lớp này lưu mỗi thực thể thành một <b>bản ghi phẳng</b> nội bộ (giống cách
 * {@link MongoStore} dùng {@code Document}): tham chiếu giữa các đối tượng được
 * ghi lại bằng <b>mã</b> rồi nối lại khi nạp, theo đúng thứ tự phụ thuộc: loại →
 * sinh viên → nhân viên → thiết bị → yêu cầu → phản hồi → phiếu mượn.
 */
public class Db4oStore implements KhoLuuTru {

    // ==================== Bản ghi phẳng ====================
    // Mỗi lớp tương ứng một "collection" trong MongoStore. Trường "ma" luôn là
    // khoá chính, dùng để db4o lập chỉ mục truy vấn và để nối quan hệ khi nạp.

    private static class BanGhiLoai {
        String ma;
        String tenLoai;
        String moTa;
    }

    private static class BanGhiSinhVien {
        String ma;
        String hoTen;
        LocalDate ngaySinh;
        String gioiTinh;
        String lop;
        String khoa;
        String email;
        String soDienThoai;
    }

    private static class BanGhiNhanVien {
        String ma;
        String kieu;
        String hoTen;
        String boPhan;
        String email;
        String soDienThoai;
    }

    private static class BanGhiThietBi {
        String ma;
        String tenTB;
        String loaiTB;
        String tinhTrang;
    }

    private static class BanGhiYeuCau {
        String ma;
        String kieu;
        LocalDate ngayGui;
        String noiDung;
        String trangThai;
        LocalDate hanXuLy;
        String maSinhVien;
        String maNhanVien;
        String maLoai;
        // HocVu
        String monHocLienQuan;
        String hocKy;
        // GiayTo
        String loaiGiay;
        int soBanCan;
        // MuonThietBi
        LocalDate ngayMuonDuKien;
        LocalDate ngayTraDuKien;
    }

    private static class BanGhiPhanHoi {
        String ma;
        LocalDate ngayPH;
        String noiDungPhanHoi;
        String trangThaiCapNhat;
        String maYeuCau;
        String maNhanVien;
    }

    private static class BanGhiPhieuMuon {
        String ma;
        String maThietBi;
        String maSinhVien;
        String maYeuCau;
        LocalDate ngayMuon;
        LocalDate ngayTraDuKien;
        LocalDate ngayTraThucTe;
    }

    private final String duongDanFile;
    private final EmbeddedObjectContainer db;

    /**
     * Mở (hoặc tạo mới) file db4o tại {@code duongDanFile}.
     *
     * @throws LuuTruException nếu không mở được file (đang bị tiến trình khác khoá,
     *                         không có quyền ghi, đường dẫn không hợp lệ...)
     */
    public Db4oStore(String duongDanFile) throws LuuTruException {
        this.duongDanFile = duongDanFile;
        try {
            EmbeddedConfiguration caiDat = Db4oEmbedded.newConfiguration();
            // Mỗi bản ghi được thay thế nguyên vẹn khi lưu lại (xem thayThe()), nên
            // không cần db4o dò các trường lồng NGOẠI TRỪ LocalDate: nó là một object
            // (chứa year/month/day riêng), không phải kiểu nguyên thuỷ, nên cần sâu 2
            // cấp mới activate được nội dung bên trong — sâu 1 chỉ trả về LocalDate
            // rỗng (0001-01-00), khiến mọi ngày tháng đọc lại đều sai.
            caiDat.common().activationDepth(2);
            caiDat.common().updateDepth(2);
            this.db = Db4oEmbedded.openFile(caiDat, duongDanFile);
        } catch (RuntimeException loi) {
            throw new LuuTruException("Không mở được file db4o tại " + duongDanFile
                    + " — " + loi.getMessage(), loi);
        }
    }

    /** Chuỗi mô tả nguồn dữ liệu để in ra menu. */
    @Override
    public String moTaNguon() {
        return "db4o: " + duongDanFile;
    }

    @Override
    public boolean coDuLieu() throws LuuTruException {
        try {
            return !truyVan(BanGhiSinhVien.class).isEmpty();
        } catch (Db4oException loi) {
            throw new LuuTruException("Không đọc được file db4o", loi);
        }
    }

    /** Số bản ghi của từng loại thực thể, dùng cho chức năng xem trạng thái kho. */
    @Override
    public Map<String, Long> demTungCollection() throws LuuTruException {
        Map<String, Long> ketQua = new java.util.LinkedHashMap<>();
        try {
            ketQua.put("loai", (long) truyVan(BanGhiLoai.class).size());
            ketQua.put("sinhvien", (long) truyVan(BanGhiSinhVien.class).size());
            ketQua.put("nhanvien", (long) truyVan(BanGhiNhanVien.class).size());
            ketQua.put("thietbi", (long) truyVan(BanGhiThietBi.class).size());
            ketQua.put("yeucau", (long) truyVan(BanGhiYeuCau.class).size());
            ketQua.put("phanhoi", (long) truyVan(BanGhiPhanHoi.class).size());
            ketQua.put("phieumuon", (long) truyVan(BanGhiPhieuMuon.class).size());
        } catch (Db4oException loi) {
            throw new LuuTruException("Không đếm được số bản ghi", loi);
        }
        return ketQua;
    }

    // ==================== LƯU ====================

    @Override
    public void luu(TrungTamService tt) throws LuuTruException {
        try {
            List<BanGhiLoai> dLoai = new ArrayList<>();
            for (LoaiYeuCau x : tt.khoLoai().tatCa()) {
                BanGhiLoai b = new BanGhiLoai();
                b.ma = x.getMa();
                b.tenLoai = x.getTenLoai();
                b.moTa = x.getMoTa();
                dLoai.add(b);
            }
            thayThe(BanGhiLoai.class, dLoai);

            List<BanGhiSinhVien> dSV = new ArrayList<>();
            for (SinhVien x : tt.khoSinhVien().tatCa()) {
                BanGhiSinhVien b = new BanGhiSinhVien();
                b.ma = x.getMa();
                b.hoTen = x.getHoTen();
                b.ngaySinh = x.getNgaySinh();
                b.gioiTinh = ten(x.getGioiTinh());
                b.lop = x.getLop();
                b.khoa = x.getKhoa();
                b.email = x.getEmail();
                b.soDienThoai = x.getSoDienThoai();
                dSV.add(b);
            }
            thayThe(BanGhiSinhVien.class, dSV);

            List<BanGhiNhanVien> dNV = new ArrayList<>();
            for (NhanVien x : tt.khoNhanVien().tatCa()) {
                BanGhiNhanVien b = new BanGhiNhanVien();
                b.ma = x.getMa();
                b.kieu = x instanceof HoTroKyThuat ? "HTKT" : "HC";
                b.hoTen = x.getHoTen();
                b.boPhan = x.getBoPhan();
                b.email = x.getEmail();
                b.soDienThoai = x.getSoDienThoai();
                dNV.add(b);
            }
            thayThe(BanGhiNhanVien.class, dNV);

            List<BanGhiThietBi> dTB = new ArrayList<>();
            for (ThietBi x : tt.khoThietBi().tatCa()) {
                BanGhiThietBi b = new BanGhiThietBi();
                b.ma = x.getMa();
                b.tenTB = x.getTenTB();
                b.loaiTB = x.getLoaiTB();
                b.tinhTrang = ten(x.getTinhTrang());
                dTB.add(b);
            }
            thayThe(BanGhiThietBi.class, dTB);

            List<BanGhiYeuCau> dYC = new ArrayList<>();
            for (YeuCau x : tt.khoYeuCau().tatCa()) {
                BanGhiYeuCau b = new BanGhiYeuCau();
                b.ma = x.getMa();
                b.ngayGui = x.getNgayGui();
                b.noiDung = x.getNoiDung();
                b.trangThai = ten(x.getTrangThai());
                b.hanXuLy = x.getHanXuLy();
                b.maSinhVien = x.getNguoiGui() == null ? null : x.getNguoiGui().getMa();
                b.maNhanVien = x.getNguoiXuLy() == null ? null : x.getNguoiXuLy().getMa();
                b.maLoai = x.getLoai() == null ? null : x.getLoai().getMa();

                if (x instanceof HocVu hv) {
                    b.kieu = "HOCVU";
                    b.monHocLienQuan = hv.getMonHocLienQuan();
                    b.hocKy = hv.getHocKy();
                } else if (x instanceof GiayTo gt) {
                    b.kieu = "GIAYTO";
                    b.loaiGiay = gt.getLoaiGiay();
                    b.soBanCan = gt.getSoBanCan();
                } else if (x instanceof MuonThietBi mtb) {
                    b.kieu = "MUONTB";
                    b.ngayMuonDuKien = mtb.getNgayMuonDuKien();
                    b.ngayTraDuKien = mtb.getNgayTraDuKien();
                } else {
                    // Cùng lý do như MongoStore.luu(): báo lỗi rõ ràng ngay khi
                    // có lớp con thứ tư chưa được hỗ trợ, thay vì bỏ sót âm thầm.
                    throw new LuuTruException("Chưa hỗ trợ lưu loại yêu cầu "
                            + x.getClass().getSimpleName()
                            + " — cần bổ sung nhánh tương ứng trong Db4oStore.luu().");
                }
                dYC.add(b);
            }
            thayThe(BanGhiYeuCau.class, dYC);

            List<BanGhiPhanHoi> dPH = new ArrayList<>();
            for (PhanHoi x : tt.khoPhanHoi().tatCa()) {
                BanGhiPhanHoi b = new BanGhiPhanHoi();
                b.ma = x.getMa();
                b.ngayPH = x.getNgayPH();
                b.noiDungPhanHoi = x.getNoiDungPhanHoi();
                b.trangThaiCapNhat = x.getTrangThaiCapNhat() == null ? null : x.getTrangThaiCapNhat().name();
                b.maYeuCau = x.getYeuCau() == null ? null : x.getYeuCau().getMa();
                b.maNhanVien = x.getNguoiPhanHoi() == null ? null : x.getNguoiPhanHoi().getMa();
                dPH.add(b);
            }
            thayThe(BanGhiPhanHoi.class, dPH);

            List<BanGhiPhieuMuon> dPM = new ArrayList<>();
            for (PhieuMuon x : tt.khoPhieuMuon().tatCa()) {
                BanGhiPhieuMuon b = new BanGhiPhieuMuon();
                b.ma = x.getMa();
                b.maThietBi = x.getThietBi() == null ? null : x.getThietBi().getMa();
                b.maSinhVien = x.getSinhVien() == null ? null : x.getSinhVien().getMa();
                b.maYeuCau = x.getYeuCau() == null ? null : x.getYeuCau().getMa();
                b.ngayMuon = x.getNgayMuon();
                b.ngayTraDuKien = x.getNgayTraDuKien();
                b.ngayTraThucTe = x.getNgayTraThucTe();
                dPM.add(b);
            }
            thayThe(BanGhiPhieuMuon.class, dPM);

            db.commit();
        } catch (Db4oException loi) {
            db.rollback();
            throw new LuuTruException("Lưu dữ liệu vào db4o thất bại — " + loi.getMessage(), loi);
        }
    }

    /**
     * Xoá sạch toàn bộ bản ghi cũ của một loại rồi lưu lại danh sách mới.
     *
     * <p>Không cần kỹ thuật đổi tên collection nguyên tử như
     * {@link MongoStore#thayThe}: cả thao tác xoá và ghi ở đây nằm trong cùng
     * một transaction db4o, {@link #luu} chỉ {@code commit()} sau khi mọi loại
     * bản ghi đã ghi xong — hỏng giữa chừng thì {@code rollback()} lùi lại toàn
     * bộ, không có trạng thái nửa vời.
     */
    private <T> void thayThe(Class<T> lop, List<T> banGhiMoi) {
        for (T cu : truyVan(lop)) {
            db.delete(cu);
        }
        for (T moi : banGhiMoi) {
            db.store(moi);
        }
    }

    private <T> List<T> truyVan(Class<T> lop) {
        ObjectSet<T> ketQua = db.query(lop);
        return new ArrayList<>(ketQua);
    }

    // ==================== NẠP ====================

    /**
     * Nạp toàn bộ dữ liệu từ db4o vào {@code tt}.
     *
     * <p>Cùng nguyên tắc với {@link MongoStore#nap}: dựng vào một
     * {@link TrungTamService} tạm trước, chỉ khi đọc trót lọt mới thay thế dữ
     * liệu đang dùng.
     */
    @Override
    public void nap(TrungTamService tt) throws LuuTruException {
        TrungTamService tam = new TrungTamService();
        napVao(tam);
        tt.thayToanBoBang(tam);
    }

    private void napVao(TrungTamService tt) throws LuuTruException {
        try {
            Map<String, LoaiYeuCau> bangLoai = new HashMap<>();
            for (BanGhiLoai b : truyVan(BanGhiLoai.class)) {
                LoaiYeuCau x = new LoaiYeuCau(b.ma, b.tenLoai, b.moTa);
                tt.khoLoai().them(x);
                bangLoai.put(x.getMa(), x);
            }

            Map<String, SinhVien> bangSV = new HashMap<>();
            for (BanGhiSinhVien b : truyVan(BanGhiSinhVien.class)) {
                SinhVien x = new SinhVien(b.ma, b.hoTen, b.ngaySinh,
                        hang(GioiTinh.class, b.gioiTinh, GioiTinh.KHAC),
                        b.lop, b.khoa, b.email, b.soDienThoai);
                tt.khoSinhVien().them(x);
                bangSV.put(x.getMa(), x);
            }

            Map<String, NhanVien> bangNV = new HashMap<>();
            for (BanGhiNhanVien b : truyVan(BanGhiNhanVien.class)) {
                NhanVien x = "HTKT".equals(b.kieu)
                        ? new HoTroKyThuat(b.ma, b.hoTen, b.email, b.soDienThoai)
                        : new HanhChinh(b.ma, b.hoTen, b.email, b.soDienThoai);
                tt.khoNhanVien().them(x);
                bangNV.put(b.ma, x);
            }

            Map<String, ThietBi> bangTB = new HashMap<>();
            for (BanGhiThietBi b : truyVan(BanGhiThietBi.class)) {
                ThietBi x = new ThietBi(b.ma, b.tenTB, b.loaiTB,
                        hang(TinhTrangThietBi.class, b.tinhTrang, TinhTrangThietBi.CON_DUNG));
                tt.khoThietBi().them(x);
                bangTB.put(x.getMa(), x);
            }

            // Trạng thái yêu cầu được giữ riêng và áp lại ở cuối, vì themPhanHoi()
            // sẽ ghi đè trạng thái theo phản hồi cuối cùng — giống MongoStore.
            Map<String, TrangThaiYeuCau> trangThaiGoc = new HashMap<>();
            Map<String, YeuCau> bangYC = new HashMap<>();
            for (BanGhiYeuCau b : truyVan(BanGhiYeuCau.class)) {
                LoaiYeuCau loai = bangLoai.get(b.maLoai);

                YeuCau x = switch (String.valueOf(b.kieu)) {
                    case "HOCVU" -> new HocVu(b.ma, b.ngayGui, b.noiDung, loai,
                            b.monHocLienQuan, b.hocKy);
                    case "GIAYTO" -> new GiayTo(b.ma, b.ngayGui, b.noiDung, loai,
                            b.loaiGiay, b.soBanCan <= 0 ? 1 : b.soBanCan);
                    default -> new MuonThietBi(b.ma, b.ngayGui, b.noiDung, loai,
                            b.ngayMuonDuKien, b.ngayTraDuKien);
                };
                x.setHanXuLy(b.hanXuLy);
                tt.khoYeuCau().them(x);
                bangYC.put(b.ma, x);
                trangThaiGoc.put(b.ma, hang(TrangThaiYeuCau.class, b.trangThai, TrangThaiYeuCau.CHO_XU_LY));

                if (loai != null) {
                    loai.themYeuCau(x);
                }
                SinhVien sv = bangSV.get(b.maSinhVien);
                if (sv != null) {
                    sv.guiYeuCau(x);
                }
                NhanVien nv = bangNV.get(b.maNhanVien);
                if (nv != null) {
                    nv.nhanXuLy(x);
                }
            }

            for (BanGhiPhanHoi b : truyVan(BanGhiPhanHoi.class)) {
                YeuCau yc = bangYC.get(b.maYeuCau);
                NhanVien nv = bangNV.get(b.maNhanVien);
                PhanHoi x = new PhanHoi(b.ma, b.ngayPH, b.noiDungPhanHoi,
                        hang(TrangThaiYeuCau.class, b.trangThaiCapNhat, null), yc, nv);
                tt.khoPhanHoi().them(x);
                if (yc != null) {
                    yc.themPhanHoi(x);
                }
                if (nv != null) {
                    nv.themPhanHoi(x);
                }
            }

            for (BanGhiPhieuMuon b : truyVan(BanGhiPhieuMuon.class)) {
                YeuCau yc = bangYC.get(b.maYeuCau);
                if (!(yc instanceof MuonThietBi ycMuon)) {
                    continue;
                }
                ThietBi tb = bangTB.get(b.maThietBi);
                SinhVien sv = bangSV.get(b.maSinhVien);
                PhieuMuon x = new PhieuMuon(b.ma, tb, sv, ycMuon, b.ngayMuon, b.ngayTraDuKien);
                x.setNgayTraThucTe(b.ngayTraThucTe);
                tt.khoPhieuMuon().them(x);
                if (tb != null) {
                    tb.themPhieuMuon(x);
                }
                if (sv != null) {
                    sv.themPhieuMuon(x);
                }
                ycMuon.themPhieuMuon(x);
            }

            // Áp lại trạng thái đã lưu, sau khi mọi phản hồi đã được gắn — bản
            // ghi mồ côi (mã lệch bảng) bị bỏ qua thay vì làm hỏng cả lần nạp.
            trangThaiGoc.forEach((ma, tt2) -> {
                YeuCau yc = bangYC.get(ma);
                if (yc != null) {
                    yc.capNhatTrangThai(tt2);
                }
            });
        } catch (Db4oException | IllegalArgumentException loi) {
            throw new LuuTruException("Nạp dữ liệu từ db4o thất bại — " + loi.getMessage(), loi);
        }
    }

    /** Xoá sạch mọi bản ghi trong file db4o này. */
    @Override
    public void xoaSachDatabase() throws LuuTruException {
        try {
            thayThe(BanGhiLoai.class, List.of());
            thayThe(BanGhiSinhVien.class, List.of());
            thayThe(BanGhiNhanVien.class, List.of());
            thayThe(BanGhiThietBi.class, List.of());
            thayThe(BanGhiYeuCau.class, List.of());
            thayThe(BanGhiPhanHoi.class, List.of());
            thayThe(BanGhiPhieuMuon.class, List.of());
            db.commit();
        } catch (Db4oException loi) {
            db.rollback();
            throw new LuuTruException("Không xoá được dữ liệu", loi);
        }
    }

    @Override
    public void close() {
        db.close();
    }

    // ==================== Đổi kiểu enum ====================

    private static String ten(Enum<?> hang) {
        return hang == null ? null : hang.name();
    }

    private static <T extends Enum<T>> T hang(Class<T> kieu, String ten, T macDinh) {
        if (ten == null || ten.isBlank()) {
            return macDinh;
        }
        try {
            return Enum.valueOf(kieu, ten.trim());
        } catch (IllegalArgumentException loi) {
            return macDinh;
        }
    }
}
