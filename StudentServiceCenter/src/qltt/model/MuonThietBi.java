package qltt.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Yêu cầu mượn thiết bị học tập.
 *
 * <p>Trong mô hình EER có quan hệ LIEN_QUAN giữa YEU_CAU và THIET_BI với bội số
 * <b>N:M</b>, kèm các thuộc tính ngày mượn / ngày trả. Theo quy tắc chuyển đổi
 * số 4, quan hệ này được khử bằng class trung gian {@link PhieuMuon}: ở đây ta
 * chỉ giữ danh sách phiếu mượn, không giữ trực tiếp danh sách thiết bị.
 */
public class MuonThietBi extends YeuCau {

    private LocalDate ngayMuonDuKien;
    private LocalDate ngayTraDuKien;

    private final List<PhieuMuon> dsPhieuMuon = new ArrayList<>();

    public MuonThietBi(String maYC, LocalDate ngayGui, String noiDung, LoaiYeuCau loai,
                       LocalDate ngayMuonDuKien, LocalDate ngayTraDuKien) {
        super(maYC, ngayGui, noiDung, loai);
        this.ngayMuonDuKien = ngayMuonDuKien;
        this.ngayTraDuKien = ngayTraDuKien;
    }

    public LocalDate getNgayMuonDuKien() {
        return ngayMuonDuKien;
    }

    public void setNgayMuonDuKien(LocalDate ngayMuonDuKien) {
        this.ngayMuonDuKien = ngayMuonDuKien;
    }

    public LocalDate getNgayTraDuKien() {
        return ngayTraDuKien;
    }

    public void setNgayTraDuKien(LocalDate ngayTraDuKien) {
        this.ngayTraDuKien = ngayTraDuKien;
    }

    public List<PhieuMuon> getDsPhieuMuon() {
        return Collections.unmodifiableList(dsPhieuMuon);
    }

    public void themPhieuMuon(PhieuMuon phieu) {
        if (phieu != null && !dsPhieuMuon.contains(phieu)) {
            dsPhieuMuon.add(phieu);
        }
    }

    /** Các thiết bị đang được mượn theo yêu cầu này (chưa trả). */
    public List<ThietBi> thietBiDangGiu() {
        return dsPhieuMuon.stream()
                .filter(p -> !p.daTra())
                .map(PhieuMuon::getThietBi)
                .collect(Collectors.toList());
    }

    @Override
    public int soNgayXuLyToiDa() {
        return 1;
    }

    @Override
    public String tenLoaiYeuCau() {
        return "Mượn thiết bị";
    }

    @Override
    public String moTaChiTiet() {
        // Thiết bị có thể null: PhieuMuon.toString() và MongoStore.nap() đều
        // chấp nhận phiếu mất tham chiếu thiết bị, nên chỗ này cũng phải chịu
        // được thay vì ném NullPointerException làm sập cả menu.
        String tenTB = dsPhieuMuon.isEmpty()
                ? "(chưa cấp thiết bị)"
                : dsPhieuMuon.stream()
                        .map(p -> (p.getThietBi() == null ? "?" : p.getThietBi().getTenTB())
                                + (p.daTra() ? " (đã trả)" : ""))
                        .collect(Collectors.joining(", "));
        return String.format("Mượn thiết bị [%s] — %s | Mượn: %s → Trả: %s | Thiết bị: %s | Hạn XL: %s",
                getMa(), getNoiDung(),
                ngayMuonDuKien == null ? "?" : ngayMuonDuKien.format(DINH_DANG_NGAY),
                ngayTraDuKien == null ? "?" : ngayTraDuKien.format(DINH_DANG_NGAY),
                tenTB,
                getHanXuLy() == null ? "?" : getHanXuLy().format(DINH_DANG_NGAY));
    }
}
