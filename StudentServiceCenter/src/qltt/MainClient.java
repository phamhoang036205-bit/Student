package qltt;

import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import qltt.net.GoiTin;
import qltt.net.KetNoiMayChu;
import qltt.net.Lenh;
import qltt.net.MayChu;
import qltt.ui.MenuClient;

/**
 * Điểm khởi động phía <b>MÁY CLIENT</b> (chạy trên máy B, C...).
 *
 * <p>Client không cài MongoDB và không giữ dữ liệu: mọi thao tác đều gửi lệnh
 * sang máy chủ qua socket TCP rồi in kết quả nhận về. Nhiều máy client có thể
 * chạy đồng thời, cùng nhìn thấy một kho dữ liệu duy nhất trên máy chủ.
 *
 * <p>Tham số dòng lệnh (đều tuỳ chọn):
 * <pre>
 *   java qltt.MainClient [dia-chi-may-chu] [cong]
 * </pre>
 * Ví dụ: {@code java qltt.MainClient 192.168.1.10 5555}
 *
 * <p>Thiếu tham số thì chương trình hỏi trực tiếp trên màn hình.
 */
public class MainClient {

    public static void main(String[] args) {
        batBuocUtf8();

        String host = args.length > 0 ? args[0] : hoiHost();
        int cong;
        try {
            cong = args.length > 1 ? Integer.parseInt(args[1]) : MayChu.CONG_MAC_DINH;
        } catch (NumberFormatException loi) {
            System.out.println("[X] Cổng \"" + args[1] + "\" không phải số. Dùng cổng mặc định "
                    + MayChu.CONG_MAC_DINH + ".");
            cong = MayChu.CONG_MAC_DINH;
        }

        System.out.println();
        System.out.println("  Đang kết nối tới " + host + ":" + cong + " ...");

        try (KetNoiMayChu ketNoi = new KetNoiMayChu(host, cong)) {
            // Bắt tay: gửi một lệnh CHAO để chắc chắn phía kia đúng là máy chủ
            // của chương trình này, chứ không phải một dịch vụ lạ trùng cổng.
            GoiTin chao = ketNoi.goi(Lenh.CHAO);
            if (!chao.laThanhCong()) {
                System.out.println("  [X] " + chao.getThongDiep());
                return;
            }
            System.out.println("  [v] " + chao.getThongDiep());

            new MenuClient(ketNoi).chay();
            System.out.println("  Đã ngắt kết nối. Tạm biệt!");

        } catch (IOException loi) {
            inHuongDanLoiKetNoi(host, cong, loi);
        }
    }

    /** Hỏi địa chỉ máy chủ khi người dùng chạy không kèm tham số. */
    private static String hoiHost() {
        System.out.println();
        System.out.println("=".repeat(74));
        System.out.println("  MÁY CLIENT — QUẢN LÝ TRUNG TÂM DỊCH VỤ SINH VIÊN");
        System.out.println("=".repeat(74));
        System.out.println("  Nhập địa chỉ IP của máy chủ (xem trên màn hình máy chủ).");
        System.out.println("  Enter để dùng 127.0.0.1 — chỉ đúng khi thử trên cùng một máy.");
        System.out.print("  Địa chỉ máy chủ: ");

        java.util.Scanner sc = new java.util.Scanner(System.in);
        String s = sc.hasNextLine() ? sc.nextLine().trim() : "";
        return s.isEmpty() ? "127.0.0.1" : s;
    }

    private static void batBuocUtf8() {
        System.setOut(new PrintStream(
                new FileOutputStream(FileDescriptor.out), true, StandardCharsets.UTF_8));
        System.setErr(new PrintStream(
                new FileOutputStream(FileDescriptor.err), true, StandardCharsets.UTF_8));
    }

    private static void inHuongDanLoiKetNoi(String host, int cong, IOException loi) {
        System.out.println();
        System.out.println("  [X] Không kết nối được tới " + host + ":" + cong);
        System.out.println("      Lý do: " + loi.getMessage());
        System.out.println();
        System.out.println("  Kiểm tra lần lượt:");
        System.out.println("    1. Máy chủ đã chạy chưa?");
        System.out.println("       Trên máy chủ mở PowerShell:  .\\run-server.ps1");
        System.out.println();
        System.out.println("    2. Địa chỉ IP có đúng không?");
        System.out.println("       Trên máy chủ gõ:  ipconfig");
        System.out.println("       Lấy dòng IPv4 Address của card đang nối mạng.");
        System.out.println();
        System.out.println("    3. Hai máy có cùng mạng LAN / Wi-Fi không?");
        System.out.println("       Thử:  ping " + host);
        System.out.println();
        System.out.println("    4. Tường lửa máy chủ có chặn cổng " + cong + " không?");
        System.out.println("       Trên máy chủ chạy PowerShell quyền Administrator:");
        System.out.println("       New-NetFirewallRule -DisplayName 'QLTT Server' "
                + "-Direction Inbound -LocalPort " + cong + " -Protocol TCP -Action Allow");
    }
}
