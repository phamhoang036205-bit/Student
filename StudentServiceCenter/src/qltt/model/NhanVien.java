package qltt.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Lớp con của {@link NguoiDung}, đồng thời là lớp cha của {@link HoTroKyThuat}
 * và {@link HanhChinh} — tương ứng chuyên biệt hoá NHAN_VIEN trong mô hình EER.
 *
 * <p>Đây là ví dụ kế thừa <b>hai tầng</b>: NguoiDung → NhanVien → HoTroKyThuat.
 * Lớp này {@code abstract} vì mỗi bộ phận có quy tắc tiếp nhận yêu cầu khác nhau,
 * thể hiện qua phương thức trừu tượng {@link #coTheXuLy(YeuCau)}.
 */
public abstract class NhanVien extends NguoiDung {

    private String boPhan;

    private final List<YeuCau> dsYeuCau = new ArrayList<>();
    private final List<PhanHoi> dsPhanHoi = new ArrayList<>();

    protected NhanVien(String maNV, String hoTen, String boPhan, String email, String soDienThoai) {
        super(maNV, hoTen, email, soDienThoai);
        this.boPhan = boPhan;
    }

    /** Bí danh cho {@code getMa()}. */
    public String getMaNV() {
        return getMa();
    }

    public String getBoPhan() {
        return boPhan;
    }

    public void setBoPhan(String boPhan) {
        this.boPhan = boPhan;
    }

    public List<YeuCau> getDsYeuCau() {
        return Collections.unmodifiableList(dsYeuCau);
    }

    public List<PhanHoi> getDsPhanHoi() {
        return Collections.unmodifiableList(dsPhanHoi);
    }

    /**
     * Mỗi bộ phận chỉ nhận đúng loại yêu cầu thuộc chuyên môn của mình.
     * Đây là điểm đa hình quan trọng nhất của cây kế thừa NhanVien.
     */
    public abstract boolean coTheXuLy(YeuCau yeuCau);

    /** Mô tả bằng lời phạm vi công việc, dùng khi báo lỗi phân công. */
    public abstract String phamViXuLy();

    /** Gắn hai đầu của quan hệ XU_LY. Gọi sau khi service đã kiểm tra hợp lệ. */
    public void nhanXuLy(YeuCau yeuCau) {
        if (yeuCau == null || dsYeuCau.contains(yeuCau)) {
            return;
        }
        dsYeuCau.add(yeuCau);
        yeuCau.setNguoiXuLy(this);
    }

    /**
     * Gỡ hai đầu của quan hệ XU_LY — ngược lại với {@link #nhanXuLy(YeuCau)}.
     *
     * <p>Cần thiết khi phân công lại một yêu cầu sang nhân viên khác: nếu chỉ
     * gọi {@code nhanXuLy()} trên người mới mà không gỡ ở người cũ thì yêu cầu
     * nằm trong danh sách của cả hai. Hậu quả là {@link #soViecDangLam()} của
     * người cũ đếm dư vĩnh viễn, kéo theo không bao giờ xoá được nhân viên đó.
     */
    public void thoiXuLy(YeuCau yeuCau) {
        if (yeuCau == null) {
            return;
        }
        dsYeuCau.remove(yeuCau);
        // Chỉ cắt tham chiếu ngược khi nó đang trỏ về chính mình; nếu người
        // khác đã nhận việc rồi thì giữ nguyên, tránh xoá nhầm quan hệ mới.
        if (yeuCau.getNguoiXuLy() == this) {
            yeuCau.setNguoiXuLy(null);
        }
    }

    public void themPhanHoi(PhanHoi phanHoi) {
        if (phanHoi != null && !dsPhanHoi.contains(phanHoi)) {
            dsPhanHoi.add(phanHoi);
        }
    }

    /** Số yêu cầu chưa kết thúc mà nhân viên này đang giữ. */
    public long soViecDangLam() {
        return dsYeuCau.stream().filter(yc -> !yc.getTrangThai().laKetThuc()).count();
    }

    @Override
    public String hienThiThongTin() {
        return String.format("[%s] %s | %s (%s) | %s | %s | đang làm: %d việc",
                getMa(), getHoTen(), boPhan, vaiTro(), getEmail(), getSoDienThoai(), soViecDangLam());
    }
}
