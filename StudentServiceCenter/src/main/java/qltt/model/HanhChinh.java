package qltt.model;

/**
 * Bộ phận hành chính — tiếp nhận yêu cầu tư vấn học vụ và xin giấy tờ.
 */
public class HanhChinh extends NhanVien {

    public HanhChinh(String maNV, String hoTen, String email, String soDienThoai) {
        super(maNV, hoTen, "Hành chính", email, soDienThoai);
    }

    @Override
    public boolean coTheXuLy(YeuCau yeuCau) {
        return yeuCau instanceof HocVu || yeuCau instanceof GiayTo;
    }

    @Override
    public String phamViXuLy() {
        return "chỉ yêu cầu Học vụ và Giấy tờ";
    }

    @Override
    public String vaiTro() {
        return "Hành chính";
    }

    /** Sinh nội dung giấy xác nhận cho một yêu cầu giấy tờ. */
    public String inGiayXacNhan(GiayTo yeuCau) {
        SinhVien sv = yeuCau.getNguoiGui();
        return String.format(
                "===== GIẤY %s =====%n"
                        + "Sinh viên : %s (%s)%n"
                        + "Lớp/Khoa  : %s - %s%n"
                        + "Số bản    : %d%n"
                        + "Người cấp : %s (%s)%n"
                        + "====================",
                yeuCau.getLoaiGiay().toUpperCase(),
                sv == null ? "?" : sv.getHoTen(),
                sv == null ? "?" : sv.getMaSV(),
                sv == null ? "?" : sv.getLop(),
                sv == null ? "?" : sv.getKhoa(),
                yeuCau.getSoBanCan(),
                getHoTen(), getMa());
    }
}
