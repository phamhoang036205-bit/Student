package qltt;

import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import qltt.persistence.Db4oStore;
import qltt.persistence.KhoLuuTru;
import qltt.persistence.LuuTruException;
import qltt.persistence.MongoStore;
import qltt.service.NghiepVuException;
import qltt.service.TrungTamService;
import qltt.ui.ConsoleMenu;
import qltt.util.CauHinh;
import qltt.util.DuLieuMau;

/**
 * Điểm khởi động chương trình.
 *
 * <p>Bài tập lớn: Quản lý trung tâm dịch vụ sinh viên đại học (Đề 5).
 * Chương trình hiện thực mô hình dữ liệu hướng đối tượng được chuyển đổi từ
 * mô hình EER bằng 5 quy tắc chuyển đổi. Dữ liệu mặc định lưu trên MongoDB;
 * khai {@code storage.type=db4o} (xem {@link CauHinh}) để chuyển sang lưu vào
 * một file db4o cục bộ.
 *
 * <p>Tham số dòng lệnh (đều tuỳ chọn):
 * <pre>
 *   java qltt.Main [uri-mongodb] [ten-database]        (mặc định)
 *   java qltt.Main [duong-dan-file]                     (khi storage.type=db4o)
 * </pre>
 */
public class Main {

    public static void main(String[] args) {
        batBuocUtf8();

        CauHinh cauHinh;
        try {
            cauHinh = CauHinh.doc(args);
        } catch (CauHinh.CauHinhThieuException loi) {
            System.out.println();
            System.out.println("[X] " + loi.getMessage());
            return;
        }

        try (KhoLuuTru kho = moKho(cauHinh)) {
            napDuLieuBanDau(new TrungTamService(), kho);
        } catch (LuuTruException loi) {
            inHuongDanLoiKetNoi(loi, cauHinh);
        }
    }

    /** Chọn cài đặt lưu trữ theo cấu hình: db4o (file cục bộ) hoặc MongoDB (mặc định). */
    private static KhoLuuTru moKho(CauHinh cauHinh) throws LuuTruException {
        if (cauHinh.laDb4o()) {
            return new Db4oStore(cauHinh.getFileDb4o());
        }
        return new MongoStore(cauHinh.getUri(), cauHinh.getTenDb());
    }

    /**
     * Console Windows mặc định không dùng UTF-8 nên tiếng Việt bị lỗi font.
     * Ép luồng xuất về UTF-8; kết hợp với {@code chcp 65001} trong run.bat.
     */
    private static void batBuocUtf8() {
        System.setOut(new PrintStream(
                new FileOutputStream(FileDescriptor.out), true, StandardCharsets.UTF_8));
        System.setErr(new PrintStream(
                new FileOutputStream(FileDescriptor.err), true, StandardCharsets.UTF_8));
    }

    /** Ưu tiên dữ liệu trong database; nếu trống thì nạp dữ liệu mẫu để demo ngay. */
    private static void napDuLieuBanDau(TrungTamService trungTam, KhoLuuTru kho)
            throws LuuTruException {
        if (kho.coDuLieu()) {
            kho.nap(trungTam);
        } else {
            try {
                DuLieuMau.nap(trungTam);
                kho.luu(trungTam);
            } catch (NghiepVuException loi) {
                System.out.println("[!] Lỗi khi nạp dữ liệu mẫu: " + loi.getMessage());
            }
        }

        new ConsoleMenu(trungTam, kho).chay();
    }

    private static void inHuongDanLoiKetNoi(LuuTruException loi, CauHinh cauHinh) {
        System.out.println();
        System.out.println("[X] " + loi.getMessage());
        System.out.println();
        if (cauHinh.laDb4o()) {
            System.out.println("  Chương trình đang lưu dữ liệu vào file db4o cục bộ.");
            System.out.println("  Kiểm tra: file có đang bị tiến trình khác (một java qltt.Main");
            System.out.println("  đang chạy khác) khoá không, và thư mục chứa file có quyền ghi không.");
            System.out.println();
            System.out.println("  Đổi đường dẫn file theo một trong các cách sau");
            System.out.println("  (thứ tự ưu tiên từ trên xuống):");
            System.out.println("    1. Tham số dòng lệnh : run.bat <duong-dan-file.db4o>");
            System.out.println("    2. Biến môi trường   : set DB4O_FILE=<duong-dan-file.db4o>");
            System.out.println("    3. File config.properties cạnh chương trình:");
            System.out.println("                           db4o.file=<duong-dan-file.db4o>");
            System.out.println();
            System.out.println("  Đang dùng: " + cauHinh.getFileDb4o());
            System.out.println("  (" + cauHinh.moTaNguon() + ")");
            return;
        }
        System.out.println("  Chương trình lưu dữ liệu trên MongoDB nên cần máy chủ đang chạy.");
        System.out.println("  Cách kiểm tra trên Windows:");
        System.out.println("    1. Mở PowerShell với quyền Administrator");
        System.out.println("    2. Get-Service MongoDB          → xem trạng thái");
        System.out.println("    3. Start-Service MongoDB        → khởi động nếu đang Stopped");
        System.out.println();
        System.out.println("  Nếu MongoDB nằm ở máy/cổng khác, khai theo một trong các cách sau");
        System.out.println("  (thứ tự ưu tiên từ trên xuống):");
        System.out.println("    1. Tham số dòng lệnh : run.bat mongodb://<host>:<port> <ten-db>");
        System.out.println("    2. Biến môi trường   : set MONGODB_URI=mongodb://<host>:<port>");
        System.out.println("                           set MONGODB_DB=<ten-db>");
        System.out.println("    3. File config.properties cạnh chương trình:");
        System.out.println("                           mongodb.uri=mongodb://<host>:<port>");
        System.out.println("                           mongodb.db=<ten-db>");
        System.out.println();
        System.out.println("  Nếu muốn dùng db4o thay vì MongoDB, thêm storage.type=db4o vào");
        System.out.println("  config.properties (hoặc -Dstorage.type=db4o / set STORAGE_TYPE=db4o).");
        System.out.println();
        System.out.println("  Đang dùng: " + cauHinh.getUriAnToan() + "/" + cauHinh.getTenDb());
        System.out.println("  (" + cauHinh.moTaNguon() + ")");
    }
}
