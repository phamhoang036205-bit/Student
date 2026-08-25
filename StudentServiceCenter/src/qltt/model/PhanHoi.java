package qltt.model;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/**
 * Nội dung trả lời / cập nhật trạng thái gửi cho sinh viên.
 *
 * <p>Là phía "N" của cả hai quan hệ CO (với YEU_CAU) và TAO (với NHAN_VIEN),
 * nên theo quy tắc số 3 chỉ giữ hai tham chiếu đơn.
 */
public class PhanHoi implements CoMa {

    private static final DateTimeFormatter DINH_DANG_NGAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private String maPH;
    private LocalDate ngayPH;
    private String noiDungPhanHoi;
    private TrangThaiYeuCau trangThaiCapNhat;

    private final YeuCau yeuCau;
    private final NhanVien nguoiPhanHoi;

    public PhanHoi(String maPH, LocalDate ngayPH, String noiDungPhanHoi,
                   TrangThaiYeuCau trangThaiCapNhat, YeuCau yeuCau, NhanVien nguoiPhanHoi) {
        this.maPH = maPH;
        this.ngayPH = ngayPH;
        this.noiDungPhanHoi = noiDungPhanHoi;
        this.trangThaiCapNhat = trangThaiCapNhat;
        this.yeuCau = yeuCau;
        this.nguoiPhanHoi = nguoiPhanHoi;
    }

    @Override
    public String getMa() {
        return maPH;
    }

    public String getMaPH() {
        return maPH;
    }

    public void setMaPH(String maPH) {
        this.maPH = maPH;
    }

    public LocalDate getNgayPH() {
        return ngayPH;
    }

    public void setNgayPH(LocalDate ngayPH) {
        this.ngayPH = ngayPH;
    }

    public String getNoiDungPhanHoi() {
        return noiDungPhanHoi;
    }

    public void setNoiDungPhanHoi(String noiDungPhanHoi) {
        this.noiDungPhanHoi = noiDungPhanHoi;
    }

    public TrangThaiYeuCau getTrangThaiCapNhat() {
        return trangThaiCapNhat;
    }

    public void setTrangThaiCapNhat(TrangThaiYeuCau trangThaiCapNhat) {
        this.trangThaiCapNhat = trangThaiCapNhat;
    }

    public YeuCau getYeuCau() {
        return yeuCau;
    }

    public NhanVien getNguoiPhanHoi() {
        return nguoiPhanHoi;
    }

    @Override
    public String toString() {
        return String.format("[%s] %s | YC: %s | %s → %s | \"%s\"",
                maPH,
                ngayPH == null ? "?" : ngayPH.format(DINH_DANG_NGAY),
                yeuCau == null ? "?" : yeuCau.getMa(),
                nguoiPhanHoi == null ? "?" : nguoiPhanHoi.getHoTen(),
                trangThaiCapNhat == null ? "(giữ nguyên)" : trangThaiCapNhat.getNhan(),
                noiDungPhanHoi);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof PhanHoi khac)) {
            return false;
        }
        return Objects.equals(maPH, khac.maPH);
    }

    @Override
    public int hashCode() {
        return Objects.hash(maPH);
    }
}
