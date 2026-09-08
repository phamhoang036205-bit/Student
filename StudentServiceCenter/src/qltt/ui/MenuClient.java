package qltt.ui;

import java.time.LocalDate;
import java.util.List;

import qltt.model.GioiTinh;
import qltt.model.TinhTrangThietBi;
import qltt.model.TrangThaiYeuCau;
import qltt.net.GoiTin;
import qltt.net.KetNoiMayChu;
import qltt.net.Lenh;
import qltt.util.InputHelper;

/**
 * Giao diện dòng lệnh phía <b>MÁY CLIENT</b> (chạy trên máy B, C...).
 *
 * <p>So với {@link ConsoleMenu} của bản chạy một máy, lớp này khác ở đúng một
 * điểm: thay vì gọi thẳng {@code TrungTamService} trong bộ nhớ, mọi thao tác
 * đều đi qua {@link KetNoiMayChu#goi(String, String...)} tới máy chủ. Client
 * không giữ dữ liệu, không mở MongoDB — nó chỉ hỏi và in.
 */
public class MenuClient {

    private static final String KE_DOI = "=".repeat(74);
    private static final String KE_DON = "-".repeat(74);

    private final KetNoiMayChu mc;
    private final InputHelper nhap = new InputHelper();

    public MenuClient(KetNoiMayChu mc) {
        this.mc = mc;
    }

    // ==================== Vòng lặp chính ====================

    public void chay() {
        while (true) {
            inMenuChinh();
            int chon = nhap.docSoNguyen("  Chọn chức năng: ", 0, 10);
            System.out.println();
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
                    System.out.println("  Đang ngắt kết nối khỏi máy chủ...");
                    return;
                }
                default -> System.out.println("  Chức năng không hợp lệ.");
            }
            System.out.println();
            nhap.tamDung();
        }
    }

    private void inMenuChinh() {
        System.out.println();
        System.out.println(KE_DOI);
        System.out.println("  QUẢN LÝ TRUNG TÂM DỊCH VỤ SINH VIÊN  —  MÁY CLIENT");
        System.out.println("  Máy chủ: " + mc.moTa());
        System.out.println(KE_DOI);
        System.out.println("   1. Quản lý sinh viên          6. Phân công xử lý");
        System.out.println("   2. Quản lý nhân viên          7. Tạo phản hồi");
        System.out.println("   3. Quản lý thiết bị           8. Mượn / trả thiết bị");
        System.out.println("   4. Quản lý loại yêu cầu       9. Tra cứu & thống kê");
        System.out.println("   5. Gửi yêu cầu               10. Lưu / nạp dữ liệu (trên máy chủ)");
        System.out.println("   0. Thoát");
        System.out.println(KE_DON);
    }

    // ==================== 1. Sinh viên ====================

    private void quanLySinhVien() {
        System.out.println("--- QUẢN LÝ SINH VIÊN ---");
        System.out.println("  1. Xem danh sách    3. Sửa thông tin");
        System.out.println("  2. Thêm sinh viên   4. Xoá sinh viên");
        System.out.println("  0. Quay lại");
        switch (nhap.docSoNguyen("  Chọn: ", 0, 4)) {
            case 1 -> inBang("DANH SÁCH SINH VIÊN", mc.goi(Lenh.SV_DS));
            case 2 -> {
                String hoTen = nhap.docChuoi("  Họ tên: ");
                GioiTinh gt = nhap.docEnum("  Giới tính", GioiTinh.values());
                LocalDate ns = nhap.docNgay("  Ngày sinh (dd/MM/yyyy, Enter bỏ qua): ", true);
                String lop = nhap.docChuoiTuyChon("  Lớp: ");
                String khoa = nhap.docChuoiTuyChon("  Khoa: ");
                String email = nhap.docChuoiTuyChon("  Email: ");
                String sdt = nhap.docChuoiTuyChon("  Số điện thoại: ");
                inKetQua(mc.goi(Lenh.SV_THEM, hoTen, gt.name(), ngay(ns), lop, khoa, email, sdt));
            }
            case 3 -> {
                inBang("DANH SÁCH SINH VIÊN", mc.goi(Lenh.SV_DS));
                String ma = nhap.docChuoi("  Mã sinh viên cần sửa: ");
                System.out.println("  (Enter để giữ nguyên giá trị cũ)");
                String hoTen = nhap.docChuoiTuyChon("  Họ tên mới: ");
                String gt = nhap.docChuoiTuyChon("  Giới tính mới (NAM/NU/KHAC): ");
                String ns = nhap.docChuoiTuyChon("  Ngày sinh mới (yyyy-MM-dd): ");
                String lop = nhap.docChuoiTuyChon("  Lớp mới: ");
                String khoa = nhap.docChuoiTuyChon("  Khoa mới: ");
                String email = nhap.docChuoiTuyChon("  Email mới: ");
                String sdt = nhap.docChuoiTuyChon("  Số điện thoại mới: ");
                inKetQua(mc.goi(Lenh.SV_SUA, ma, hoTen, gt, ns, lop, khoa, email, sdt));
            }
            case 4 -> {
                inBang("DANH SÁCH SINH VIÊN", mc.goi(Lenh.SV_DS));
                String ma = nhap.docChuoi("  Mã sinh viên cần xoá: ");
                if (nhap.xacNhan("  Xoá sinh viên " + ma + "?")) {
                    inKetQua(mc.goi(Lenh.SV_XOA, ma));
                }
            }
            default -> { }
        }
    }

    // ==================== 2. Nhân viên ====================

    private void quanLyNhanVien() {
        System.out.println("--- QUẢN LÝ NHÂN VIÊN ---");
        System.out.println("  1. Xem danh sách    3. Sửa thông tin");
        System.out.println("  2. Thêm nhân viên   4. Xoá nhân viên");
        System.out.println("  0. Quay lại");
        switch (nhap.docSoNguyen("  Chọn: ", 0, 4)) {
            case 1 -> inBang("DANH SÁCH NHÂN VIÊN", mc.goi(Lenh.NV_DS));
            case 2 -> {
                System.out.println("  Bộ phận:  1. Hành chính    2. Hỗ trợ kỹ thuật");
                String boPhan = nhap.docSoNguyen("  Chọn bộ phận: ", 1, 2) == 2 ? "KT" : "HC";
                String hoTen = nhap.docChuoi("  Họ tên: ");
                String email = nhap.docChuoiTuyChon("  Email: ");
                String sdt = nhap.docChuoiTuyChon("  Số điện thoại: ");
                inKetQua(mc.goi(Lenh.NV_THEM, boPhan, hoTen, email, sdt));
            }
            case 3 -> {
                inBang("DANH SÁCH NHÂN VIÊN", mc.goi(Lenh.NV_DS));
                String ma = nhap.docChuoi("  Mã nhân viên cần sửa: ");
                System.out.println("  (Enter để giữ nguyên giá trị cũ)");
                String hoTen = nhap.docChuoiTuyChon("  Họ tên mới: ");
                String email = nhap.docChuoiTuyChon("  Email mới: ");
                String sdt = nhap.docChuoiTuyChon("  Số điện thoại mới: ");
                inKetQua(mc.goi(Lenh.NV_SUA, ma, hoTen, email, sdt));
            }
            case 4 -> {
                inBang("DANH SÁCH NHÂN VIÊN", mc.goi(Lenh.NV_DS));
                String ma = nhap.docChuoi("  Mã nhân viên cần xoá: ");
                if (nhap.xacNhan("  Xoá nhân viên " + ma + "?")) {
                    inKetQua(mc.goi(Lenh.NV_XOA, ma));
                }
            }
            default -> { }
        }
    }

    // ==================== 3. Thiết bị ====================

    private void quanLyThietBi() {
        System.out.println("--- QUẢN LÝ THIẾT BỊ ---");
        System.out.println("  1. Xem danh sách    3. Đổi tình trạng");
        System.out.println("  2. Thêm thiết bị    4. Xoá thiết bị");
        System.out.println("  0. Quay lại");
        switch (nhap.docSoNguyen("  Chọn: ", 0, 4)) {
            case 1 -> inBang("DANH SÁCH THIẾT BỊ", mc.goi(Lenh.TB_DS));
            case 2 -> {
                String ten = nhap.docChuoi("  Tên thiết bị: ");
                String loai = nhap.docChuoiTuyChon("  Chủng loại: ");
                TinhTrangThietBi tt = nhap.docEnum("  Tình trạng", TinhTrangThietBi.values());
                inKetQua(mc.goi(Lenh.TB_THEM, ten, loai, tt.name()));
            }
            case 3 -> {
                inBang("DANH SÁCH THIẾT BỊ", mc.goi(Lenh.TB_DS));
                String ma = nhap.docChuoi("  Mã thiết bị: ");
                TinhTrangThietBi tt = nhap.docEnum("  Tình trạng mới", TinhTrangThietBi.values());
                inKetQua(mc.goi(Lenh.TB_TINHTRANG, ma, tt.name()));
            }
            case 4 -> {
                inBang("DANH SÁCH THIẾT BỊ", mc.goi(Lenh.TB_DS));
                String ma = nhap.docChuoi("  Mã thiết bị cần xoá: ");
                if (nhap.xacNhan("  Xoá thiết bị " + ma + "?")) {
                    inKetQua(mc.goi(Lenh.TB_XOA, ma));
                }
            }
            default -> { }
        }
    }

    // ==================== 4. Loại yêu cầu ====================

    private void quanLyLoaiYeuCau() {
        System.out.println("--- QUẢN LÝ LOẠI YÊU CẦU ---");
        System.out.println("  1. Xem danh sách    2. Thêm loại    3. Xoá loại");
        System.out.println("  0. Quay lại");
        switch (nhap.docSoNguyen("  Chọn: ", 0, 3)) {
            case 1 -> inBang("DANH SÁCH LOẠI YÊU CẦU", mc.goi(Lenh.LOAI_DS));
            case 2 -> {
                String ten = nhap.docChuoi("  Tên loại: ");
                String moTa = nhap.docChuoiTuyChon("  Mô tả: ");
                inKetQua(mc.goi(Lenh.LOAI_THEM, ten, moTa));
            }
            case 3 -> {
                inBang("DANH SÁCH LOẠI YÊU CẦU", mc.goi(Lenh.LOAI_DS));
                String ma = nhap.docChuoi("  Mã loại cần xoá: ");
                if (nhap.xacNhan("  Xoá loại " + ma + "?")) {
                    inKetQua(mc.goi(Lenh.LOAI_XOA, ma));
                }
            }
            default -> { }
        }
    }

    // ==================== 5. Gửi yêu cầu ====================

    private void guiYeuCau() {
        System.out.println("--- GỬI YÊU CẦU ---");
        inBang("DANH SÁCH SINH VIÊN", mc.goi(Lenh.SV_DS));
        String maSV = nhap.docChuoi("  Mã sinh viên gửi yêu cầu: ");

        inBang("DANH SÁCH LOẠI YÊU CẦU", mc.goi(Lenh.LOAI_DS));
        String maLoai = nhap.docChuoi("  Mã loại yêu cầu: ");

        String noiDung = nhap.docChuoi("  Nội dung: ");

        System.out.println("  Loại nghiệp vụ:  1. Học vụ    2. Giấy tờ    3. Mượn thiết bị");
        switch (nhap.docSoNguyen("  Chọn: ", 1, 3)) {
            case 1 -> {
                String mon = nhap.docChuoiTuyChon("  Môn học: ");
                String hocKy = nhap.docChuoiTuyChon("  Học kỳ: ");
                inKetQua(mc.goi(Lenh.YC_HOCVU, maSV, maLoai, noiDung, mon, hocKy));
            }
            case 2 -> {
                String loaiGiay = nhap.docChuoiTuyChon("  Loại giấy tờ: ");
                int soBan = nhap.docSoNguyen("  Số bản: ", 1, 100);
                inKetQua(mc.goi(Lenh.YC_GIAYTO, maSV, maLoai, noiDung,
                        loaiGiay, String.valueOf(soBan)));
            }
            case 3 -> {
                LocalDate tuNgay = nhap.docNgay("  Ngày mượn (dd/MM/yyyy, Enter bỏ qua): ", true);
                LocalDate denNgay = nhap.docNgay("  Ngày trả dự kiến (Enter bỏ qua): ", true);
                inKetQua(mc.goi(Lenh.YC_MUONTB, maSV, maLoai, noiDung,
                        ngay(tuNgay), ngay(denNgay)));
            }
            default -> { }
        }
    }

    // ==================== 6. Phân công ====================

    private void phanCongXuLy() {
        System.out.println("--- PHÂN CÔNG XỬ LÝ ---");
        inBang("YÊU CẦU CHƯA PHÂN CÔNG", mc.goi(Lenh.YC_CHUAPHANCONG));

        String maYC = nhap.docChuoi("  Mã yêu cầu: ");
        GoiTin phuHop = mc.goi(Lenh.NV_PHUHOP, maYC);
        if (!phuHop.laThanhCong()) {
            inKetQua(phuHop);
            return;
        }
        if (phuHop.getDong().isEmpty()) {
            System.out.println("  (!) Không có nhân viên nào đủ điều kiện xử lý yêu cầu này.");
            return;
        }
        inBang("NHÂN VIÊN PHÙ HỢP (ít việc nhất trước)", phuHop);

        String maNV = nhap.docChuoi("  Mã nhân viên nhận xử lý: ");
        inKetQua(mc.goi(Lenh.PHANCONG, maYC, maNV));
    }

    // ==================== 7. Phản hồi ====================

    private void taoPhanHoi() {
        System.out.println("--- TẠO PHẢN HỒI ---");
        inBang("YÊU CẦU ĐANG XỬ LÝ", mc.goi(Lenh.YC_THEO_TT, TrangThaiYeuCau.DANG_XU_LY.name()));

        String maYC = nhap.docChuoi("  Mã yêu cầu: ");
        inBang("CHI TIẾT YÊU CẦU", mc.goi(Lenh.YC_CHITIET, maYC));

        String maNV = nhap.docChuoi("  Mã nhân viên phản hồi: ");
        String noiDung = nhap.docChuoi("  Nội dung phản hồi: ");
        TrangThaiYeuCau tt = nhap.docEnum("  Trạng thái mới", TrangThaiYeuCau.values());
        inKetQua(mc.goi(Lenh.PHANHOI_TAO, maYC, maNV, noiDung, tt.name()));
    }

    // ==================== 8. Mượn / trả thiết bị ====================

    private void muonTraThietBi() {
        System.out.println("--- MƯỢN / TRẢ THIẾT BỊ ---");
        System.out.println("  1. Cấp thiết bị cho yêu cầu    3. Xem phiếu chưa trả");
        System.out.println("  2. Nhận trả thiết bị           4. Xem phiếu trễ hạn");
        System.out.println("  0. Quay lại");
        switch (nhap.docSoNguyen("  Chọn: ", 0, 4)) {
            case 1 -> {
                inBang("YÊU CẦU MƯỢN THIẾT BỊ", mc.goi(Lenh.YC_DS));
                String maYC = nhap.docChuoi("  Mã yêu cầu mượn: ");
                inBang("THIẾT BỊ CÒN CHO MƯỢN ĐƯỢC", mc.goi(Lenh.TB_KHADUNG));
                String maTB = nhap.docChuoi("  Mã thiết bị cấp: ");
                inKetQua(mc.goi(Lenh.CAP_TB, maYC, maTB));
            }
            case 2 -> {
                inBang("PHIẾU MƯỢN CHƯA TRẢ", mc.goi(Lenh.PHIEU_CHUATRA));
                String maPhieu = nhap.docChuoi("  Mã phiếu nhận trả: ");
                inKetQua(mc.goi(Lenh.TRA_TB, maPhieu));
            }
            case 3 -> inBang("PHIẾU MƯỢN CHƯA TRẢ", mc.goi(Lenh.PHIEU_CHUATRA));
            case 4 -> inBang("PHIẾU MƯỢN TRỄ HẠN", mc.goi(Lenh.PHIEU_TREHAN));
            default -> { }
        }
    }

    // ==================== 9. Tra cứu & thống kê ====================

    private void traCuuThongKe() {
        System.out.println("--- TRA CỨU & THỐNG KÊ ---");
        System.out.println("  1. Toàn bộ yêu cầu           5. Yêu cầu quá hạn");
        System.out.println("  2. Yêu cầu theo trạng thái   6. Thống kê theo trạng thái");
        System.out.println("  3. Yêu cầu của sinh viên     7. Thống kê theo loại");
        System.out.println("  4. Chi tiết một yêu cầu      8. Thống kê theo nhân viên");
        System.out.println("  0. Quay lại");
        switch (nhap.docSoNguyen("  Chọn: ", 0, 8)) {
            case 1 -> inBang("TOÀN BỘ YÊU CẦU", mc.goi(Lenh.YC_DS));
            case 2 -> {
                TrangThaiYeuCau tt = nhap.docEnum("  Trạng thái", TrangThaiYeuCau.values());
                inBang("YÊU CẦU: " + tt.getNhan(), mc.goi(Lenh.YC_THEO_TT, tt.name()));
            }
            case 3 -> {
                inBang("DANH SÁCH SINH VIÊN", mc.goi(Lenh.SV_DS));
                String ma = nhap.docChuoi("  Mã sinh viên: ");
                inBang("YÊU CẦU CỦA " + ma, mc.goi(Lenh.YC_THEO_SV, ma));
            }
            case 4 -> {
                String ma = nhap.docChuoi("  Mã yêu cầu: ");
                inBang("CHI TIẾT YÊU CẦU " + ma, mc.goi(Lenh.YC_CHITIET, ma));
            }
            case 5 -> inBang("YÊU CẦU QUÁ HẠN", mc.goi(Lenh.YC_QUAHAN));
            case 6 -> inBang("THỐNG KÊ THEO TRẠNG THÁI", mc.goi(Lenh.TK_TRANGTHAI));
            case 7 -> inBang("THỐNG KÊ THEO LOẠI", mc.goi(Lenh.TK_LOAI));
            case 8 -> inBang("THỐNG KÊ THEO NHÂN VIÊN", mc.goi(Lenh.TK_NHANVIEN));
            default -> { }
        }
    }

    // ==================== 10. Lưu / nạp dữ liệu ====================

    private void luuNapDuLieu() {
        System.out.println("--- LƯU / NẠP DỮ LIỆU (MongoDB nằm ở máy chủ) ---");
        GoiTin nguon = mc.goi(Lenh.KHO_NGUON);
        System.out.println("  Nguồn dữ liệu: " + nguon.getThongDiep());
        System.out.println("  1. Lưu vào MongoDB          3. Xem số document từng collection");
        System.out.println("  2. Nạp lại từ MongoDB       4. Xoá sạch database");
        System.out.println("  0. Quay lại");
        switch (nhap.docSoNguyen("  Chọn: ", 0, 4)) {
            case 1 -> inBang("SỐ DOCUMENT SAU KHI LƯU", mc.goi(Lenh.KHO_LUU));
            case 2 -> {
                System.out.println("  (!) Thao tác này ghi đè dữ liệu trong bộ nhớ MÁY CHỦ,");
                System.out.println("      ảnh hưởng tới mọi client đang kết nối.");
                if (nhap.xacNhan("  Tiếp tục?")) {
                    inKetQua(mc.goi(Lenh.KHO_NAP));
                }
            }
            case 3 -> inBang("SỐ DOCUMENT TỪNG COLLECTION", mc.goi(Lenh.KHO_DEM));
            case 4 -> {
                System.out.println("  (!) XOÁ SẠCH database trên máy chủ.");
                if (nhap.xacNhan("  Chắc chắn?")) {
                    inKetQua(mc.goi(Lenh.KHO_XOASACH));
                }
            }
            default -> { }
        }
    }

    // ==================== Tiện ích in ====================

    /** In kết quả một lệnh không kèm danh sách: chỉ có thông báo thành công/lỗi. */
    private void inKetQua(GoiTin kq) {
        System.out.println(kq.laThanhCong()
                ? "  [v] " + kq.getThongDiep()
                : "  [X] " + kq.getThongDiep());
    }

    /** In danh sách dòng mà máy chủ gửi về, kèm tiêu đề và khung. */
    private void inBang(String tieuDe, GoiTin kq) {
        if (!kq.laThanhCong()) {
            System.out.println("  [X] " + kq.getThongDiep());
            return;
        }
        List<String> dong = kq.getDong();
        System.out.println();
        System.out.println("  " + tieuDe + " (" + dong.size() + ")");
        System.out.println("  " + KE_DON);
        if (dong.isEmpty()) {
            System.out.println("  (khong co du lieu)");
        } else {
            for (String d : dong) {
                System.out.println("  " + d);
            }
        }
        System.out.println("  " + KE_DON);
        if (!kq.getThongDiep().isBlank()) {
            System.out.println("  [v] " + kq.getThongDiep());
        }
    }

    /**
     * Đổi ngày sang chuỗi ISO (yyyy-MM-dd) để truyền qua mạng.
     * Dùng ISO chứ không dùng dd/MM/yyyy vì đây là định dạng chuẩn mà
     * {@code LocalDate.parse()} ở phía server đọc được ngay.
     */
    private static String ngay(LocalDate d) {
        return d == null ? "" : d.toString();
    }
}
