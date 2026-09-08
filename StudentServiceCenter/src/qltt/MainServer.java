package qltt;

import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import qltt.net.MayChu;
import qltt.net.XuLyLenh;
import qltt.persistence.LuuTruException;
import qltt.persistence.MongoStore;
import qltt.service.NghiepVuException;
import qltt.service.TrungTamService;
import qltt.util.CauHinh;
import qltt.util.DuLieuMau;

/**
 * Điểm khởi động phía <b>MÁY CHỦ</b> (chạy trên máy A).
 *
 * <p>Máy chủ nắm giữ toàn bộ dữ liệu nghiệp vụ và là bên duy nhất kết nối
 * MongoDB. Nó không có giao diện nhập liệu — chỉ in nhật ký các lệnh mà những
 * máy client gửi tới.
 *
 * <p>Tham số dòng lệnh (đều tuỳ chọn):
 * <pre>
 *   java qltt.MainServer [cong] [uri-mongodb] [ten-database]
 * </pre>
 * Ví dụ: {@code java qltt.MainServer 5555 mongodb://127.0.0.1:27017 qltt_trungtam_dichvu}
 */
public class MainServer {

    public static void main(String[] args) {
        batBuocUtf8();

        // Tham số đầu là cổng; phần còn lại chuyển tiếp cho CauHinh như cũ.
        String thamSoCong = args.length > 0 ? args[0] : null;
        String[] thamSoMongo = args.length > 1
                ? java.util.Arrays.copyOfRange(args, 1, args.length)
                : new String[0];

        int cong;
        CauHinh cauHinh;
        try {
            cong = MayChu.docCong(thamSoCong);
            cauHinh = CauHinh.doc(thamSoMongo);
        } catch (LuuTruException | CauHinh.CauHinhThieuException loi) {
            System.out.println();
            System.out.println("[X] " + loi.getMessage());
            return;
        }

        try (MongoStore kho = new MongoStore(cauHinh.getUri(), cauHinh.getTenDb())) {
            TrungTamService trungTam = new TrungTamService();
            napDuLieuBanDau(trungTam, kho);

            MayChu mayChu = new MayChu(cong, new XuLyLenh(trungTam, kho), kho);

            // Khi người dùng bấm Ctrl+C, JVM chạy hook này trước khi thoát nên
            // dữ liệu trong bộ nhớ kịp ghi xuống MongoDB thay vì mất trắng.
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                System.out.println();
                System.out.println("[i] Dang dung may chu, ghi du lieu xuong MongoDB...");
                try {
                    kho.luu(trungTam);
                    System.out.println("[v] Da luu xong.");
                } catch (LuuTruException loi) {
                    System.out.println("[!] Khong luu duoc: " + loi.getMessage());
                }
            }));

            mayChu.chay();

        } catch (LuuTruException loi) {
            inHuongDanLoiMongo(loi, cauHinh);
        } catch (IOException loi) {
            System.out.println();
            System.out.println("[X] Khong mo duoc cong " + cong + ": " + loi.getMessage());
            System.out.println();
            System.out.println("  Nguyen nhan thuong gap:");
            System.out.println("    - Da co mot may chu khac dang chay o cong nay.");
            System.out.println("      Kiem tra: netstat -ano | findstr :" + cong);
            System.out.println("    - Cong bi phan mem khac chiem. Thu doi cong:");
            System.out.println("      .\\run-server.ps1 5556");
        }
    }

    /** Giống bản chạy một máy: có dữ liệu thì nạp, trống thì sinh dữ liệu mẫu. */
    private static void napDuLieuBanDau(TrungTamService trungTam, MongoStore kho)
            throws LuuTruException {
        if (kho.coDuLieu()) {
            kho.nap(trungTam);
            System.out.printf("[i] Da nap tu MongoDB: %d sinh vien, %d nhan vien, %d thiet bi, "
                            + "%d yeu cau.%n",
                    trungTam.khoSinhVien().soLuong(), trungTam.khoNhanVien().soLuong(),
                    trungTam.khoThietBi().soLuong(), trungTam.khoYeuCau().soLuong());
        } else {
            try {
                DuLieuMau.nap(trungTam);
                kho.luu(trungTam);
                System.out.println("[i] Database trong, da tao du lieu mau de demo.");
            } catch (NghiepVuException loi) {
                System.out.println("[!] Loi khi nap du lieu mau: " + loi.getMessage());
            }
        }
    }

    private static void batBuocUtf8() {
        System.setOut(new PrintStream(
                new FileOutputStream(FileDescriptor.out), true, StandardCharsets.UTF_8));
        System.setErr(new PrintStream(
                new FileOutputStream(FileDescriptor.err), true, StandardCharsets.UTF_8));
    }

    private static void inHuongDanLoiMongo(LuuTruException loi, CauHinh cauHinh) {
        System.out.println();
        System.out.println("[X] " + loi.getMessage());
        System.out.println();
        System.out.println("  May chu can MongoDB dang chay tren chinh may nay.");
        System.out.println("  Kiem tra tren Windows:");
        System.out.println("    1. Mo PowerShell voi quyen Administrator");
        System.out.println("    2. Get-Service MongoDB          -> xem trang thai");
        System.out.println("    3. Start-Service MongoDB        -> khoi dong neu dang Stopped");
        System.out.println();
        System.out.println("  Dang dung: " + cauHinh.getUriAnToan() + "/" + cauHinh.getTenDb());
        System.out.println("  (" + cauHinh.moTaNguon() + ")");
    }
}
