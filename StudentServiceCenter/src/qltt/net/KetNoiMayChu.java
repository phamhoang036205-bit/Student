package qltt.net;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;

/**
 * Đầu nối phía client: giữ socket tới máy chủ và cung cấp một phương thức
 * {@link #goi(String, String...)} để phần giao diện gọi lệnh như gọi hàm.
 *
 * <p>Nhờ lớp này, {@code ConsoleMenu} phía client không phải biết gì về socket,
 * luồng byte hay serialize — nó chỉ gọi {@code goi("SV_DS")} rồi in kết quả.
 */
public class KetNoiMayChu implements AutoCloseable {

    /** Thời gian tối đa chờ bắt tay khi kết nối, tính bằng mili giây. */
    private static final int CHO_KET_NOI = 5000;

    private final String host;
    private final int cong;

    private final Socket socket;
    private final ObjectOutputStream ra;
    private final ObjectInputStream vao;

    /**
     * Mở kết nối tới máy chủ.
     *
     * @throws IOException khi máy chủ chưa chạy, sai địa chỉ, hoặc tường lửa chặn
     */
    public KetNoiMayChu(String host, int cong) throws IOException {
        this.host = host;
        this.cong = cong;

        this.socket = new Socket();
        // Đặt hạn chờ để chương trình báo lỗi sau 5 giây thay vì treo cả phút
        // khi gõ nhầm địa chỉ IP.
        this.socket.connect(new InetSocketAddress(host, cong), CHO_KET_NOI);

        // Thứ tự này phải khớp ngược với phía server: server tạo output trước,
        // nên client cũng tạo output trước rồi flush, sau đó mới mở input.
        this.ra = new ObjectOutputStream(socket.getOutputStream());
        this.ra.flush();
        this.vao = new ObjectInputStream(socket.getInputStream());
    }

    /**
     * Gửi một lệnh lên máy chủ và chờ kết quả.
     *
     * <p>Đây là chỗ duy nhất trong chương trình client thực sự nói chuyện qua
     * mạng. Lỗi đường truyền được gói lại thành {@link GoiTin} lỗi, nên phần
     * giao diện chỉ cần in thông điệp ra là xong — không phải bắt {@code IOException}
     * ở từng chức năng.
     */
    public GoiTin goi(String lenh, String... thamSo) {
        try {
            ra.writeObject(GoiTin.yeuCau(lenh, thamSo));
            ra.flush();
            ra.reset();

            Object doc = vao.readObject();
            if (doc instanceof GoiTin ketQua) {
                return ketQua;
            }
            return GoiTin.loi("Máy chủ trả về dữ liệu lạ, không đọc được.");

        } catch (IOException loi) {
            return GoiTin.loi("Mất kết nối tới máy chủ " + host + ":" + cong
                    + " (" + loi.getMessage() + "). Kiểm tra máy chủ còn chạy không.");
        } catch (ClassNotFoundException loi) {
            return GoiTin.loi("Phiên bản chương trình ở hai máy không khớp: " + loi.getMessage());
        }
    }

    /** Báo cho máy chủ biết sẽ ngắt, rồi đóng socket. */
    @Override
    public void close() {
        try {
            ra.writeObject(GoiTin.yeuCau(Lenh.THOAT));
            ra.flush();
        } catch (IOException loi) {
            // Máy chủ có thể đã tắt trước; không cần báo gì thêm khi đang thoát.
        }
        try {
            socket.close();
        } catch (IOException loi) {
            // Đóng socket thất bại cũng không còn ý nghĩa gì ở bước này.
        }
    }

    public String moTa() {
        return host + ":" + cong;
    }
}
