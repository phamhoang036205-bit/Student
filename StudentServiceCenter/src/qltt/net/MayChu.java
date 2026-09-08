package qltt.net;

import java.io.EOFException;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.Enumeration;
import java.util.concurrent.atomic.AtomicInteger;

import qltt.persistence.LuuTruException;
import qltt.persistence.MongoStore;

/**
 * Máy chủ TCP của hệ thống — chạy trên máy A, nơi có cài MongoDB.
 *
 * <p>Cách hoạt động: mở một {@link ServerSocket} ở cổng đã cho rồi lặp vô hạn
 * chờ client kết nối. Mỗi lần {@code accept()} trả về một {@link Socket}, server
 * sinh một luồng riêng phục vụ client đó, còn luồng chính lập tức quay lại chờ
 * client kế tiếp. Nhờ vậy nhiều máy client nối vào cùng lúc mà không phải xếp
 * hàng chờ nhau ở khâu kết nối.
 *
 * <p>Toàn bộ dữ liệu nghiệp vụ nằm ở phía server: client không hề mở kết nối
 * MongoDB, chỉ gửi lệnh và nhận kết quả.
 */
public class MayChu {

    /** Cổng mặc định. Chọn số lớn hơn 1024 để không cần quyền quản trị. */
    public static final int CONG_MAC_DINH = 5555;

    private static final DateTimeFormatter GIO = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final int cong;
    private final XuLyLenh xuLy;
    private final MongoStore kho;

    /** Đếm số client đang kết nối, dùng để đánh số phiên trong nhật ký. */
    private final AtomicInteger soPhien = new AtomicInteger();
    private final AtomicInteger dangKetNoi = new AtomicInteger();

    public MayChu(int cong, XuLyLenh xuLy, MongoStore kho) {
        this.cong = cong;
        this.xuLy = xuLy;
        this.kho = kho;
    }

    /**
     * Vòng lặp chính của server. Phương thức này không kết thúc cho tới khi
     * người dùng dừng chương trình bằng Ctrl+C.
     */
    public void chay() throws IOException {
        try (ServerSocket cong0 = new ServerSocket(cong)) {
            inTieuDe();
            while (true) {
                Socket client = cong0.accept();
                int stt = soPhien.incrementAndGet();
                // Luồng riêng cho mỗi client: luồng chính quay lại accept()
                // ngay lập tức nên client thứ hai không phải chờ client thứ nhất.
                Thread luong = new Thread(() -> phucVu(client, stt), "client-" + stt);
                luong.setDaemon(true);
                luong.start();
            }
        }
    }

    /**
     * Phục vụ trọn một phiên làm việc của một client: đọc gói tin, nhờ
     * {@link XuLyLenh} xử lý, ghi gói kết quả, lặp lại cho tới khi client ngắt.
     */
    private void phucVu(Socket client, int stt) {
        String diaChi = client.getInetAddress().getHostAddress();
        nhatKy(String.format("[+] Client #%d tu %s da ket noi (dang co %d may).",
                stt, diaChi, dangKetNoi.incrementAndGet()));

        // Quan trọng: tạo ObjectOutputStream TRƯỚC rồi flush(), vì phía kia
        // ObjectInputStream sẽ chặn cho tới khi đọc được phần header của luồng.
        // Nếu cả hai bên cùng tạo input trước thì hai máy chờ nhau vô hạn.
        try (Socket s = client;
             ObjectOutputStream ra = new ObjectOutputStream(s.getOutputStream());
             ObjectInputStream vao = tao(ra, s)) {

            while (true) {
                Object doc = vao.readObject();
                if (!(doc instanceof GoiTin goi)) {
                    ra.writeObject(GoiTin.loi("Gói tin không đúng định dạng."));
                    ra.flush();
                    continue;
                }
                if (Lenh.THOAT.equals(goi.getLenh())) {
                    nhatKy(String.format("[-] Client #%d (%s) xin ngat ket noi.", stt, diaChi));
                    break;
                }

                GoiTin ketQua = xuLy.xuLy(goi);
                nhatKy(String.format("    #%d %-16s -> %s", stt, goi.getLenh(),
                        ketQua.laThanhCong() ? "OK" : "LOI: " + ketQua.getThongDiep()));

                ra.writeObject(ketQua);
                ra.flush();
                // reset() xoá bộ nhớ đệm đối tượng đã gửi của luồng. Không có
                // dòng này, luồng giữ tham chiếu tới mọi gói tin đã gửi và bộ
                // nhớ server phình dần theo thời gian chạy.
                ra.reset();
            }

        } catch (EOFException | SocketException loi) {
            // Client tắt đột ngột (đóng cửa sổ, rút mạng) — chuyện bình thường,
            // chỉ ghi nhật ký chứ không coi là sự cố của server.
            nhatKy(String.format("[-] Client #%d (%s) mat ket noi.", stt, diaChi));
        } catch (IOException | ClassNotFoundException loi) {
            nhatKy(String.format("[!] Client #%d (%s) loi: %s", stt, diaChi, loi.getMessage()));
        } finally {
            nhatKy(String.format("    Con %d may dang ket noi.", dangKetNoi.decrementAndGet()));
        }
    }

    /** Tách riêng để bảo đảm luồng ra được flush trước khi mở luồng vào. */
    private ObjectInputStream tao(ObjectOutputStream ra, Socket s) throws IOException {
        ra.flush();
        return new ObjectInputStream(s.getInputStream());
    }

    private void inTieuDe() {
        System.out.println("=".repeat(74));
        System.out.println("  MAY CHU - QUAN LY TRUNG TAM DICH VU SINH VIEN DAI HOC");
        System.out.println("=".repeat(74));
        System.out.println("  Kho du lieu : " + kho.moTaNguon());
        System.out.println("  Cong lang nghe: " + cong);
        System.out.println();
        System.out.println("  Dia chi cho may client dien vao:");
        for (String ip : diaChiLan()) {
            System.out.printf("      %s:%d%n", ip, cong);
        }
        System.out.println();
        System.out.println("  Neu may client khong ket noi duoc, mo cong tren tuong lua:");
        System.out.println("      New-NetFirewallRule -DisplayName 'QLTT Server' "
                + "-Direction Inbound -LocalPort " + cong + " -Protocol TCP -Action Allow");
        System.out.println();
        System.out.println("  Ctrl+C de dung may chu.");
        System.out.println("-".repeat(74));
    }

    /**
     * Liệt kê địa chỉ IPv4 trong mạng LAN để người dùng biết gõ gì ở máy client.
     * Bỏ qua địa chỉ loopback (127.0.0.1) vì máy khác không dùng được.
     */
    private java.util.List<String> diaChiLan() {
        java.util.List<String> ds = new java.util.ArrayList<>();
        try {
            for (NetworkInterface card : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!card.isUp() || card.isLoopback()) {
                    continue;
                }
                for (Enumeration<InetAddress> e = card.getInetAddresses(); e.hasMoreElements(); ) {
                    InetAddress ia = e.nextElement();
                    if (ia.getAddress().length == 4) {   // chỉ lấy IPv4 cho gọn
                        ds.add(ia.getHostAddress());
                    }
                }
            }
        } catch (SocketException loi) {
            // Không liệt kê được thì thôi, không phải lỗi chết người.
        }
        if (ds.isEmpty()) {
            ds.add("127.0.0.1  (khong tim thay card mang - chi chay duoc tren cung may)");
        }
        return ds;
    }

    /** Nhật ký có mốc giờ, ghi ra màn hình máy chủ. */
    private static synchronized void nhatKy(String dong) {
        System.out.println("[" + LocalTime.now().format(GIO) + "] " + dong);
    }

    /** Đóng kết nối MongoDB khi máy chủ dừng. */
    public void dong() {
        kho.close();
    }

    /** Cho phép lớp khác (MainServer) biết cổng đang dùng. */
    public int getCong() {
        return cong;
    }

    /** Tiện ích: đọc cổng từ tham số dòng lệnh, sai thì dùng cổng mặc định. */
    public static int docCong(String s) throws LuuTruException {
        if (s == null || s.isBlank()) {
            return CONG_MAC_DINH;
        }
        try {
            int c = Integer.parseInt(s.trim());
            if (c < 1 || c > 65535) {
                throw new LuuTruException("Cong " + c + " nam ngoai khoang 1-65535.");
            }
            return c;
        } catch (NumberFormatException loi) {
            throw new LuuTruException("\"" + s + "\" khong phai so cong hop le.");
        }
    }
}
