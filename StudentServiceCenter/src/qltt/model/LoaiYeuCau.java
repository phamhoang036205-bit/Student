package qltt.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Danh mục phân loại yêu cầu. Phía "1" của quan hệ THUOC_LOAI (1:N),
 * nên giữ một {@code List} các yêu cầu thuộc loại này.
 */
public class LoaiYeuCau implements CoMa {

    private String maLoai;
    private String tenLoai;
    private String moTa;

    private final List<YeuCau> dsYeuCau = new ArrayList<>();

    public LoaiYeuCau(String maLoai, String tenLoai, String moTa) {
        this.maLoai = maLoai;
        this.tenLoai = tenLoai;
        this.moTa = moTa;
    }

    @Override
    public String getMa() {
        return maLoai;
    }

    public String getMaLoai() {
        return maLoai;
    }

    public void setMaLoai(String maLoai) {
        this.maLoai = maLoai;
    }

    public String getTenLoai() {
        return tenLoai;
    }

    public void setTenLoai(String tenLoai) {
        this.tenLoai = tenLoai;
    }

    public String getMoTa() {
        return moTa;
    }

    public void setMoTa(String moTa) {
        this.moTa = moTa;
    }

    public List<YeuCau> getDsYeuCau() {
        return Collections.unmodifiableList(dsYeuCau);
    }

    /** Gắn đầu "1" của quan hệ THUOC_LOAI. Gọi bởi tầng nghiệp vụ sau khi tạo yêu cầu. */
    public void themYeuCau(YeuCau yeuCau) {
        if (yeuCau != null && !dsYeuCau.contains(yeuCau)) {
            dsYeuCau.add(yeuCau);
        }
    }

    @Override
    public String toString() {
        return String.format("[%s] %s — %s (%d yêu cầu)", maLoai, tenLoai, moTa, dsYeuCau.size());
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof LoaiYeuCau khac)) {
            return false;
        }
        return Objects.equals(maLoai, khac.maLoai);
    }

    @Override
    public int hashCode() {
        return Objects.hash(maLoai);
    }
}
