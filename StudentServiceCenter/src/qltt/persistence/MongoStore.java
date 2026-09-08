package qltt.persistence;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.mongodb.ConnectionString;
import com.mongodb.MongoClientSettings;
import com.mongodb.MongoException;
import com.mongodb.MongoTimeoutException;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Indexes;

import org.bson.Document;

import qltt.model.GiayTo;
import qltt.model.GioiTinh;
import qltt.model.HanhChinh;
import qltt.model.HoTroKyThuat;
import qltt.model.HocVu;
import qltt.model.LoaiYeuCau;
import qltt.model.MuonThietBi;
import qltt.model.NhanVien;
import qltt.model.PhanHoi;
import qltt.model.PhieuMuon;
import qltt.model.SinhVien;
import qltt.model.ThietBi;
import qltt.model.TinhTrangThietBi;
import qltt.model.TrangThaiYeuCau;
import qltt.model.YeuCau;
import qltt.service.TrungTamService;
import qltt.util.CauHinh;

/**
 * Lưu và nạp toàn bộ dữ liệu vào MongoDB.
 *
 * <p>Mỗi thực thể là một collection, khoá chính của thực thể được dùng luôn làm
 * {@code _id} của document. Các tham chiếu giữa đối tượng được ghi bằng <b>mã</b>
 * rồi nối lại khi nạp, theo đúng thứ tự phụ thuộc:
 * loại → sinh viên → nhân viên → thiết bị → yêu cầu → phản hồi → phiếu mượn.
 *
 * <p>Ba cây kế thừa được biểu diễn bằng trường phân biệt {@code kieu}; nhờ MongoDB
 * không cố định lược đồ, mỗi lớp con chỉ cần ghi thêm đúng những trường của riêng
 * nó (ví dụ {@code monHocLienQuan} chỉ có ở document kiểu {@code HOCVU}).
 */
public class MongoStore implements AutoCloseable {

    private static final String C_LOAI = "loai";
    private static final String C_SINHVIEN = "sinhvien";
    private static final String C_NHANVIEN = "nhanvien";
    private static final String C_THIETBI = "thietbi";
    private static final String C_YEUCAU = "yeucau";
    private static final String C_PHANHOI = "phanhoi";
    private static final String C_PHIEUMUON = "phieumuon";

    /** Thời gian chờ khi MongoDB chạy ngay trên máy — sai thì biết lỗi ngay. */
    private static final int CHO_CUC_BO_GIAY = 3;

    /**
     * Thời gian chờ khi kết nối qua mạng (MongoDB Atlas): còn phải tra DNS SRV rồi
     * bắt tay TLS, nên lần đầu chậm hơn hẳn.
     */
    private static final int CHO_TU_XA_GIAY = 20;

    private final String uri;
    private final String tenDb;
    private final int choGiay;
    private final MongoClient mayKhach;
    private final MongoDatabase db;

    /**
     * Mở kết nối tới MongoDB.
     *
     * @throws LuuTruException nếu không liên lạc được với máy chủ trong thời gian chờ
     */
    public MongoStore(String uri, String tenDb) throws LuuTruException {
        // Driver ghi log INFO khá nhiều, hạ mức xuống để không làm rối menu.
        Logger.getLogger("org.mongodb.driver").setLevel(Level.SEVERE);

        this.uri = uri;
        this.tenDb = tenDb;
        this.choGiay = thoiGianCho(uri);
        try {
            MongoClientSettings caiDat = MongoClientSettings.builder()
                    .applyConnectionString(new ConnectionString(uri))
                    // Mặc định driver chờ 30 giây mới báo lỗi — quá lâu cho một
                    // chương trình console, nên rút ngắn tuỳ theo kết nối gần hay xa.
                    .applyToClusterSettings(b ->
                            b.serverSelectionTimeout(choGiay, TimeUnit.SECONDS))
                    .build();
            this.mayKhach = MongoClients.create(caiDat);
            this.db = mayKhach.getDatabase(tenDb);
            this.db.runCommand(new Document("ping", 1));
        } catch (MongoException | IllegalArgumentException loi) {
            throw new LuuTruException("Không kết nối được MongoDB tại "
                    + CauHinh.anMatKhau(uri) + " — " + lyDoNgan(loi, choGiay), loi);
        }
    }

    /**
     * Chọn thời gian chờ theo dạng URI. Có thể ghi đè bằng
     * {@code -Dmongodb.timeout=<giây>} nếu mạng chậm hơn nữa.
     */
    private static int thoiGianCho(String uri) {
        String ghiDe = System.getProperty("mongodb.timeout");
        if (ghiDe != null && !ghiDe.isBlank()) {
            try {
                int giay = Integer.parseInt(ghiDe.trim());
                if (giay > 0) {
                    return giay;
                }
            } catch (NumberFormatException bqua) {
                // giá trị không phải số thì bỏ qua, dùng cách chọn tự động bên dưới
            }
        }
        boolean cucBo = uri != null
                && (uri.contains("127.0.0.1") || uri.contains("localhost"))
                && !uri.startsWith("mongodb+srv://");
        return cucBo ? CHO_CUC_BO_GIAY : CHO_TU_XA_GIAY;
    }

    /** Thời gian chờ thực tế đang dùng, để thông báo lỗi nói đúng con số. */
    public int getChoGiay() {
        return choGiay;
    }

    /**
     * Driver ném ra thông điệp rất dài kèm nguyên trạng thái cluster, và với
     * {@code MongoTimeoutException} thì nguyên nhân thật nằm trong phần văn bản
     * chứ không phải ở chuỗi {@code getCause()}. Hàm này rút ra câu ngắn gọn.
     */
    private static String lyDoNgan(Throwable loi, int choGiay) {
        if (loi instanceof MongoTimeoutException) {
            String vanBan = String.valueOf(loi.getMessage());
            if (vanBan.contains("Connection refused")) {
                return "máy chủ từ chối kết nối (Connection refused) — MongoDB chưa chạy "
                        + "hoặc sai host/cổng";
            }
            if (vanBan.contains("UnknownHost") || vanBan.contains("nodename nor servname")) {
                return "không phân giải được tên máy chủ trong URI";
            }
            if (vanBan.contains("Authentication failed")
                    || vanBan.contains("bad auth")
                    || vanBan.contains("AuthenticationFailed")) {
                return "sai tên đăng nhập hoặc mật khẩu";
            }
            return String.format("hết thời gian chờ %d giây, không máy chủ nào phản hồi "
                    + "(mạng chậm thì nới thêm bằng -Dmongodb.timeout=<giây>)", choGiay);
        }

        Throwable goc = loi;
        while (goc.getCause() != null && goc.getCause() != goc) {
            goc = goc.getCause();
        }
        String thongDiep = goc.getMessage();
        if (thongDiep == null || thongDiep.isBlank()) {
            return goc.getClass().getSimpleName();
        }
        return thongDiep.length() > 140 ? thongDiep.substring(0, 140) + "..." : thongDiep;
    }

    /** Chuỗi mô tả nguồn dữ liệu để in ra menu; mật khẩu trong URI được ẩn. */
    public String moTaNguon() {
        return CauHinh.anMatKhau(uri) + "/" + tenDb;
    }

    public boolean coDuLieu() throws LuuTruException {
        try {
            return db.getCollection(C_SINHVIEN).countDocuments() > 0;
        } catch (MongoException loi) {
            throw new LuuTruException("Không đọc được collection " + C_SINHVIEN, loi);
        }
    }

    /** Số document của từng collection, dùng cho chức năng xem trạng thái kho. */
    public Map<String, Long> demTungCollection() throws LuuTruException {
        Map<String, Long> ketQua = new java.util.LinkedHashMap<>();
        String[] ten = { C_LOAI, C_SINHVIEN, C_NHANVIEN, C_THIETBI, C_YEUCAU, C_PHANHOI, C_PHIEUMUON };
        try {
            for (String t : ten) {
                ketQua.put(t, db.getCollection(t).countDocuments());
            }
        } catch (MongoException loi) {
            throw new LuuTruException("Không đếm được số document", loi);
        }
        return ketQua;
    }

    // ==================== LƯU ====================

    public void luu(TrungTamService tt) throws LuuTruException {
        try {
            List<Document> dLoai = new ArrayList<>();
            for (LoaiYeuCau x : tt.khoLoai().tatCa()) {
                dLoai.add(new Document("_id", x.getMaLoai())
                        .append("tenLoai", x.getTenLoai())
                        .append("moTa", x.getMoTa()));
            }
            thayThe(C_LOAI, dLoai);

            List<Document> dSV = new ArrayList<>();
            for (SinhVien x : tt.khoSinhVien().tatCa()) {
                dSV.add(new Document("_id", x.getMaSV())
                        .append("hoTen", x.getHoTen())
                        .append("ngaySinh", ngay(x.getNgaySinh()))
                        .append("gioiTinh", ten(x.getGioiTinh()))
                        .append("lop", x.getLop())
                        .append("khoa", x.getKhoa())
                        .append("email", x.getEmail())
                        .append("soDienThoai", x.getSoDienThoai()));
            }
            thayThe(C_SINHVIEN, dSV);

            List<Document> dNV = new ArrayList<>();
            for (NhanVien x : tt.khoNhanVien().tatCa()) {
                dNV.add(new Document("_id", x.getMaNV())
                        .append("kieu", x instanceof HoTroKyThuat ? "HTKT" : "HC")
                        .append("hoTen", x.getHoTen())
                        .append("boPhan", x.getBoPhan())
                        .append("email", x.getEmail())
                        .append("soDienThoai", x.getSoDienThoai()));
            }
            thayThe(C_NHANVIEN, dNV);

            List<Document> dTB = new ArrayList<>();
            for (ThietBi x : tt.khoThietBi().tatCa()) {
                dTB.add(new Document("_id", x.getMaTB())
                        .append("tenTB", x.getTenTB())
                        .append("loaiTB", x.getLoaiTB())
                        .append("tinhTrang", ten(x.getTinhTrang())));
            }
            thayThe(C_THIETBI, dTB);

            List<Document> dYC = new ArrayList<>();
            for (YeuCau x : tt.khoYeuCau().tatCa()) {
                Document d = new Document("_id", x.getMaYC())
                        .append("ngayGui", ngay(x.getNgayGui()))
                        .append("noiDung", x.getNoiDung())
                        .append("trangThai", ten(x.getTrangThai()))
                        .append("hanXuLy", ngay(x.getHanXuLy()))
                        .append("maSinhVien", x.getNguoiGui() == null ? null : x.getNguoiGui().getMa())
                        .append("maNhanVien", x.getNguoiXuLy() == null ? null : x.getNguoiXuLy().getMa())
                        .append("maLoai", x.getLoai() == null ? null : x.getLoai().getMa());

                // Mỗi lớp con ghi thêm đúng các trường của riêng nó.
                if (x instanceof HocVu hv) {
                    d.append("kieu", "HOCVU")
                            .append("monHocLienQuan", hv.getMonHocLienQuan())
                            .append("hocKy", hv.getHocKy());
                } else if (x instanceof GiayTo gt) {
                    d.append("kieu", "GIAYTO")
                            .append("loaiGiay", gt.getLoaiGiay())
                            .append("soBanCan", gt.getSoBanCan());
                } else if (x instanceof MuonThietBi mtb) {
                    d.append("kieu", "MUONTB")
                            .append("ngayMuonDuKien", ngay(mtb.getNgayMuonDuKien()))
                            .append("ngayTraDuKien", ngay(mtb.getNgayTraDuKien()));
                } else {
                    // Thêm lớp con thứ tư mà quên cập nhật chỗ này: báo lỗi rõ
                    // ràng ngay từ đầu, thay vì ép kiểu mù rồi ném
                    // ClassCastException khi bốn collection đã ghi đè xong.
                    throw new LuuTruException("Chưa hỗ trợ lưu loại yêu cầu "
                            + x.getClass().getSimpleName()
                            + " — cần bổ sung nhánh tương ứng trong MongoStore.luu().");
                }
                dYC.add(d);
            }
            thayThe(C_YEUCAU, dYC);

            List<Document> dPH = new ArrayList<>();
            for (PhanHoi x : tt.khoPhanHoi().tatCa()) {
                dPH.add(new Document("_id", x.getMaPH())
                        .append("ngayPH", ngay(x.getNgayPH()))
                        .append("noiDungPhanHoi", x.getNoiDungPhanHoi())
                        .append("trangThaiCapNhat",
                                x.getTrangThaiCapNhat() == null ? null : x.getTrangThaiCapNhat().name())
                        .append("maYeuCau", x.getYeuCau() == null ? null : x.getYeuCau().getMa())
                        .append("maNhanVien",
                                x.getNguoiPhanHoi() == null ? null : x.getNguoiPhanHoi().getMa()));
            }
            thayThe(C_PHANHOI, dPH);

            List<Document> dPM = new ArrayList<>();
            for (PhieuMuon x : tt.khoPhieuMuon().tatCa()) {
                dPM.add(new Document("_id", x.getMaPhieu())
                        .append("maThietBi", x.getThietBi() == null ? null : x.getThietBi().getMa())
                        .append("maSinhVien", x.getSinhVien() == null ? null : x.getSinhVien().getMa())
                        .append("maYeuCau", x.getYeuCau() == null ? null : x.getYeuCau().getMa())
                        .append("ngayMuon", ngay(x.getNgayMuon()))
                        .append("ngayTraDuKien", ngay(x.getNgayTraDuKien()))
                        .append("ngayTraThucTe", ngay(x.getNgayTraThucTe())));
            }
            thayThe(C_PHIEUMUON, dPM);

            taoChiMuc();
        } catch (MongoException loi) {
            throw new LuuTruException("Lưu dữ liệu vào MongoDB thất bại — " + loi.getMessage(), loi);
        }
    }

    /**
     * Ghi đè toàn bộ collection bằng danh sách document mới.
     *
     * <p>Cách làm ngây thơ là {@code deleteMany()} rồi {@code insertMany()}.
     * Nhược điểm chí mạng: nếu bước chèn hỏng giữa chừng (mất mạng, document
     * sai kiểu, hết đĩa) thì dữ liệu cũ đã bị xoá mà dữ liệu mới chưa vào —
     * mất trắng cả collection, không có đường lùi.
     *
     * <p>Ở đây ghi vào một collection tạm trước; chỉ khi ghi xong xuôi mới đổi
     * tên đè lên collection thật. {@code renameCollection} là thao tác nguyên
     * tử trên metadata, nên hoặc collection cũ còn nguyên, hoặc collection mới
     * thay thế trọn vẹn — không có trạng thái nửa vời.
     */
    private void thayThe(String tenCollection, List<Document> cacDocument) {
        // Collection rỗng thì không có gì để chèn hỏng, xoá thẳng cho nhanh.
        if (cacDocument.isEmpty()) {
            db.getCollection(tenCollection).deleteMany(new Document());
            return;
        }

        String tenTam = tenCollection + "_tam";
        MongoCollection<Document> tam = db.getCollection(tenTam);

        // Dọn tàn dư của lần lưu trước bị ngắt giữa chừng.
        tam.drop();
        try {
            tam.insertMany(cacDocument);
            // dropTarget=true: đè lên collection thật nếu nó đang tồn tại.
            tam.renameCollection(
                    new com.mongodb.MongoNamespace(db.getName(), tenCollection),
                    new com.mongodb.client.model.RenameCollectionOptions().dropTarget(true));
        } catch (MongoException loi) {
            // Chèn hỏng thì collection thật vẫn nguyên vẹn; chỉ cần dọn bản tạm
            // rồi ném tiếp để luu() báo lỗi ra ngoài.
            try {
                tam.drop();
            } catch (MongoException bqua) {
                // Không dọn được bản tạm cũng không sao: lần lưu sau sẽ drop lại.
            }
            throw loi;
        }
    }

    /** Chỉ mục phụ trợ cho các truy vấn hay dùng. {@code createIndex} là idempotent. */
    private void taoChiMuc() {
        db.getCollection(C_YEUCAU).createIndex(Indexes.ascending("trangThai"));
        db.getCollection(C_YEUCAU).createIndex(Indexes.ascending("maSinhVien"));
        db.getCollection(C_PHIEUMUON).createIndex(Indexes.ascending("ngayTraThucTe"));
    }

    // ==================== NẠP ====================

    /**
     * Nạp toàn bộ dữ liệu từ MongoDB vào {@code tt}.
     *
     * <p>Dữ liệu được dựng vào một {@link TrungTamService} tạm trước, chỉ khi
     * đọc trót lọt mới chuyển sang đối tượng thật. Nếu nạp thẳng vào {@code tt}
     * thì phải xoá sạch bộ nhớ ngay từ đầu, và một document hỏng ở giữa sẽ để
     * lại dữ liệu nạp dở — người dùng mất cả dữ liệu cũ lẫn dữ liệu mới.
     */
    public void nap(TrungTamService tt) throws LuuTruException {
        TrungTamService tam = new TrungTamService();
        napVao(tam);
        // Đọc xong không lỗi mới đụng tới dữ liệu đang dùng.
        tt.thayToanBoBang(tam);
    }

    /** Phần đọc thật sự; ghi vào {@code tt} đang trống do {@link #nap} tạo ra. */
    private void napVao(TrungTamService tt) throws LuuTruException {
        try {
            Map<String, LoaiYeuCau> bangLoai = new HashMap<>();
            for (Document d : db.getCollection(C_LOAI).find()) {
                LoaiYeuCau x = new LoaiYeuCau(d.getString("_id"),
                        d.getString("tenLoai"), d.getString("moTa"));
                tt.khoLoai().them(x);
                bangLoai.put(x.getMa(), x);
            }

            Map<String, SinhVien> bangSV = new HashMap<>();
            for (Document d : db.getCollection(C_SINHVIEN).find()) {
                SinhVien x = new SinhVien(d.getString("_id"), d.getString("hoTen"),
                        ngay(d.getDate("ngaySinh")),
                        hang(GioiTinh.class, d.getString("gioiTinh"), GioiTinh.KHAC),
                        d.getString("lop"), d.getString("khoa"),
                        d.getString("email"), d.getString("soDienThoai"));
                tt.khoSinhVien().them(x);
                bangSV.put(x.getMa(), x);
            }

            Map<String, NhanVien> bangNV = new HashMap<>();
            for (Document d : db.getCollection(C_NHANVIEN).find()) {
                String ma = d.getString("_id");
                NhanVien x = "HTKT".equals(d.getString("kieu"))
                        ? new HoTroKyThuat(ma, d.getString("hoTen"),
                                d.getString("email"), d.getString("soDienThoai"))
                        : new HanhChinh(ma, d.getString("hoTen"),
                                d.getString("email"), d.getString("soDienThoai"));
                tt.khoNhanVien().them(x);
                bangNV.put(ma, x);
            }

            Map<String, ThietBi> bangTB = new HashMap<>();
            for (Document d : db.getCollection(C_THIETBI).find()) {
                ThietBi x = new ThietBi(d.getString("_id"), d.getString("tenTB"),
                        d.getString("loaiTB"),
                        hang(TinhTrangThietBi.class, d.getString("tinhTrang"),
                                TinhTrangThietBi.CON_DUNG));
                tt.khoThietBi().them(x);
                bangTB.put(x.getMa(), x);
            }

            // Trạng thái yêu cầu được giữ riêng và áp lại ở cuối, vì themPhanHoi()
            // sẽ ghi đè trạng thái theo phản hồi cuối cùng.
            Map<String, TrangThaiYeuCau> trangThaiGoc = new HashMap<>();
            Map<String, YeuCau> bangYC = new HashMap<>();
            for (Document d : db.getCollection(C_YEUCAU).find()) {
                String ma = d.getString("_id");
                LocalDate ngayGui = ngay(d.getDate("ngayGui"));
                String noiDung = d.getString("noiDung");
                LoaiYeuCau loai = bangLoai.get(d.getString("maLoai"));

                YeuCau x = switch (String.valueOf(d.getString("kieu"))) {
                    case "HOCVU" -> new HocVu(ma, ngayGui, noiDung, loai,
                            d.getString("monHocLienQuan"), d.getString("hocKy"));
                    case "GIAYTO" -> new GiayTo(ma, ngayGui, noiDung, loai,
                            d.getString("loaiGiay"), d.getInteger("soBanCan", 1));
                    default -> new MuonThietBi(ma, ngayGui, noiDung, loai,
                            ngay(d.getDate("ngayMuonDuKien")), ngay(d.getDate("ngayTraDuKien")));
                };
                x.setHanXuLy(ngay(d.getDate("hanXuLy")));
                tt.khoYeuCau().them(x);
                bangYC.put(ma, x);
                trangThaiGoc.put(ma, hang(TrangThaiYeuCau.class, d.getString("trangThai"),
                        TrangThaiYeuCau.CHO_XU_LY));

                if (loai != null) {
                    loai.themYeuCau(x);
                }
                SinhVien sv = bangSV.get(d.getString("maSinhVien"));
                if (sv != null) {
                    sv.guiYeuCau(x);
                }
                NhanVien nv = bangNV.get(d.getString("maNhanVien"));
                if (nv != null) {
                    nv.nhanXuLy(x);
                }
            }

            for (Document d : db.getCollection(C_PHANHOI).find()) {
                YeuCau yc = bangYC.get(d.getString("maYeuCau"));
                NhanVien nv = bangNV.get(d.getString("maNhanVien"));
                String tenTrangThai = d.getString("trangThaiCapNhat");
                PhanHoi x = new PhanHoi(d.getString("_id"), ngay(d.getDate("ngayPH")),
                        d.getString("noiDungPhanHoi"),
                        hang(TrangThaiYeuCau.class, tenTrangThai, null),
                        yc, nv);
                tt.khoPhanHoi().them(x);
                if (yc != null) {
                    yc.themPhanHoi(x);
                }
                if (nv != null) {
                    nv.themPhanHoi(x);
                }
            }

            for (Document d : db.getCollection(C_PHIEUMUON).find()) {
                YeuCau yc = bangYC.get(d.getString("maYeuCau"));
                if (!(yc instanceof MuonThietBi ycMuon)) {
                    continue;
                }
                ThietBi tb = bangTB.get(d.getString("maThietBi"));
                SinhVien sv = bangSV.get(d.getString("maSinhVien"));
                PhieuMuon x = new PhieuMuon(d.getString("_id"), tb, sv, ycMuon,
                        ngay(d.getDate("ngayMuon")), ngay(d.getDate("ngayTraDuKien")));
                x.setNgayTraThucTe(ngay(d.getDate("ngayTraThucTe")));
                tt.khoPhieuMuon().them(x);
                if (tb != null) {
                    tb.themPhieuMuon(x);
                }
                if (sv != null) {
                    sv.themPhieuMuon(x);
                }
                ycMuon.themPhieuMuon(x);
            }

            // Áp lại trạng thái đã lưu, sau khi mọi phản hồi đã được gắn.
            // Tra bảng có thể trả null nếu document yêu cầu thiếu "_id" — khi
            // đó cả hai bảng lệch khoá nhau. Bỏ qua bản ghi hỏng thay vì ném
            // NullPointerException, vì lúc này bộ nhớ đã bị xoá sạch từ đầu
            // hàm nên hỏng giữa chừng sẽ để lại dữ liệu nạp dở.
            trangThaiGoc.forEach((ma, tt2) -> {
                YeuCau yc = bangYC.get(ma);
                if (yc != null) {
                    yc.capNhatTrangThai(tt2);
                }
            });
        } catch (MongoException | IllegalArgumentException loi) {
            throw new LuuTruException("Nạp dữ liệu từ MongoDB thất bại — " + loi.getMessage(), loi);
        }
    }

    /** Xoá sạch mọi collection của database này. */
    public void xoaSachDatabase() throws LuuTruException {
        try {
            for (String t : new String[] { C_LOAI, C_SINHVIEN, C_NHANVIEN, C_THIETBI,
                    C_YEUCAU, C_PHANHOI, C_PHIEUMUON }) {
                db.getCollection(t).deleteMany(new Document());
            }
        } catch (MongoException loi) {
            throw new LuuTruException("Không xoá được dữ liệu", loi);
        }
    }

    @Override
    public void close() {
        mayKhach.close();
    }

    // ==================== Đổi kiểu ngày ====================

    /**
     * BSON chỉ có kiểu ngày-giờ tính theo mốc UTC, còn nghiệp vụ chỉ quan tâm tới
     * ngày. Quy ước cả hai chiều đều dùng 00:00 UTC nên không bị lệch một ngày.
     */
    private static Date ngay(LocalDate ngay) {
        return ngay == null ? null : Date.from(ngay.atStartOfDay(ZoneOffset.UTC).toInstant());
    }

    private static LocalDate ngay(Date ngay) {
        if (ngay == null) {
            return null;
        }
        return Instant.ofEpochMilli(ngay.getTime()).atZone(ZoneOffset.UTC).toLocalDate();
    }

    // ==================== Đổi kiểu enum ====================

    /**
     * Lấy tên hằng enum, chịu được giá trị null.
     *
     * <p>Gọi thẳng {@code x.getTinhTrang().name()} sẽ ném NullPointerException
     * khi một đối tượng thiếu trường enum. Lỗi này không thuộc nhánh
     * {@code LuuTruException} mà cả chương trình được thiết kế để bắt, nên nó
     * thoát ra ngoài và làm sập menu.
     */
    private static String ten(Enum<?> hang) {
        return hang == null ? null : hang.name();
    }

    /**
     * Đổi chuỗi trong database thành hằng enum, chịu được null và giá trị lạ.
     *
     * @param macDinh giá trị dùng khi document thiếu trường hoặc ghi sai tên
     */
    private static <T extends Enum<T>> T hang(Class<T> kieu, String ten, T macDinh) {
        if (ten == null || ten.isBlank()) {
            return macDinh;
        }
        try {
            return Enum.valueOf(kieu, ten.trim());
        } catch (IllegalArgumentException loi) {
            // Document do phiên bản cũ hoặc do người khác sửa tay ghi vào tên
            // không còn tồn tại: lấy giá trị mặc định để nạp tiếp, thay vì bỏ
            // dở cả lần nạp khi bộ nhớ đã bị xoá sạch.
            return macDinh;
        }
    }
}
