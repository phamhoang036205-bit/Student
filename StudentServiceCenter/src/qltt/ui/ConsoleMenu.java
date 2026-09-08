package qltt.ui;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import qltt.model.GiayTo;
import qltt.model.GioiTinh;
import qltt.model.HanhChinh;
import qltt.model.HoTroKyThuat;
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
import qltt.persistence.LuuTruException;
import qltt.persistence.MongoStore;
import qltt.service.NghiepVuException;
import qltt.service.TrungTamService;
import qltt.util.InputHelper;

/**
 * Giao diện dòng lệnh. Lớp này chỉ lo hỏi — nhận — in; mọi quy tắc nghiệp vụ
 * đều nằm ở {@link TrungTamService}.
 */
public class ConsoleMenu {

    private static final String KE_DOI = "=".repeat(74);
    private static final String KE_DON = "-".repeat(74);

    private final TrungTamService tt;
    private final MongoStore kho;
    private final InputHelper nhap = new InputHelper();

    public ConsoleMenu(TrungTamService tt, MongoStore kho) {
        this.tt = tt;
        this.kho = kho;
    }

    // ==================== Vòng lặp chính ====================

    public void chay() {
        while (true) {
            inMenuChinh();
            int chon = nhap.docSoNguyen("  Chọn chức năng: ", 0, 10);
            System.out.println();
            try {
                switch (chon) {
                    case 1 -> quanLySinhVien();
                    case 2 -> quanLyNhanVien();
                    case 3 -> quanLyThietBi();
                    case 4 -> quanLyLoaiYeuCau();
                    case 5 -> guiYeuCau();
                    case 6 -> phanCongXuLy();
                    case 7 -> taoPhanHoi();
                    case 8 -> muonTraThietBi();
                    case 9 -> traCuuThongKe();
                    case 10 -> luuNapDuLieu();
                    case 0 -> {
                        thoat();
                        return;
                    }
                    default -> System.out.println("Chức năng không hợp lệ.");
                }
            } catch (NghiepVuException | LuuTruException loi) {
                System.out.println("\n  [X] " + loi.getMessage());
            }
            nhap.tamDung();
        }
    }

    private void inMenuChinh() {
        System.out.println("\n" + KE_DOI);
        System.out.println("        QUẢN LÝ TRUNG TÂM DỊCH VỤ SINH VIÊN ĐẠI HỌC");
        System.out.println(KE_DOI);
        System.out.printf("   Sinh viên: %-3d   Nhân viên: %-3d   Thiết bị: %-3d   Yêu cầu: %-3d%n",
                tt.khoSinhVien().soLuong(), tt.khoNhanVien().soLuong(),
                tt.khoThietBi().soLuong(), tt.khoYeuCau().soLuong());
        System.out.println(KE_DON);
        System.out.println("    1. Quản lý sinh viên          6. Phân công xử lý");
        System.out.println("    2. Quản lý nhân viên          7. Tạo phản hồi");
        System.out.println("    3. Quản lý thiết bị           8. Mượn / trả thiết bị");
        System.out.println("    4. Quản lý loại yêu cầu       9. Tra cứu & thống kê");
        System.out.println("    5. Gửi yêu cầu hỗ trợ        10. Lưu / nạp MongoDB");
        System.out.println("    0. Thoát");
        System.out.println(KE_DON);
    }

    private void thoat() throws LuuTruException {
        if (nhap.xacNhan("Lưu dữ liệu vào MongoDB trước khi thoát?")) {
            kho.luu(tt);
            System.out.println("  [v] Đã lưu vào " + kho.moTaNguon());
        }
        System.out.println("\nKết thúc chương trình. Xin cảm ơn!");
    }

    // ==================== 1. Sinh viên ====================

    private void quanLySinhVien() throws NghiepVuException {
        System.out.println("--- QUẢN LÝ SINH VIÊN ---");
        System.out.println("  1. Xem danh sách   2. Thêm   3. Sửa   4. Xoá   0. Quay lại");
        switch (nhap.docSoNguyen("  Chọn: ", 0, 4)) {
            case 1 -> inDanhSachSinhVien();
            case 2 -> themSinhVien();
            case 3 -> suaSinhVien();
            case 4 -> {
                inDanhSachSinhVien();
                tt.xoaSinhVien(nhap.docChuoi("  Mã sinh viên cần xoá: "));
                System.out.println("  [v] Đã xoá.");
            }
            default -> {
                // 0: quay lại menu chính
            }
        }
    }

    private void inDanhSachSinhVien() {
        List<SinhVien> ds = tt.khoSinhVien().tatCa();
        System.out.printf("%nDANH SÁCH SINH VIÊN (%d)%n%s%n", ds.size(), KE_DON);
        if (ds.isEmpty()) {
            System.out.println("  (chưa có dữ liệu)");
            return;
        }
        for (SinhVien sv : ds) {
            System.out.println("  " + sv.hienThiThongTin());
            System.out.printf("      → %d yêu cầu đã gửi, đang giữ %d thiết bị%n",
                    sv.getDsYeuCau().size(), sv.soThietBiDangGiu());
        }
    }

    private void themSinhVien() throws NghiepVuException {
        String maGoiY = tt.sinhMa("SV", tt.khoSinhVien());
        String ma = nhap.docChuoiTuyChon("  Mã sinh viên [Enter = " + maGoiY + "]: ");
        if (ma.isEmpty()) {
            ma = maGoiY;
        }
        String hoTen = nhap.docChuoi("  Họ tên: ");
        LocalDate ngaySinh = nhap.docNgay("  Ngày sinh (dd/MM/yyyy): ", false);
        GioiTinh gioiTinh = nhap.docEnum("  Giới tính:", GioiTinh.values());
        String lop = nhap.docChuoi("  Lớp: ");
        String khoa = nhap.docChuoi("  Khoa: ");
        String email = nhap.docChuoi("  Email: ");
        String sdt = nhap.docChuoi("  Số điện thoại: ");

        tt.themSinhVien(new SinhVien(ma, hoTen, ngaySinh, gioiTinh, lop, khoa, email, sdt));
        System.out.println("  [v] Đã thêm sinh viên " + ma);
    }

    private void suaSinhVien() throws NghiepVuException {
        inDanhSachSinhVien();
        SinhVien sv = tt.laySinhVien(nhap.docChuoi("  Mã sinh viên cần sửa: "));
        System.out.println("  (bỏ trống = giữ nguyên giá trị cũ)");

        String v = nhap.docChuoiTuyChon("  Họ tên [" + sv.getHoTen() + "]: ");
        if (!v.isEmpty()) {
            sv.setHoTen(v);
        }
        v = nhap.docChuoiTuyChon("  Lớp [" + sv.getLop() + "]: ");
        if (!v.isEmpty()) {
            sv.setLop(v);
        }
        v = nhap.docChuoiTuyChon("  Khoa [" + sv.getKhoa() + "]: ");
        if (!v.isEmpty()) {
            sv.setKhoa(v);
        }
        v = nhap.docChuoiTuyChon("  Email [" + sv.getEmail() + "]: ");
        if (!v.isEmpty()) {
            sv.setEmail(v);
        }
        v = nhap.docChuoiTuyChon("  Số điện thoại [" + sv.getSoDienThoai() + "]: ");
        if (!v.isEmpty()) {
            sv.setSoDienThoai(v);
        }
        System.out.println("  [v] Đã cập nhật: " + sv.hienThiThongTin());
    }

    // ==================== 2. Nhân viên ====================

    private void quanLyNhanVien() throws NghiepVuException {
        System.out.println("--- QUẢN LÝ NHÂN VIÊN ---");
        System.out.println("  1. Xem danh sách   2. Thêm   3. Sửa   4. Xoá   0. Quay lại");
        switch (nhap.docSoNguyen("  Chọn: ", 0, 4)) {
            case 1 -> inDanhSachNhanVien();
            case 2 -> themNhanVien();
            case 3 -> suaNhanVien();
            case 4 -> {
                inDanhSachNhanVien();
                tt.xoaNhanVien(nhap.docChuoi("  Mã nhân viên cần xoá: "));
                System.out.println("  [v] Đã xoá.");
            }
            default -> {
                // 0: quay lại menu chính
            }
        }
    }

    private void inDanhSachNhanVien() {
        List<NhanVien> ds = tt.khoNhanVien().tatCa();
        System.out.printf("%nDANH SÁCH NHÂN VIÊN (%d)%n%s%n", ds.size(), KE_DON);
        if (ds.isEmpty()) {
            System.out.println("  (chưa có dữ liệu)");
            return;
        }
        for (NhanVien nv : ds) {
            System.out.println("  " + nv.hienThiThongTin());
            System.out.println("      → phạm vi: " + nv.phamViXuLy());
        }
    }

    private void themNhanVien() throws NghiepVuException {
        String maGoiY = tt.sinhMa("NV", tt.khoNhanVien());
        String ma = nhap.docChuoiTuyChon("  Mã nhân viên [Enter = " + maGoiY + "]: ");
        if (ma.isEmpty()) {
            ma = maGoiY;
        }
        String hoTen = nhap.docChuoi("  Họ tên: ");
        System.out.println("  Bộ phận:");
        System.out.println("   1. Hành chính        (xử lý Học vụ, Giấy tờ)");
        System.out.println("   2. Hỗ trợ kỹ thuật   (xử lý Mượn thiết bị)");
        int boPhan = nhap.docSoNguyen("   Chọn: ", 1, 2);
        String email = nhap.docChuoi("  Email: ");
        String sdt = nhap.docChuoi("  Số điện thoại: ");

        NhanVien nv = boPhan == 1
                ? new HanhChinh(ma, hoTen, email, sdt)
                : new HoTroKyThuat(ma, hoTen, email, sdt);
        tt.themNhanVien(nv);
        System.out.println("  [v] Đã thêm " + nv.vaiTro() + " " + ma);
    }

    private void suaNhanVien() throws NghiepVuException {
        inDanhSachNhanVien();
        NhanVien nv = tt.layNhanVien(nhap.docChuoi("  Mã nhân viên cần sửa: "));
        System.out.println("  (bỏ trống = giữ nguyên)");

        String v = nhap.docChuoiTuyChon("  Họ tên [" + nv.getHoTen() + "]: ");
        if (!v.isEmpty()) {
            nv.setHoTen(v);
        }
        v = nhap.docChuoiTuyChon("  Email [" + nv.getEmail() + "]: ");
        if (!v.isEmpty()) {
            nv.setEmail(v);
        }
        v = nhap.docChuoiTuyChon("  Số điện thoại [" + nv.getSoDienThoai() + "]: ");
        if (!v.isEmpty()) {
            nv.setSoDienThoai(v);
        }
        System.out.println("  [v] Đã cập nhật: " + nv.hienThiThongTin());
        System.out.println("  (Bộ phận không sửa được vì gắn với kiểu lớp con — "
                + "muốn đổi thì tạo nhân viên mới.)");
    }

    // ==================== 3. Thiết bị ====================

    private void quanLyThietBi() throws NghiepVuException {
        System.out.println("--- QUẢN LÝ THIẾT BỊ ---");
        System.out.println("  1. Xem danh sách   2. Thêm   3. Đổi tình trạng   4. Xoá   0. Quay lại");
        switch (nhap.docSoNguyen("  Chọn: ", 0, 4)) {
            case 1 -> inDanhSachThietBi();
            case 2 -> themThietBi();
            case 3 -> {
                inDanhSachThietBi();
                String ma = nhap.docChuoi("  Mã thiết bị: ");
                TinhTrangThietBi tinhTrang =
                        nhap.docEnum("  Tình trạng mới:", TinhTrangThietBi.values());
                tt.doiTinhTrangThietBi(ma, tinhTrang);
                System.out.println("  [v] Đã cập nhật tình trạng.");
            }
            case 4 -> {
                inDanhSachThietBi();
                tt.xoaThietBi(nhap.docChuoi("  Mã thiết bị cần xoá: "));
                System.out.println("  [v] Đã xoá.");
            }
            default -> {
                // 0: quay lại menu chính
            }
        }
    }

    private void inDanhSachThietBi() {
        List<ThietBi> ds = tt.khoThietBi().tatCa();
        System.out.printf("%nDANH SÁCH THIẾT BỊ (%d)%n%s%n", ds.size(), KE_DON);
        if (ds.isEmpty()) {
            System.out.println("  (chưa có dữ liệu)");
            return;
        }
        for (ThietBi tb : ds) {
            System.out.println("  " + tb);
            PhieuMuon phieu = tb.phieuDangMo();
            if (phieu != null) {
                System.out.printf("      → đang cho %s mượn, hẹn trả %s%s%n",
                        phieu.getSinhVien() == null ? "?" : phieu.getSinhVien().getHoTen(),
                        phieu.getNgayTraDuKien(),
                        phieu.treHan() ? String.format(" (TRỄ %d ngày)", phieu.soNgayTre()) : "");
            }
        }
    }

    private void themThietBi() throws NghiepVuException {
        String maGoiY = tt.sinhMa("TB", tt.khoThietBi());
        String ma = nhap.docChuoiTuyChon("  Mã thiết bị [Enter = " + maGoiY + "]: ");
        if (ma.isEmpty()) {
            ma = maGoiY;
        }
        String ten = nhap.docChuoi("  Tên thiết bị: ");
        String loai = nhap.docChuoi("  Loại thiết bị (Máy chiếu / Laptop / ...): ");
        TinhTrangThietBi tinhTrang = nhap.docEnum("  Tình trạng:", TinhTrangThietBi.values());

        tt.themThietBi(new ThietBi(ma, ten, loai, tinhTrang));
        System.out.println("  [v] Đã thêm thiết bị " + ma);
    }

    // ==================== 4. Loại yêu cầu ====================

    private void quanLyLoaiYeuCau() throws NghiepVuException {
        System.out.println("--- QUẢN LÝ LOẠI YÊU CẦU ---");
        System.out.println("  1. Xem danh sách   2. Thêm   3. Sửa   4. Xoá   0. Quay lại");
        switch (nhap.docSoNguyen("  Chọn: ", 0, 4)) {
            case 1 -> inDanhSachLoai();
            case 2 -> {
                String maGoiY = tt.sinhMa("LO", tt.khoLoai());
                String ma = nhap.docChuoiTuyChon("  Mã loại [Enter = " + maGoiY + "]: ");
                if (ma.isEmpty()) {
                    ma = maGoiY;
                }
                String ten = nhap.docChuoi("  Tên loại: ");
                String moTa = nhap.docChuoi("  Mô tả: ");
                tt.themLoaiYeuCau(new LoaiYeuCau(ma, ten, moTa));
                System.out.println("  [v] Đã thêm loại " + ma);
            }
            case 3 -> {
                inDanhSachLoai();
                LoaiYeuCau loai = tt.layLoai(nhap.docChuoi("  Mã loại cần sửa: "));
                String v = nhap.docChuoiTuyChon("  Tên loại [" + loai.getTenLoai() + "]: ");
                if (!v.isEmpty()) {
                    loai.setTenLoai(v);
                }
                v = nhap.docChuoiTuyChon("  Mô tả [" + loai.getMoTa() + "]: ");
                if (!v.isEmpty()) {
                    loai.setMoTa(v);
                }
                System.out.println("  [v] Đã cập nhật: " + loai);
            }
            case 4 -> {
                inDanhSachLoai();
                tt.xoaLoaiYeuCau(nhap.docChuoi("  Mã loại cần xoá: "));
                System.out.println("  [v] Đã xoá.");
            }
            default -> {
                // 0: quay lại menu chính
            }
        }
    }

    private void inDanhSachLoai() {
        List<LoaiYeuCau> ds = tt.khoLoai().tatCa();
        System.out.printf("%nDANH MỤC LOẠI YÊU CẦU (%d)%n%s%n", ds.size(), KE_DON);
        if (ds.isEmpty()) {
            System.out.println("  (chưa có dữ liệu)");
            return;
        }
        ds.forEach(loai -> System.out.println("  " + loai));
    }

    // ==================== 5. Gửi yêu cầu ====================

    private void guiYeuCau() throws NghiepVuException {
        System.out.println("--- GỬI YÊU CẦU HỖ TRỢ ---");
        if (tt.khoSinhVien().soLuong() == 0 || tt.khoLoai().soLuong() == 0) {
            throw new NghiepVuException("Cần có ít nhất một sinh viên và một loại yêu cầu trước.");
        }
        inDanhSachSinhVien();
        String maSV = nhap.docChuoi("\n  Mã sinh viên gửi yêu cầu: ");
        tt.laySinhVien(maSV);

        inDanhSachLoai();
        String maLoai = nhap.docChuoi("\n  Mã loại yêu cầu: ");
        tt.layLoai(maLoai);

        System.out.println("\n  Yêu cầu thuộc nhóm nào? (quyết định lớp con được tạo)");
        System.out.println("   1. Học vụ         → HocVu        (hạn xử lý 5 ngày)");
        System.out.println("   2. Giấy tờ        → GiayTo       (hạn xử lý 3 ngày)");
        System.out.println("   3. Mượn thiết bị  → MuonThietBi  (hạn xử lý 1 ngày)");
        int nhom = nhap.docSoNguyen("   Chọn: ", 1, 3);

        String noiDung = nhap.docChuoi("  Nội dung mô tả: ");
        YeuCau yc = switch (nhom) {
            case 1 -> tt.guiYeuCauHocVu(maSV, maLoai, noiDung,
                    nhap.docChuoiTuyChon("  Môn học liên quan (có thể bỏ trống): "),
                    nhap.docChuoiTuyChon("  Học kỳ (có thể bỏ trống): "));
            case 2 -> tt.guiYeuCauGiayTo(maSV, maLoai, noiDung,
                    nhap.docChuoi("  Loại giấy cần xin: "),
                    nhap.docSoNguyen("  Số bản cần: ", 1, 20));
            default -> tt.guiYeuCauMuonThietBi(maSV, maLoai, noiDung,
                    nhap.docNgay("  Ngày muốn mượn (dd/MM/yyyy): ", false),
                    nhap.docNgay("  Ngày trả dự kiến (dd/MM/yyyy): ", false));
        };

        System.out.println("\n  [v] Đã tiếp nhận yêu cầu " + yc.getMa());
        System.out.println("      " + yc.moTaChiTiet());
        System.out.println("      Trạng thái: " + yc.getTrangThai().getNhan());

        List<NhanVien> phuHop = tt.nhanVienPhuHop(yc);
        if (phuHop.isEmpty()) {
            System.out.println("      (!) Chưa có nhân viên nào đủ điều kiện xử lý loại này.");
        } else {
            System.out.println("      Gợi ý phân công (ít việc nhất trước):");
            phuHop.forEach(nv -> System.out.printf("        - %s %s (%s), đang làm %d việc%n",
                    nv.getMa(), nv.getHoTen(), nv.getBoPhan(), nv.soViecDangLam()));
        }
    }

    // ==================== 6. Phân công ====================

    private void phanCongXuLy() throws NghiepVuException {
        System.out.println("--- PHÂN CÔNG XỬ LÝ ---");
        List<YeuCau> chuaPhanCong = tt.yeuCauChuaPhanCong();
        if (chuaPhanCong.isEmpty()) {
            System.out.println("  Không còn yêu cầu nào chờ phân công.");
            return;
        }
        inBangYeuCau("YÊU CẦU CHƯA PHÂN CÔNG", chuaPhanCong);

        String maYC = nhap.docChuoi("\n  Mã yêu cầu: ");
        YeuCau yc = tt.layYeuCau(maYC);

        List<NhanVien> phuHop = tt.nhanVienPhuHop(yc);
        if (phuHop.isEmpty()) {
            throw new NghiepVuException(String.format(
                    "Không có nhân viên nào xử lý được loại \"%s\". Hãy thêm nhân viên phù hợp.",
                    yc.tenLoaiYeuCau()));
        }
        System.out.println("\n  Nhân viên đủ điều kiện xử lý \"" + yc.tenLoaiYeuCau() + "\":");
        phuHop.forEach(nv -> System.out.printf("    %s | %-18s | %-18s | đang làm %d việc%n",
                nv.getMa(), nv.getHoTen(), nv.getBoPhan(), nv.soViecDangLam()));

        String maNV = nhap.docChuoi("\n  Mã nhân viên: ");
        tt.phanCong(maYC, maNV);
        System.out.printf("%n  [v] Đã phân công %s cho %s. Trạng thái: %s%n",
                maYC, tt.layNhanVien(maNV).getHoTen(), yc.getTrangThai().getNhan());
    }

    // ==================== 7. Phản hồi ====================

    private void taoPhanHoi() throws NghiepVuException {
        System.out.println("--- TẠO PHẢN HỒI ---");
        List<YeuCau> dangXuLy = tt.khoYeuCau().loc(
                yc -> yc.getNguoiXuLy() != null && !yc.getTrangThai().laKetThuc());
        if (dangXuLy.isEmpty()) {
            System.out.println("  Không có yêu cầu nào đang xử lý để phản hồi.");
            return;
        }
        inBangYeuCau("YÊU CẦU ĐANG XỬ LÝ", dangXuLy);

        String maYC = nhap.docChuoi("\n  Mã yêu cầu: ");
        YeuCau yc = tt.layYeuCau(maYC);
        if (yc.getNguoiXuLy() != null) {
            System.out.println("  Người phụ trách: " + yc.getNguoiXuLy().getHoTen()
                    + " (" + yc.getNguoiXuLy().getMa() + ")");
        }

        String maNV = nhap.docChuoi("  Mã nhân viên phản hồi: ");
        String noiDung = nhap.docChuoi("  Nội dung phản hồi: ");
        TrangThaiYeuCau trangThaiMoi =
                nhap.docEnum("  Trạng thái sau phản hồi:", TrangThaiYeuCau.values());

        PhanHoi ph = tt.taoPhanHoi(maYC, maNV, noiDung, trangThaiMoi);
        System.out.println("\n  [v] Đã ghi nhận phản hồi " + ph.getMa());
        System.out.println("      " + ph);
        System.out.println("      Trạng thái yêu cầu hiện tại: " + yc.getTrangThai().getNhan());

        // Minh hoạ đa hình: chỉ nhân viên Hành chính in được giấy xác nhận
        if (yc instanceof GiayTo giayTo
                && yc.getTrangThai() == TrangThaiYeuCau.DA_XU_LY
                && yc.getNguoiXuLy() instanceof HanhChinh hanhChinh) {
            System.out.println();
            System.out.println(hanhChinh.inGiayXacNhan(giayTo));
        }
    }

    // ==================== 8. Mượn / trả thiết bị ====================

    private void muonTraThietBi() throws NghiepVuException {
        System.out.println("--- MƯỢN / TRẢ THIẾT BỊ ---");
        System.out.println("  1. Cấp thiết bị cho yêu cầu   2. Nhận trả thiết bị");
        System.out.println("  3. Xem phiếu chưa trả          0. Quay lại");
        switch (nhap.docSoNguyen("  Chọn: ", 0, 3)) {
            case 1 -> capThietBi();
            case 2 -> nhanTraThietBi();
            case 3 -> inDanhSachPhieu("PHIẾU MƯỢN CHƯA TRẢ", tt.phieuChuaTra());
            default -> {
                // 0: quay lại menu chính
            }
        }
    }

    private void capThietBi() throws NghiepVuException {
        List<YeuCau> ycMuon = tt.khoYeuCau().loc(yc -> yc instanceof MuonThietBi
                && yc.getTrangThai() != TrangThaiYeuCau.TU_CHOI);
        if (ycMuon.isEmpty()) {
            throw new NghiepVuException("Chưa có yêu cầu mượn thiết bị nào.");
        }
        inBangYeuCau("YÊU CẦU MƯỢN THIẾT BỊ", ycMuon);

        String maYC = nhap.docChuoi("\n  Mã yêu cầu: ");

        List<ThietBi> khaDung = tt.thietBiKhaDung();
        if (khaDung.isEmpty()) {
            throw new NghiepVuException("Hiện không có thiết bị nào khả dụng.");
        }
        System.out.println("\n  THIẾT BỊ KHẢ DỤNG:");
        khaDung.forEach(tb -> System.out.println("    " + tb));

        String maTB = nhap.docChuoi("\n  Mã thiết bị cần cấp: ");
        PhieuMuon phieu = tt.capThietBi(maYC, maTB);
        System.out.println("\n  [v] Đã tạo phiếu mượn (class trung gian khử quan hệ N:M):");
        System.out.println("      " + phieu);
    }

    private void nhanTraThietBi() throws NghiepVuException {
        List<PhieuMuon> chuaTra = tt.phieuChuaTra();
        if (chuaTra.isEmpty()) {
            throw new NghiepVuException("Không có phiếu mượn nào chưa trả.");
        }
        inDanhSachPhieu("PHIẾU MƯỢN CHƯA TRẢ", chuaTra);

        String maPhieu = nhap.docChuoi("\n  Mã phiếu cần nhận trả: ");
        PhieuMuon phieu = tt.traThietBi(maPhieu);
        System.out.println("\n  [v] Đã nhận trả: " + phieu);
        if (phieu.treHan()) {
            System.out.printf("      (!) Sinh viên trả trễ %d ngày.%n", phieu.soNgayTre());
        }
    }

    private void inDanhSachPhieu(String tieuDe, List<PhieuMuon> ds) {
        System.out.printf("%n%s (%d)%n%s%n", tieuDe, ds.size(), KE_DON);
        if (ds.isEmpty()) {
            System.out.println("  (không có)");
            return;
        }
        ds.forEach(p -> System.out.println("  " + p));
    }

    // ==================== 9. Tra cứu & thống kê ====================

    private void traCuuThongKe() throws NghiepVuException {
        System.out.println("--- TRA CỨU & THỐNG KÊ ---");
        System.out.println("  1. Toàn bộ yêu cầu             5. Yêu cầu quá hạn");
        System.out.println("  2. Yêu cầu theo trạng thái     6. Phiếu mượn trễ hẹn");
        System.out.println("  3. Yêu cầu của một sinh viên   7. Bảng thống kê tổng hợp");
        System.out.println("  4. Chi tiết một yêu cầu        0. Quay lại");
        switch (nhap.docSoNguyen("  Chọn: ", 0, 7)) {
            case 1 -> inBangYeuCau("TOÀN BỘ YÊU CẦU", tt.khoYeuCau().tatCa());
            case 2 -> {
                TrangThaiYeuCau tta = nhap.docEnum("  Trạng thái:", TrangThaiYeuCau.values());
                inBangYeuCau("YÊU CẦU — " + tta.getNhan().toUpperCase(),
                        tt.yeuCauTheoTrangThai(tta));
            }
            case 3 -> {
                inDanhSachSinhVien();
                String maSV = nhap.docChuoi("\n  Mã sinh viên: ");
                inBangYeuCau("YÊU CẦU CỦA " + maSV, tt.yeuCauCuaSinhVien(maSV));
            }
            case 4 -> inChiTietYeuCau();
            case 5 -> inBangYeuCau("YÊU CẦU QUÁ HẠN", tt.yeuCauQuaHan());
            case 6 -> inDanhSachPhieu("PHIẾU MƯỢN TRỄ HẸN", tt.phieuTreHan());
            case 7 -> inThongKeTongHop();
            default -> {
                // 0: quay lại menu chính
            }
        }
    }

    private void inBangYeuCau(String tieuDe, List<YeuCau> ds) {
        System.out.printf("%n%s (%d)%n%s%n", tieuDe, ds.size(), KE_DON);
        if (ds.isEmpty()) {
            System.out.println("  (không có)");
            return;
        }
        System.out.printf("  %-8s | %-14s | %-10s | %-22s | %-13s | %s%n",
                "Mã YC", "Loại", "Ngày gửi", "Người gửi", "Trạng thái", "Phụ trách");
        System.out.println("  " + KE_DON);
        for (YeuCau yc : ds) {
            System.out.println("  " + yc.dongTomTat()
                    + (yc.quaHan() ? String.format("  << QUÁ HẠN %d ngày", yc.soNgayTre()) : ""));
        }
    }

    private void inChiTietYeuCau() throws NghiepVuException {
        inBangYeuCau("TOÀN BỘ YÊU CẦU", tt.khoYeuCau().tatCa());
        YeuCau yc = tt.layYeuCau(nhap.docChuoi("\n  Mã yêu cầu: "));

        System.out.println("\n" + KE_DOI);
        System.out.println("  CHI TIẾT YÊU CẦU " + yc.getMa()
                + "   [lớp Java: " + yc.getClass().getSimpleName() + "]");
        System.out.println(KE_DOI);
        System.out.println("  " + yc.moTaChiTiet());
        System.out.println("  Thuộc loại   : " + (yc.getLoai() == null ? "?" : yc.getLoai().getTenLoai()));
        System.out.println("  Người gửi    : " + (yc.getNguoiGui() == null
                ? "?" : yc.getNguoiGui().hienThiThongTin()));
        System.out.println("  Người xử lý  : " + (yc.getNguoiXuLy() == null
                ? "(chưa phân công)" : yc.getNguoiXuLy().hienThiThongTin()));
        System.out.println("  Trạng thái   : " + yc.getTrangThai().getNhan()
                + (yc.quaHan() ? String.format("  (QUÁ HẠN %d ngày)", yc.soNgayTre()) : ""));

        System.out.printf("%n  LỊCH SỬ PHẢN HỒI (%d)%n", yc.getDsPhanHoi().size());
        if (yc.getDsPhanHoi().isEmpty()) {
            System.out.println("    (chưa có phản hồi)");
        } else {
            yc.getDsPhanHoi().forEach(ph -> System.out.println("    " + ph));
        }

        if (yc instanceof MuonThietBi mtb) {
            System.out.printf("%n  PHIẾU MƯỢN GẮN VỚI YÊU CẦU (%d)%n", mtb.getDsPhieuMuon().size());
            if (mtb.getDsPhieuMuon().isEmpty()) {
                System.out.println("    (chưa cấp thiết bị)");
            } else {
                mtb.getDsPhieuMuon().forEach(p -> System.out.println("    " + p));
            }
        }
    }

    private void inThongKeTongHop() {
        System.out.println("\n" + KE_DOI);
        System.out.println("  BẢNG THỐNG KÊ TỔNG HỢP");
        System.out.println(KE_DOI);

        System.out.println("\n  [1] Yêu cầu theo trạng thái");
        Map<TrangThaiYeuCau, Long> theoTrangThai = tt.thongKeTheoTrangThai();
        long tong = theoTrangThai.values().stream().mapToLong(Long::longValue).sum();
        long dinh1 = theoTrangThai.values().stream().mapToLong(Long::longValue).max().orElse(0);
        theoTrangThai.forEach((tta, soLuong) ->
                System.out.printf("      %-14s %3d  %s%n", tta.getNhan(), soLuong,
                        cot(soLuong, dinh1)));
        System.out.printf("      %-14s %3d%n", "TỔNG", tong);

        System.out.println("\n  [2] Yêu cầu theo loại (lớp con của YeuCau)");
        Map<String, Long> theoLoai = tt.thongKeTheoLoai();
        if (theoLoai.isEmpty()) {
            System.out.println("      (chưa có yêu cầu)");
        } else {
            long dinh2 = theoLoai.values().stream().mapToLong(Long::longValue).max().orElse(0);
            theoLoai.forEach((ten, soLuong) ->
                    System.out.printf("      %-16s %3d  %s%n", ten, soLuong,
                            cot(soLuong, dinh2)));
        }

        System.out.println("\n  [3] Khối lượng công việc theo nhân viên");
        Map<NhanVien, long[]> theoNhanVien = tt.thongKeTheoNhanVien();
        if (theoNhanVien.isEmpty()) {
            System.out.println("      (chưa có nhân viên)");
        } else {
            System.out.printf("      %-8s %-20s %-18s %10s %10s%n",
                    "Mã NV", "Họ tên", "Bộ phận", "Đang làm", "Tổng nhận");
            theoNhanVien.forEach((nv, so) -> System.out.printf("      %-8s %-20s %-18s %10d %10d%n",
                    nv.getMa(), nv.getHoTen(), nv.getBoPhan(), so[0], so[1]));
        }

        System.out.println("\n  [4] Thiết bị");
        System.out.printf("      Tổng: %d | Khả dụng: %d | Đang cho mượn: %d | Hỏng: %d%n",
                tt.khoThietBi().soLuong(),
                tt.thietBiKhaDung().size(),
                tt.khoThietBi().loc(tb -> tb.getTinhTrang() == TinhTrangThietBi.DANG_MUON).size(),
                tt.khoThietBi().loc(tb -> tb.getTinhTrang() == TinhTrangThietBi.HONG).size());

        System.out.println("\n  [5] Cảnh báo");
        System.out.printf("      Yêu cầu quá hạn        : %d%n", tt.yeuCauQuaHan().size());
        System.out.printf("      Yêu cầu chưa phân công : %d%n", tt.yeuCauChuaPhanCong().size());
        System.out.printf("      Phiếu mượn chưa trả    : %d%n", tt.phieuChuaTra().size());
        System.out.printf("      Phiếu mượn trễ hẹn     : %d%n", tt.phieuTreHan().size());
        System.out.println(KE_DOI);
    }

    /** Bề rộng tối đa của cột biểu đồ, chọn để dòng vừa khung bảng 74 cột. */
    private static final int RONG_COT = 30;

    /**
     * Vẽ một cột biểu đồ bằng dấu {@code #}, co theo giá trị lớn nhất.
     *
     * <p>Trước đây in thẳng {@code "#".repeat(soLuong)}: chỉ cần vài chục yêu
     * cầu là dòng dài quá khung 74 cột, bảng bị gãy và xuống dòng lung tung.
     * Ở đây cột dài nhất luôn đúng {@link #RONG_COT} ký tự, các cột còn lại
     * co theo tỉ lệ nên vẫn so sánh được bằng mắt dù dữ liệu lớn tới đâu.
     */
    private static String cot(long giaTri, long dinh) {
        if (giaTri <= 0 || dinh <= 0) {
            return "";
        }
        // Làm tròn lên để giá trị khác 0 luôn hiện ít nhất một dấu #.
        int soDau = (int) Math.max(1, Math.round((double) giaTri / dinh * RONG_COT));
        return "#".repeat(soDau);
    }

    // ==================== 10. Lưu / nạp ====================

    private void luuNapDuLieu() throws LuuTruException {
        System.out.println("--- LƯU / NẠP DỮ LIỆU (MongoDB) ---");
        System.out.println("  Nguồn dữ liệu: " + kho.moTaNguon());
        System.out.println("  1. Lưu vào MongoDB          3. Xem số document từng collection");
        System.out.println("  2. Nạp lại từ MongoDB       4. Xoá sạch database");
        System.out.println("  0. Quay lại");
        switch (nhap.docSoNguyen("  Chọn: ", 0, 4)) {
            case 1 -> {
                kho.luu(tt);
                System.out.println("  [v] Đã ghi toàn bộ dữ liệu vào MongoDB.");
                inSoDocument();
            }
            case 2 -> {
                if (!kho.coDuLieu()) {
                    System.out.println("  (!) Database đang trống, chưa có gì để nạp.");
                    return;
                }
                if (nhap.xacNhan("  Nạp từ MongoDB sẽ ghi đè dữ liệu đang có trong bộ nhớ. Tiếp tục?")) {
                    kho.nap(tt);
                    System.out.printf("  [v] Đã nạp: %d sinh viên, %d nhân viên, %d thiết bị, "
                                    + "%d yêu cầu, %d phản hồi, %d phiếu mượn.%n",
                            tt.khoSinhVien().soLuong(), tt.khoNhanVien().soLuong(),
                            tt.khoThietBi().soLuong(), tt.khoYeuCau().soLuong(),
                            tt.khoPhanHoi().soLuong(), tt.khoPhieuMuon().soLuong());
                }
            }
            case 3 -> inSoDocument();
            case 4 -> {
                if (nhap.xacNhan("  XOÁ SẠCH toàn bộ dữ liệu trong database. Chắc chắn?")) {
                    kho.xoaSachDatabase();
                    System.out.println("  [v] Đã xoá sạch database (dữ liệu trong bộ nhớ vẫn còn).");
                }
            }
            default -> {
                // 0: quay lại menu chính
            }
        }
    }

    private void inSoDocument() throws LuuTruException {
        System.out.printf("%n  SỐ DOCUMENT TRONG DATABASE%n  %s%n", KE_DON);
        kho.demTungCollection().forEach((ten, so) ->
                System.out.printf("    %-12s %4d%n", ten, so));
    }
}
