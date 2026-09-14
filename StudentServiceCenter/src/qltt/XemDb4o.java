package qltt;

import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

import qltt.model.LoaiYeuCau;
import qltt.model.NhanVien;
import qltt.model.PhanHoi;
import qltt.model.PhieuMuon;
import qltt.model.SinhVien;
import qltt.model.ThietBi;
import qltt.model.YeuCau;
import qltt.persistence.Db4oStore;
import qltt.persistence.LuuTruException;
import qltt.service.TrungTamService;
import qltt.util.CauHinh;

/**
 * Công cụ xem nhanh toàn bộ dữ liệu trong file db4o — dùng để demo cho giảng
 * viên, thay cho một trình xem db4o ngoài (ObjectManager...) vốn không đọc
 * được các lớp bản ghi nội bộ của {@link Db4oStore}.
 *
 * <p>Chỉ đọc, không sửa gì trong file. Dùng lại {@link TrungTamService} và
 * {@link Db4oStore#nap} nên dữ liệu in ra đã được nối quan hệ đầy đủ, giống
 * hệt những gì {@code qltt.Main} thấy.
 *
 * <pre>
 *   java qltt.XemDb4o [duong-dan-file.db4o]
 * </pre>
 */
public class XemDb4o {

    public static void main(String[] args) {
        batBuocUtf8();

        String duongDan = args.length > 0 ? args[0] : layFileMacDinh();

        System.out.println(KE_DOI);
        System.out.println("  XEM DỮ LIỆU DB4O — " + duongDan);
        System.out.println(KE_DOI);

        try (Db4oStore kho = new Db4oStore(duongDan)) {
            TrungTamService tt = new TrungTamService();
            kho.nap(tt);

            inLoai(tt);
            inSinhVien(tt);
            inNhanVien(tt);
            inThietBi(tt);
            inYeuCau(tt);
            inPhanHoi(tt);
            inPhieuMuon(tt);

            System.out.println(KE_DOI);
            System.out.printf("  TỔNG: %d loại, %d sinh viên, %d nhân viên, %d thiết bị, "
                            + "%d yêu cầu, %d phản hồi, %d phiếu mượn.%n",
                    tt.khoLoai().soLuong(), tt.khoSinhVien().soLuong(), tt.khoNhanVien().soLuong(),
                    tt.khoThietBi().soLuong(), tt.khoYeuCau().soLuong(),
                    tt.khoPhanHoi().soLuong(), tt.khoPhieuMuon().soLuong());
            System.out.println(KE_DOI);
        } catch (LuuTruException loi) {
            System.out.println();
            System.out.println("[X] " + loi.getMessage());
        }
    }

    private static final String KE_DOI = "=".repeat(74);
    private static final String KE_DON = "-".repeat(74);

    private static void inLoai(TrungTamService tt) {
        List<LoaiYeuCau> ds = tt.khoLoai().tatCa();
        System.out.printf("%n--- LOẠI YÊU CẦU (%d) ---%n", ds.size());
        ds.forEach(x -> System.out.println("  " + x));
    }

    private static void inSinhVien(TrungTamService tt) {
        List<SinhVien> ds = tt.khoSinhVien().tatCa();
        System.out.printf("%n--- SINH VIÊN (%d) ---%n", ds.size());
        ds.forEach(x -> System.out.println("  " + x.hienThiThongTin()));
    }

    private static void inNhanVien(TrungTamService tt) {
        List<NhanVien> ds = tt.khoNhanVien().tatCa();
        System.out.printf("%n--- NHÂN VIÊN (%d) ---%n", ds.size());
        ds.forEach(x -> System.out.println("  " + x.hienThiThongTin()));
    }

    private static void inThietBi(TrungTamService tt) {
        List<ThietBi> ds = tt.khoThietBi().tatCa();
        System.out.printf("%n--- THIẾT BỊ (%d) ---%n", ds.size());
        ds.forEach(x -> System.out.println("  " + x));
    }

    private static void inYeuCau(TrungTamService tt) {
        List<YeuCau> ds = tt.khoYeuCau().tatCa();
        System.out.printf("%n--- YÊU CẦU (%d) ---%n", ds.size());
        ds.forEach(x -> System.out.println("  " + x));
    }

    private static void inPhanHoi(TrungTamService tt) {
        List<PhanHoi> ds = tt.khoPhanHoi().tatCa();
        System.out.printf("%n--- PHẢN HỒI (%d) ---%n", ds.size());
        ds.forEach(x -> System.out.println("  " + x));
    }

    private static void inPhieuMuon(TrungTamService tt) {
        List<PhieuMuon> ds = tt.khoPhieuMuon().tatCa();
        System.out.printf("%n--- PHIẾU MƯỢN (%d) ---%n", ds.size());
        ds.forEach(x -> System.out.println("  " + x));
    }

    /** Đọc db4o.file từ config.properties, giống CauHinh, nhưng không đòi hỏi storage.type=db4o. */
    private static String layFileMacDinh() {
        try {
            CauHinh cauHinh = CauHinh.doc(new String[0]);
            if (cauHinh.laDb4o()) {
                return cauHinh.getFileDb4o();
            }
        } catch (CauHinh.CauHinhThieuException bqua) {
            // Cau hinh dang mongo hoac thieu -> dung mac dinh ben duoi.
        }
        return "qltt.db4o";
    }

    private static void batBuocUtf8() {
        System.setOut(new PrintStream(
                new FileOutputStream(FileDescriptor.out), true, StandardCharsets.UTF_8));
        System.setErr(new PrintStream(
                new FileOutputStream(FileDescriptor.err), true, StandardCharsets.UTF_8));
    }
}
