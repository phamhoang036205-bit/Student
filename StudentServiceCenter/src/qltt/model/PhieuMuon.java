package qltt.model;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

/**
 * <b>Class trung gian — Quy tắc chuyển đổi số 4.</b>
 *
 * <p>Mô hình EER có hai quan hệ nhiều-nhiều:
 * <ul>
 *   <li>YEU_CAU <b>N:M</b> THIET_BI (LIEN_QUAN)</li>
 *   <li>THIET_BI <b>N:M</b> SINH_VIEN (DUOC_MUON_BOI)</li>
 * </ul>
 *
 * <p>Java không biểu diễn trực tiếp được quan hệ N:M có kèm thuộc tính, nên cả hai
 * được khử thành class này. Nó giữ ba tham chiếu 1:1 (thiết bị, sinh viên, yêu cầu)
 * và mang các thuộc tính vốn thuộc về quan hệ — {@code ngayMuon},
 * {@code ngayTraDuKien}, {@code ngayTraThucTe} (quy tắc số 5).
 */
public class PhieuMuon implements CoMa {

    private static final DateTimeFormatter DINH_DANG_NGAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private String maPhieu;

    private final ThietBi thietBi;
    private final SinhVien sinhVien;
    private final MuonThietBi yeuCau;

    private LocalDate ngayMuon;
    private LocalDate ngayTraDuKien;
    private LocalDate ngayTraThucTe;

    public PhieuMuon(String maPhieu, ThietBi thietBi, SinhVien sinhVien, MuonThietBi yeuCau,
                     LocalDate ngayMuon, LocalDate ngayTraDuKien) {
        this.maPhieu = maPhieu;
        this.thietBi = thietBi;
        this.sinhVien = sinhVien;
        this.yeuCau = yeuCau;
        this.ngayMuon = ngayMuon;
        this.ngayTraDuKien = ngayTraDuKien;
    }

    @Override
    public String getMa() {
        return maPhieu;
    }

    public String getMaPhieu() {
        return maPhieu;
    }

    public void setMaPhieu(String maPhieu) {
        this.maPhieu = maPhieu;
    }

    public ThietBi getThietBi() {
        return thietBi;
    }

    public SinhVien getSinhVien() {
        return sinhVien;
    }

    public MuonThietBi getYeuCau() {
        return yeuCau;
    }

    public LocalDate getNgayMuon() {
        return ngayMuon;
    }

    public void setNgayMuon(LocalDate ngayMuon) {
        this.ngayMuon = ngayMuon;
    }

    public LocalDate getNgayTraDuKien() {
        return ngayTraDuKien;
    }

    public void setNgayTraDuKien(LocalDate ngayTraDuKien) {
        this.ngayTraDuKien = ngayTraDuKien;
    }

    public LocalDate getNgayTraThucTe() {
        return ngayTraThucTe;
    }

    public void setNgayTraThucTe(LocalDate ngayTraThucTe) {
        this.ngayTraThucTe = ngayTraThucTe;
    }

    public boolean daTra() {
        return ngayTraThucTe != null;
    }

    /**
     * Trễ hạn: đã trả sau ngày hẹn, hoặc chưa trả mà hôm nay đã quá ngày hẹn.
     */
    public boolean treHan() {
        if (ngayTraDuKien == null) {
            return false;
        }
        LocalDate mocSoSanh = daTra() ? ngayTraThucTe : LocalDate.now();
        return mocSoSanh.isAfter(ngayTraDuKien);
    }

    public long soNgayTre() {
        if (!treHan()) {
            return 0;
        }
        LocalDate mocSoSanh = daTra() ? ngayTraThucTe : LocalDate.now();
        return ChronoUnit.DAYS.between(ngayTraDuKien, mocSoSanh);
    }

    @Override
    public String toString() {
        String trangThai = daTra()
                ? "đã trả " + ngayTraThucTe.format(DINH_DANG_NGAY)
                : "CHƯA TRẢ";
        if (treHan()) {
            trangThai += String.format(" (trễ %d ngày)", soNgayTre());
        }
        return String.format("[%s] %s ← %s | mượn %s, hẹn trả %s | %s | YC: %s",
                maPhieu,
                thietBi == null ? "?" : thietBi.getTenTB(),
                sinhVien == null ? "?" : sinhVien.getHoTen() + " (" + sinhVien.getMaSV() + ")",
                ngayMuon == null ? "?" : ngayMuon.format(DINH_DANG_NGAY),
                ngayTraDuKien == null ? "?" : ngayTraDuKien.format(DINH_DANG_NGAY),
                trangThai,
                yeuCau == null ? "?" : yeuCau.getMa());
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof PhieuMuon khac)) {
            return false;
        }
        return Objects.equals(maPhieu, khac.maPhieu);
    }

    @Override
    public int hashCode() {
        return Objects.hash(maPhieu);
    }
}
