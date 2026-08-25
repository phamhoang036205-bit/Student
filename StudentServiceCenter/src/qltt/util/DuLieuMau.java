package qltt.util;

import java.time.LocalDate;

import qltt.model.GioiTinh;
import qltt.model.HanhChinh;
import qltt.model.HoTroKyThuat;
import qltt.model.LoaiYeuCau;
import qltt.model.SinhVien;
import qltt.model.ThietBi;
import qltt.model.TinhTrangThietBi;
import qltt.model.TrangThaiYeuCau;
import qltt.service.NghiepVuException;
import qltt.service.TrungTamService;

/**
 * Nạp sẵn dữ liệu để demo được ngay mà không phải nhập tay.
 * Có cả yêu cầu quá hạn và phiếu mượn trễ hẹn để phần thống kê có số liệu thật.
 */
public final class DuLieuMau {

    private DuLieuMau() {
    }

    public static void nap(TrungTamService tt) throws NghiepVuException {
        LocalDate homNay = LocalDate.now();

        // ---------- Loại yêu cầu ----------
        tt.themLoaiYeuCau(new LoaiYeuCau("LO001", "Xin giấy xác nhận",
                "Giấy sinh viên, hoàn thành chương trình, học bổng"));
        tt.themLoaiYeuCau(new LoaiYeuCau("LO002", "Mượn thiết bị",
                "Máy chiếu, laptop, máy quay phục vụ học tập"));
        tt.themLoaiYeuCau(new LoaiYeuCau("LO003", "Tư vấn học vụ",
                "Đăng ký học phần, chuyển ngành, gia hạn thời gian học"));
        tt.themLoaiYeuCau(new LoaiYeuCau("LO004", "Phản ánh",
                "Phản ánh các vấn đề liên quan đến nhà trường"));

        // ---------- Sinh viên ----------
        tt.themSinhVien(new SinhVien("SV001", "Nguyễn Văn An", LocalDate.of(2004, 3, 12),
                GioiTinh.NAM, "CNTT-K18", "Công nghệ thông tin", "an.nv@sv.edu.vn", "0901111222"));
        tt.themSinhVien(new SinhVien("SV002", "Trần Thị Bình", LocalDate.of(2004, 7, 25),
                GioiTinh.NU, "KT-K18", "Kinh tế", "binh.tt@sv.edu.vn", "0902333444"));
        tt.themSinhVien(new SinhVien("SV003", "Lê Hoàng Cường", LocalDate.of(2003, 11, 2),
                GioiTinh.NAM, "CNTT-K17", "Công nghệ thông tin", "cuong.lh@sv.edu.vn", "0903555666"));
        tt.themSinhVien(new SinhVien("SV004", "Phạm Thu Dung", LocalDate.of(2005, 1, 18),
                GioiTinh.NU, "NN-K19", "Ngoại ngữ", "dung.pt@sv.edu.vn", "0904777888"));
        tt.themSinhVien(new SinhVien("SV005", "Vũ Minh Đức", LocalDate.of(2004, 9, 30),
                GioiTinh.NAM, "CK-K18", "Cơ khí", "duc.vm@sv.edu.vn", "0905999000"));

        // ---------- Nhân viên ----------
        tt.themNhanVien(new HanhChinh("NV001", "Đỗ Thị Hoa", "hoa.dt@ttdv.edu.vn", "0911222333"));
        tt.themNhanVien(new HanhChinh("NV002", "Bùi Quang Huy", "huy.bq@ttdv.edu.vn", "0912333444"));
        tt.themNhanVien(new HoTroKyThuat("NV003", "Ngô Tiến Khoa", "khoa.nt@ttdv.edu.vn", "0913444555"));

        // ---------- Thiết bị ----------
        tt.themThietBi(new ThietBi("TB001", "Máy chiếu Epson EB-S41", "Máy chiếu", TinhTrangThietBi.CON_DUNG));
        tt.themThietBi(new ThietBi("TB002", "Laptop Dell Latitude 5420", "Laptop", TinhTrangThietBi.CON_DUNG));
        tt.themThietBi(new ThietBi("TB003", "Máy quay Sony HDR-CX405", "Máy quay", TinhTrangThietBi.CON_DUNG));
        tt.themThietBi(new ThietBi("TB004", "Loa di động JBL Eon One", "Âm thanh", TinhTrangThietBi.CON_DUNG));
        tt.themThietBi(new ThietBi("TB005", "Máy chiếu BenQ MS550", "Máy chiếu", TinhTrangThietBi.HONG));

        // ---------- Yêu cầu ----------
        // 1. Giấy tờ, đã xử lý xong
        var yc1 = tt.guiYeuCauGiayTo("SV001", "LO001",
                "Xin giấy xác nhận sinh viên để làm thẻ xe bus", "Xác nhận sinh viên", 2);
        tt.phanCong(yc1.getMa(), "NV001");
        tt.taoPhanHoi(yc1.getMa(), "NV001", "Đã in 2 bản, sinh viên đến nhận tại phòng A101.",
                TrangThaiYeuCau.DA_XU_LY);

        // 2. Học vụ, đang xử lý
        var yc2 = tt.guiYeuCauHocVu("SV002", "LO003",
                "Xin đăng ký bổ sung học phần sau thời hạn", "Kinh tế vi mô", "HK1 2026-2027");
        tt.phanCong(yc2.getMa(), "NV002");
        tt.taoPhanHoi(yc2.getMa(), "NV002", "Đã chuyển phòng đào tạo xem xét, chờ phản hồi.",
                TrangThaiYeuCau.DANG_XU_LY);

        // 3. Mượn thiết bị, đã cấp thiết bị và còn giữ
        var yc3 = tt.guiYeuCauMuonThietBi("SV003", "LO002",
                "Mượn máy chiếu cho buổi bảo vệ đồ án", homNay.minusDays(3), homNay.plusDays(4));
        tt.phanCong(yc3.getMa(), "NV003");
        tt.capThietBi(yc3.getMa(), "TB001");

        // 4. Mượn thiết bị, phiếu đã trễ hẹn (để phần thống kê có số liệu)
        var yc4 = tt.guiYeuCauMuonThietBi("SV005", "LO002",
                "Mượn laptop làm bài tập lớn môn Chi tiết máy",
                homNay.minusDays(20), homNay.minusDays(6));
        tt.phanCong(yc4.getMa(), "NV003");
        tt.capThietBi(yc4.getMa(), "TB002");

        // 5. Giấy tờ, chưa phân công
        tt.guiYeuCauGiayTo("SV004", "LO001",
                "Xin giấy xác nhận để nộp hồ sơ học bổng khuyến khích", "Xác nhận học bổng", 1);

        // 6. Học vụ bị từ chối
        var yc6 = tt.guiYeuCauHocVu("SV001", "LO003",
                "Xin chuyển ngành sang Kinh tế", "—", "HK1 2026-2027");
        tt.phanCong(yc6.getMa(), "NV001");
        tt.taoPhanHoi(yc6.getMa(), "NV001",
                "Không đủ điều kiện điểm trung bình theo quy chế, đề nghị nộp lại kỳ sau.",
                TrangThaiYeuCau.TU_CHOI);

        // 7. Yêu cầu quá hạn: lùi ngày gửi và hạn xử lý về quá khứ
        var yc7 = tt.guiYeuCauGiayTo("SV002", "LO001",
                "Xin bảng điểm có xác nhận của trường", "Bảng điểm", 3);
        yc7.setNgayGui(homNay.minusDays(15));
        yc7.setHanXuLy(homNay.minusDays(12));
        tt.phanCong(yc7.getMa(), "NV002");
    }
}
