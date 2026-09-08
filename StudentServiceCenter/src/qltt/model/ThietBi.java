package qltt.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Tài sản cho sinh viên mượn. Trong EER, THIET_BI tham gia hai quan hệ N:M
 * (LIEN_QUAN với YEU_CAU và DUOC_MUON_BOI với SINH_VIEN); cả hai đã được khử
 * qua class trung gian {@link PhieuMuon}, nên ở đây chỉ giữ danh sách phiếu mượn.
 */
public class ThietBi implements CoMa {

    private String maTB;
    private String tenTB;
    private String loaiTB;
    private TinhTrangThietBi tinhTrang;

    private final List<PhieuMuon> dsPhieuMuon = new ArrayList<>();

    public ThietBi(String maTB, String tenTB, String loaiTB, TinhTrangThietBi tinhTrang) {
        this.maTB = maTB;
        this.tenTB = tenTB;
        this.loaiTB = loaiTB;
        this.tinhTrang = tinhTrang == null ? TinhTrangThietBi.CON_DUNG : tinhTrang;
    }

    @Override
    public String getMa() {
        return maTB;
    }

    public String getMaTB() {
        return maTB;
    }

    public void setMaTB(String maTB) {
        this.maTB = maTB;
    }

    public String getTenTB() {
        return tenTB;
    }

    public void setTenTB(String tenTB) {
        this.tenTB = tenTB;
    }

    public String getLoaiTB() {
        return loaiTB;
    }

    public void setLoaiTB(String loaiTB) {
        this.loaiTB = loaiTB;
    }

    public TinhTrangThietBi getTinhTrang() {
        return tinhTrang;
    }

    public void setTinhTrang(TinhTrangThietBi tinhTrang) {
        this.tinhTrang = tinhTrang;
    }

    public List<PhieuMuon> getDsPhieuMuon() {
        return Collections.unmodifiableList(dsPhieuMuon);
    }

    public void themPhieuMuon(PhieuMuon phieu) {
        if (phieu != null && !dsPhieuMuon.contains(phieu)) {
            dsPhieuMuon.add(phieu);
        }
    }

    /** Chỉ thiết bị còn dùng và chưa cho ai mượn mới cho mượn được. */
    public boolean khaDung() {
        return tinhTrang == TinhTrangThietBi.CON_DUNG;
    }

    public void danhDauDangMuon() {
        this.tinhTrang = TinhTrangThietBi.DANG_MUON;
    }

    /**
     * Đưa thiết bị về trạng thái cho mượn được sau khi sinh viên trả.
     *
     * <p>Không đụng tới thiết bị đang {@code HONG}: hỏng thì trả về vẫn hỏng,
     * phải sửa xong mới cho mượn tiếp. Mọi trạng thái còn lại đều chuyển về
     * {@code CON_DUNG} — nếu chỉ xử lý đúng {@code DANG_MUON} thì thiết bị nào
     * lệch trạng thái sẽ kẹt vĩnh viễn ở "đã cho mượn" dù đã trả.
     */
    public void danhDauTraVe() {
        if (tinhTrang != TinhTrangThietBi.HONG) {
            this.tinhTrang = TinhTrangThietBi.CON_DUNG;
        }
    }

    /** Phiếu mượn đang mở của thiết bị này (nếu đang cho mượn). */
    public PhieuMuon phieuDangMo() {
        return dsPhieuMuon.stream().filter(p -> !p.daTra()).findFirst().orElse(null);
    }

    @Override
    public String toString() {
        return String.format("[%s] %-24s | %-12s | %s", maTB, tenTB, loaiTB, tinhTrang.getNhan());
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ThietBi khac)) {
            return false;
        }
        return Objects.equals(maTB, khac.maTB);
    }

    @Override
    public int hashCode() {
        return Objects.hash(maTB);
    }
}
