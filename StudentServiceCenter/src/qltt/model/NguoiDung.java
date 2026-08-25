package qltt.model;

import java.util.Objects;

/**
 * Lớp cha của {@link SinhVien} và {@link NhanVien}.
 *
 * <p>Trong mô hình EER đây là kết quả của phép <b>tổng quát hoá</b>: các thuộc tính
 * dùng chung (HoTen, Email, SoDienThoai) được rút lên lớp cha NGUOI_DUNG.
 * Chuyển sang mô hình hướng đối tượng, tổng quát hoá trở thành <b>kế thừa</b>
 * và lớp cha được khai báo {@code abstract} vì không tồn tại "người dùng chung chung".
 */
public abstract class NguoiDung implements CoMa {

    private String maNguoiDung;
    private String hoTen;
    private String email;
    private String soDienThoai;

    protected NguoiDung(String maNguoiDung, String hoTen, String email, String soDienThoai) {
        this.maNguoiDung = maNguoiDung;
        this.hoTen = hoTen;
        this.email = email;
        this.soDienThoai = soDienThoai;
    }

    @Override
    public String getMa() {
        return maNguoiDung;
    }

    public String getMaNguoiDung() {
        return maNguoiDung;
    }

    public void setMaNguoiDung(String maNguoiDung) {
        this.maNguoiDung = maNguoiDung;
    }

    public String getHoTen() {
        return hoTen;
    }

    public void setHoTen(String hoTen) {
        this.hoTen = hoTen;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getSoDienThoai() {
        return soDienThoai;
    }

    public void setSoDienThoai(String soDienThoai) {
        this.soDienThoai = soDienThoai;
    }

    /** Mỗi lớp con tự quyết định cách hiển thị thông tin của mình (đa hình). */
    public abstract String hienThiThongTin();

    /** Tên vai trò dùng khi in danh sách chung. */
    public abstract String vaiTro();

    @Override
    public String toString() {
        return hienThiThongTin();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof NguoiDung khac)) {
            return false;
        }
        return Objects.equals(maNguoiDung, khac.maNguoiDung);
    }

    @Override
    public int hashCode() {
        return Objects.hash(maNguoiDung);
    }
}
