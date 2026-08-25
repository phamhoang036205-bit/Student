package qltt.model;

import java.time.LocalDate;

/**
 * Yêu cầu tư vấn học vụ: đăng ký học phần, chuyển ngành, gia hạn thời gian học...
 */
public class HocVu extends YeuCau {

    private String monHocLienQuan;
    private String hocKy;

    public HocVu(String maYC, LocalDate ngayGui, String noiDung, LoaiYeuCau loai,
                 String monHocLienQuan, String hocKy) {
        super(maYC, ngayGui, noiDung, loai);
        this.monHocLienQuan = monHocLienQuan;
        this.hocKy = hocKy;
    }

    public String getMonHocLienQuan() {
        return monHocLienQuan;
    }

    public void setMonHocLienQuan(String monHocLienQuan) {
        this.monHocLienQuan = monHocLienQuan;
    }

    public String getHocKy() {
        return hocKy;
    }

    public void setHocKy(String hocKy) {
        this.hocKy = hocKy;
    }

    @Override
    public int soNgayXuLyToiDa() {
        return 5;
    }

    @Override
    public String tenLoaiYeuCau() {
        return "Học vụ";
    }

    @Override
    public String moTaChiTiet() {
        return String.format("Học vụ [%s] — %s | Môn: %s | Học kỳ: %s | Hạn: %s",
                getMa(), getNoiDung(),
                monHocLienQuan == null || monHocLienQuan.isBlank() ? "(không)" : monHocLienQuan,
                hocKy == null || hocKy.isBlank() ? "(không)" : hocKy,
                getHanXuLy() == null ? "?" : getHanXuLy().format(DINH_DANG_NGAY));
    }
}
