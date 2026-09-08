package qltt.net;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import qltt.model.GioiTinh;
import qltt.model.HanhChinh;
import qltt.model.HoTroKyThuat;
import qltt.model.LoaiYeuCau;
import qltt.model.NhanVien;
import qltt.model.PhanHoi;
import qltt.model.PhieuMuon;
import qltt.model.SinhVien;
import qltt.model.ThietBi;
import qltt.model.TinhTrangThietBi;
import qltt.model.TrangThaiYeuCau;
import qltt.model.YeuCau;
import qltt.persistence.LuuTruException;
import qltt.persistence.MongoStore;
import qltt.service.NghiepVuException;
import qltt.service.TrungTamService;

/**
 * Bộ não của máy chủ: nhận một {@link GoiTin} từ client, gọi đúng phương thức
 * nghiệp vụ rồi đóng gói kết quả trả về.
 *
 * <p>Lớp này là nơi duy nhất trên server chạm vào {@link TrungTamService} và
 * {@link MongoStore}, nhờ vậy tầng nghiệp vụ viết từ trước không phải sửa dòng
 * nào để chạy được qua mạng.
 *
 * <p><b>Đồng bộ hoá:</b> mỗi client được phục vụ bởi một luồng riêng, nhưng mọi
 * luồng dùng chung một đối tượng {@code TrungTamService}. Các kho dữ liệu bên
 * dưới là {@code HashMap} — không an toàn khi nhiều luồng ghi cùng lúc — nên
 * {@link #xuLy(GoiTin)} được khai báo {@code synchronized}. Tại một thời điểm
 * chỉ một lệnh được thực thi, các lệnh khác xếp hàng chờ. Với quy mô bài tập,
 * cách khoá toàn cục này vừa đủ và tránh được hỏng dữ liệu khi hai máy cùng
 * thêm sinh viên.
 */
public class XuLyLenh {

    private final TrungTamService tt;
    private final MongoStore kho;

    public XuLyLenh(TrungTamService tt, MongoStore kho) {
        this.tt = tt;
        this.kho = kho;
    }

    /**
     * Điều phối một lệnh. Mọi ngoại lệ nghiệp vụ và lưu trữ đều được bắt tại
     * đây rồi chuyển thành gói tin lỗi — server không được phép sập chỉ vì một
     * client gửi dữ liệu sai.
     */
    public synchronized GoiTin xuLy(GoiTin goi) {
        try {
            return dieuPhoi(goi);
        } catch (NghiepVuException | LuuTruException loi) {
            return GoiTin.loi(loi.getMessage());
        } catch (RuntimeException loi) {
            // Lưới an toàn cuối: lỗi lập trình (NPE, ép kiểu sai...) cũng chỉ
            // làm hỏng một lệnh, phiên làm việc của client vẫn tiếp tục được.
            return GoiTin.loi("Lỗi không mong đợi ở máy chủ: " + loi);
        }
    }

    private GoiTin dieuPhoi(GoiTin g) throws NghiepVuException, LuuTruException {
        switch (g.getLenh()) {

            case Lenh.CHAO -> {
                return GoiTin.ok("Đã kết nối tới máy chủ trung tâm dịch vụ sinh viên.");
            }

            // ==================== Sinh viên ====================

            case Lenh.SV_DS -> {
                List<String> dong = new ArrayList<>();
                for (SinhVien sv : tt.khoSinhVien().tatCa()) {
                    dong.add(String.format("%-8s | %-22s | %-6s | %-10s | %-18s | %s",
                            sv.getMa(), sv.getHoTen(), nhanGioiTinh(sv.getGioiTinh()),
                            rong(sv.getLop()), rong(sv.getKhoa()), rong(sv.getEmail())));
                }
                return GoiTin.okDanhSach(dong);
            }

            case Lenh.SV_THEM -> {
                SinhVien sv = new SinhVien(
                        tt.sinhMa("SV", tt.khoSinhVien()),
                        g.thamSo(0),
                        docNgay(g.thamSo(2)),
                        docGioiTinh(g.thamSo(1)),
                        g.thamSo(3), g.thamSo(4), g.thamSo(5), g.thamSo(6));
                tt.themSinhVien(sv);
                return GoiTin.ok("Đã thêm sinh viên " + sv.getMa() + " - " + sv.getHoTen());
            }

            case Lenh.SV_SUA -> {
                SinhVien sv = tt.laySinhVien(g.thamSo(0));
                if (!g.thamSo(1).isBlank()) sv.setHoTen(g.thamSo(1));
                if (!g.thamSo(2).isBlank()) sv.setGioiTinh(docGioiTinh(g.thamSo(2)));
                if (!g.thamSo(3).isBlank()) sv.setNgaySinh(docNgay(g.thamSo(3)));
                if (!g.thamSo(4).isBlank()) sv.setLop(g.thamSo(4));
                if (!g.thamSo(5).isBlank()) sv.setKhoa(g.thamSo(5));
                if (!g.thamSo(6).isBlank()) sv.setEmail(g.thamSo(6));
                if (!g.thamSo(7).isBlank()) sv.setSoDienThoai(g.thamSo(7));
                return GoiTin.ok("Đã cập nhật sinh viên " + sv.getMa());
            }

            case Lenh.SV_XOA -> {
                tt.xoaSinhVien(g.thamSo(0));
                return GoiTin.ok("Đã xoá sinh viên " + g.thamSo(0));
            }

            // ==================== Nhân viên ====================

            case Lenh.NV_DS -> {
                List<String> dong = new ArrayList<>();
                for (NhanVien nv : tt.khoNhanVien().tatCa()) {
                    dong.add(String.format("%-8s | %-22s | %-16s | %-22s | dang lam: %d",
                            nv.getMa(), nv.getHoTen(), rong(nv.getBoPhan()),
                            rong(nv.getEmail()), nv.soViecDangLam()));
                }
                return GoiTin.okDanhSach(dong);
            }

            case Lenh.NV_THEM -> {
                String boPhan = g.thamSo(0);
                String ma = tt.sinhMa("NV", tt.khoNhanVien());
                NhanVien nv = "KT".equalsIgnoreCase(boPhan)
                        ? new HoTroKyThuat(ma, g.thamSo(1), g.thamSo(2), g.thamSo(3))
                        : new HanhChinh(ma, g.thamSo(1), g.thamSo(2), g.thamSo(3));
                tt.themNhanVien(nv);
                return GoiTin.ok("Đã thêm nhân viên " + nv.getMa()
                        + " - " + nv.getHoTen() + " (" + nv.getBoPhan() + ")");
            }

            case Lenh.NV_SUA -> {
                NhanVien nv = tt.layNhanVien(g.thamSo(0));
                if (!g.thamSo(1).isBlank()) nv.setHoTen(g.thamSo(1));
                if (!g.thamSo(2).isBlank()) nv.setEmail(g.thamSo(2));
                if (!g.thamSo(3).isBlank()) nv.setSoDienThoai(g.thamSo(3));
                return GoiTin.ok("Đã cập nhật nhân viên " + nv.getMa());
            }

            case Lenh.NV_XOA -> {
                tt.xoaNhanVien(g.thamSo(0));
                return GoiTin.ok("Đã xoá nhân viên " + g.thamSo(0));
            }

            case Lenh.NV_PHUHOP -> {
                YeuCau yc = tt.layYeuCau(g.thamSo(0));
                List<String> dong = new ArrayList<>();
                for (NhanVien nv : tt.nhanVienPhuHop(yc)) {
                    dong.add(String.format("%-8s | %-22s | %-16s | dang lam: %d",
                            nv.getMa(), nv.getHoTen(), rong(nv.getBoPhan()), nv.soViecDangLam()));
                }
                return GoiTin.okDanhSach(dong);
            }

            // ==================== Thiết bị ====================

            case Lenh.TB_DS -> {
                return GoiTin.okDanhSach(dongThietBi(tt.khoThietBi().tatCa()));
            }

            case Lenh.TB_KHADUNG -> {
                return GoiTin.okDanhSach(dongThietBi(tt.thietBiKhaDung()));
            }

            case Lenh.TB_THEM -> {
                ThietBi tb = new ThietBi(tt.sinhMa("TB", tt.khoThietBi()),
                        g.thamSo(0), g.thamSo(1), docTinhTrang(g.thamSo(2)));
                tt.themThietBi(tb);
                return GoiTin.ok("Đã thêm thiết bị " + tb.getMa() + " - " + tb.getTenTB());
            }

            case Lenh.TB_XOA -> {
                tt.xoaThietBi(g.thamSo(0));
                return GoiTin.ok("Đã xoá thiết bị " + g.thamSo(0));
            }

            case Lenh.TB_TINHTRANG -> {
                tt.doiTinhTrangThietBi(g.thamSo(0), docTinhTrang(g.thamSo(1)));
                return GoiTin.ok("Đã đổi tình trạng thiết bị " + g.thamSo(0));
            }

            // ==================== Loại yêu cầu ====================

            case Lenh.LOAI_DS -> {
                List<String> dong = new ArrayList<>();
                for (LoaiYeuCau l : tt.khoLoai().tatCa()) {
                    dong.add(String.format("%-8s | %-24s | %-30s | so YC: %d",
                            l.getMa(), l.getTenLoai(), rong(l.getMoTa()),
                            l.getDsYeuCau().size()));
                }
                return GoiTin.okDanhSach(dong);
            }

            case Lenh.LOAI_THEM -> {
                LoaiYeuCau l = new LoaiYeuCau(tt.sinhMa("LYC", tt.khoLoai()),
                        g.thamSo(0), g.thamSo(1));
                tt.themLoaiYeuCau(l);
                return GoiTin.ok("Đã thêm loại yêu cầu " + l.getMa() + " - " + l.getTenLoai());
            }

            case Lenh.LOAI_XOA -> {
                tt.xoaLoaiYeuCau(g.thamSo(0));
                return GoiTin.ok("Đã xoá loại yêu cầu " + g.thamSo(0));
            }

            // ==================== Yêu cầu ====================

            case Lenh.YC_DS -> {
                return GoiTin.okDanhSach(dongYeuCau(tt.khoYeuCau().tatCa()));
            }

            case Lenh.YC_THEO_SV -> {
                return GoiTin.okDanhSach(dongYeuCau(tt.yeuCauCuaSinhVien(g.thamSo(0))));
            }

            case Lenh.YC_THEO_TT -> {
                return GoiTin.okDanhSach(
                        dongYeuCau(tt.yeuCauTheoTrangThai(docTrangThai(g.thamSo(0)))));
            }

            case Lenh.YC_QUAHAN -> {
                return GoiTin.okDanhSach(dongYeuCau(tt.yeuCauQuaHan()));
            }

            case Lenh.YC_CHUAPHANCONG -> {
                return GoiTin.okDanhSach(dongYeuCau(tt.yeuCauChuaPhanCong()));
            }

            case Lenh.YC_CHITIET -> {
                YeuCau yc = tt.layYeuCau(g.thamSo(0));
                List<String> dong = new ArrayList<>();
                dong.add(yc.moTaChiTiet());
                for (PhanHoi ph : yc.getDsPhanHoi()) {
                    dong.add("   + " + ph);
                }
                return GoiTin.okDanhSach(dong);
            }

            case Lenh.YC_HOCVU -> {
                YeuCau yc = tt.guiYeuCauHocVu(g.thamSo(0), g.thamSo(1), g.thamSo(2),
                        g.thamSo(3), g.thamSo(4));
                return GoiTin.ok("Đã gửi yêu cầu học vụ " + yc.getMa());
            }

            case Lenh.YC_GIAYTO -> {
                YeuCau yc = tt.guiYeuCauGiayTo(g.thamSo(0), g.thamSo(1), g.thamSo(2),
                        g.thamSo(3), docSo(g.thamSo(4)));
                return GoiTin.ok("Đã gửi yêu cầu giấy tờ " + yc.getMa());
            }

            case Lenh.YC_MUONTB -> {
                YeuCau yc = tt.guiYeuCauMuonThietBi(g.thamSo(0), g.thamSo(1), g.thamSo(2),
                        docNgay(g.thamSo(3)), docNgay(g.thamSo(4)));
                return GoiTin.ok("Đã gửi yêu cầu mượn thiết bị " + yc.getMa());
            }

            // ==================== Phân công & phản hồi ====================

            case Lenh.PHANCONG -> {
                tt.phanCong(g.thamSo(0), g.thamSo(1));
                return GoiTin.ok("Đã phân công yêu cầu " + g.thamSo(0)
                        + " cho nhân viên " + g.thamSo(1));
            }

            case Lenh.PHANHOI_TAO -> {
                PhanHoi ph = tt.taoPhanHoi(g.thamSo(0), g.thamSo(1), g.thamSo(2),
                        docTrangThai(g.thamSo(3)));
                return GoiTin.ok("Đã tạo phản hồi " + ph.getMa()
                        + " cho yêu cầu " + g.thamSo(0));
            }

            case Lenh.PHANHOI_DS -> {
                List<String> dong = new ArrayList<>();
                for (PhanHoi ph : tt.khoPhanHoi().tatCa()) {
                    dong.add(ph.toString());
                }
                return GoiTin.okDanhSach(dong);
            }

            // ==================== Mượn / trả thiết bị ====================

            case Lenh.CAP_TB -> {
                PhieuMuon p = tt.capThietBi(g.thamSo(0), g.thamSo(1));
                return GoiTin.ok("Đã cấp thiết bị, phiếu mượn " + p.getMa());
            }

            case Lenh.TRA_TB -> {
                PhieuMuon p = tt.traThietBi(g.thamSo(0));
                return GoiTin.ok("Đã nhận trả phiếu " + p.getMa()
                        + " ngày " + p.getNgayTraThucTe());
            }

            case Lenh.PHIEU_DS -> {
                return GoiTin.okDanhSach(dongPhieu(tt.khoPhieuMuon().tatCa()));
            }

            case Lenh.PHIEU_CHUATRA -> {
                return GoiTin.okDanhSach(dongPhieu(tt.phieuChuaTra()));
            }

            case Lenh.PHIEU_TREHAN -> {
                return GoiTin.okDanhSach(dongPhieu(tt.phieuTreHan()));
            }

            // ==================== Thống kê ====================

            case Lenh.TK_TRANGTHAI -> {
                List<String> dong = new ArrayList<>();
                for (Map.Entry<TrangThaiYeuCau, Long> e : tt.thongKeTheoTrangThai().entrySet()) {
                    dong.add(String.format("%-14s | %d", e.getKey().getNhan(), e.getValue()));
                }
                return GoiTin.okDanhSach(dong);
            }

            case Lenh.TK_LOAI -> {
                List<String> dong = new ArrayList<>();
                for (Map.Entry<String, Long> e : tt.thongKeTheoLoai().entrySet()) {
                    dong.add(String.format("%-20s | %d", e.getKey(), e.getValue()));
                }
                return GoiTin.okDanhSach(dong);
            }

            case Lenh.TK_NHANVIEN -> {
                List<String> dong = new ArrayList<>();
                for (Map.Entry<NhanVien, long[]> e : tt.thongKeTheoNhanVien().entrySet()) {
                    dong.add(String.format("%-8s | %-22s | %-16s | dang lam: %d | tong: %d",
                            e.getKey().getMa(), e.getKey().getHoTen(), rong(e.getKey().getBoPhan()),
                            e.getValue()[0], e.getValue()[1]));
                }
                return GoiTin.okDanhSach(dong);
            }

            // ==================== Lưu trữ ====================

            case Lenh.KHO_LUU -> {
                kho.luu(tt);
                return GoiTin.okDanhSach("Đã ghi toàn bộ dữ liệu vào MongoDB.", dongDem());
            }

            case Lenh.KHO_NAP -> {
                if (!kho.coDuLieu()) {
                    return GoiTin.loi("Database đang trống, chưa có gì để nạp.");
                }
                kho.nap(tt);
                return GoiTin.ok(String.format(
                        "Đã nạp: %d sinh viên, %d nhân viên, %d thiết bị, "
                                + "%d yêu cầu, %d phản hồi, %d phiếu mượn.",
                        tt.khoSinhVien().soLuong(), tt.khoNhanVien().soLuong(),
                        tt.khoThietBi().soLuong(), tt.khoYeuCau().soLuong(),
                        tt.khoPhanHoi().soLuong(), tt.khoPhieuMuon().soLuong()));
            }

            case Lenh.KHO_DEM -> {
                return GoiTin.okDanhSach(dongDem());
            }

            case Lenh.KHO_XOASACH -> {
                kho.xoaSachDatabase();
                return GoiTin.ok("Đã xoá sạch database (dữ liệu trong bộ nhớ máy chủ vẫn còn).");
            }

            case Lenh.KHO_NGUON -> {
                return GoiTin.ok(kho.moTaNguon());
            }

            default -> {
                return GoiTin.loi("Máy chủ không hiểu lệnh \"" + g.getLenh() + "\".");
            }
        }
    }

    // ==================== Định dạng dòng kết quả ====================

    private List<String> dongThietBi(List<ThietBi> ds) {
        List<String> dong = new ArrayList<>();
        for (ThietBi tb : ds) {
            dong.add(String.format("%-8s | %-24s | %-16s | %s",
                    tb.getMa(), tb.getTenTB(), rong(tb.getLoaiTB()),
                    tb.getTinhTrang() == null ? "?" : tb.getTinhTrang().getNhan()));
        }
        return dong;
    }

    private List<String> dongYeuCau(List<YeuCau> ds) {
        List<String> dong = new ArrayList<>();
        for (YeuCau yc : ds) {
            dong.add(String.format("%-8s | %-14s | %-12s | %-8s | %s",
                    yc.getMa(), yc.tenLoaiYeuCau(),
                    yc.getTrangThai() == null ? "?" : yc.getTrangThai().getNhan(),
                    yc.getNguoiXuLy() == null ? "(chua)" : yc.getNguoiXuLy().getMa(),
                    catNgan(yc.getNoiDung(), 28)));
        }
        return dong;
    }

    private List<String> dongPhieu(List<PhieuMuon> ds) {
        List<String> dong = new ArrayList<>();
        for (PhieuMuon p : ds) {
            dong.add(p.toString());
        }
        return dong;
    }

    private List<String> dongDem() throws LuuTruException {
        List<String> dong = new ArrayList<>();
        for (Map.Entry<String, Long> e : kho.demTungCollection().entrySet()) {
            dong.add(String.format("%-16s | %d document", e.getKey(), e.getValue()));
        }
        return dong;
    }

    // ==================== Chuyển chuỗi sang kiểu dữ liệu ====================

    // Mọi tham số đi qua mạng đều là chuỗi nên phải đổi lại kiểu ở đây. Các hàm
    // dưới ném NghiepVuException khi chuỗi sai định dạng, nhờ vậy lỗi nhập liệu
    // hiện thành thông báo thân thiện thay vì làm chết luồng phục vụ.

    private LocalDate docNgay(String s) throws NghiepVuException {
        if (s == null || s.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(s.trim());
        } catch (DateTimeParseException loi) {
            throw new NghiepVuException("Ngày \"" + s + "\" không đúng định dạng yyyy-MM-dd.");
        }
    }

    private GioiTinh docGioiTinh(String s) throws NghiepVuException {
        if (s == null || s.isBlank()) {
            return GioiTinh.KHAC;
        }
        try {
            return GioiTinh.valueOf(s.trim().toUpperCase());
        } catch (IllegalArgumentException loi) {
            throw new NghiepVuException("Giới tính \"" + s + "\" không hợp lệ (NAM/NU/KHAC).");
        }
    }

    private TinhTrangThietBi docTinhTrang(String s) throws NghiepVuException {
        if (s == null || s.isBlank()) {
            return TinhTrangThietBi.CON_DUNG;
        }
        try {
            return TinhTrangThietBi.valueOf(s.trim().toUpperCase());
        } catch (IllegalArgumentException loi) {
            throw new NghiepVuException("Tình trạng \"" + s
                    + "\" không hợp lệ (CON_DUNG/HONG/DANG_MUON).");
        }
    }

    private TrangThaiYeuCau docTrangThai(String s) throws NghiepVuException {
        if (s == null || s.isBlank()) {
            return TrangThaiYeuCau.CHO_XU_LY;
        }
        try {
            return TrangThaiYeuCau.valueOf(s.trim().toUpperCase());
        } catch (IllegalArgumentException loi) {
            throw new NghiepVuException("Trạng thái \"" + s
                    + "\" không hợp lệ (CHO_XU_LY/DANG_XU_LY/DA_XU_LY/TU_CHOI).");
        }
    }

    private int docSo(String s) throws NghiepVuException {
        if (s == null || s.isBlank()) {
            return 1;
        }
        try {
            return Integer.parseInt(s.trim());
        } catch (NumberFormatException loi) {
            throw new NghiepVuException("\"" + s + "\" không phải số nguyên.");
        }
    }

    private static String rong(String s) {
        return s == null || s.isBlank() ? "-" : s;
    }

    private static String nhanGioiTinh(GioiTinh gt) {
        return gt == null ? "-" : gt.getNhan();
    }

    private static String catNgan(String s, int max) {
        if (s == null) {
            return "-";
        }
        return s.length() <= max ? s : s.substring(0, max - 1) + "...";
    }
}
