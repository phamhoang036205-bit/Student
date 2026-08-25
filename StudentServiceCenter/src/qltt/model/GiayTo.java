package qltt.model;

import java.time.LocalDate;

/**
 * Yêu cầu xin giấy xác nhận: giấy sinh viên, hoàn thành chương trình, học bổng...
 */
public class GiayTo extends YeuCau {

    private String loaiGiay;
    private int soBanCan;

    public GiayTo(String maYC, LocalDate ngayGui, String noiDung, LoaiYeuCau loai,
                  String loaiGiay, int soBanCan) {
        super(maYC, ngayGui, noiDung, loai);
        this.loaiGiay = loaiGiay;
        this.soBanCan = Math.max(1, soBanCan);
    }

    public String getLoaiGiay() {
        return loaiGiay;
    }

    public void setLoaiGiay(String loaiGiay) {
        this.loaiGiay = loaiGiay;
    }

    public int getSoBanCan() {
        return soBanCan;
    }

    public void setSoBanCan(int soBanCan) {
        this.soBanCan = Math.max(1, soBanCan);
    }

    @Override
    public int soNgayXuLyToiDa() {
        return 3;
    }

    @Override
    public String tenLoaiYeuCau() {
        return "Giấy tờ";
    }

    @Override
    public String moTaChiTiet() {
        return String.format("Giấy tờ [%s] — %s | Loại giấy: %s | Số bản: %d | Hạn: %s",
                getMa(), getNoiDung(), loaiGiay, soBanCan,
                getHanXuLy() == null ? "?" : getHanXuLy().format(DINH_DANG_NGAY));
    }
}
