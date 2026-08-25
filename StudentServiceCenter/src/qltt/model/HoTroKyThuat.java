package qltt.model;

/**
 * Bộ phận hỗ trợ kỹ thuật — chỉ tiếp nhận yêu cầu mượn thiết bị.
 */
public class HoTroKyThuat extends NhanVien {

    public HoTroKyThuat(String maNV, String hoTen, String email, String soDienThoai) {
        super(maNV, hoTen, "Hỗ trợ kỹ thuật", email, soDienThoai);
    }

    @Override
    public boolean coTheXuLy(YeuCau yeuCau) {
        return yeuCau instanceof MuonThietBi;
    }

    @Override
    public String phamViXuLy() {
        return "chỉ yêu cầu Mượn thiết bị";
    }

    @Override
    public String vaiTro() {
        return "Hỗ trợ kỹ thuật";
    }

    /** Kiểm tra thiết bị trước khi cho mượn. */
    public boolean kiemTraThietBi(ThietBi thietBi) {
        return thietBi != null && thietBi.khaDung();
    }
}
