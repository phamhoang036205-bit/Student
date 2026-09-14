package qltt.util;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/**
 * Cấu hình kết nối, đọc theo thứ tự ưu tiên giảm dần:
 *
 * <ol>
 *   <li><b>Tham số dòng lệnh</b> — {@code java qltt.Main <uri> <ten-db>}</li>
 *   <li><b>Biến môi trường</b> — {@code MONGODB_URI}, {@code MONGODB_DB}</li>
 *   <li><b>Thuộc tính hệ thống</b> — {@code -Dmongodb.uri=...} {@code -Dmongodb.db=...}</li>
 *   <li><b>File</b> {@code config.properties} cạnh chương trình</li>
 * </ol>
 *
 * <p><b>Không có giá trị mặc định.</b> Hết cả 4 nguồn mà chưa khai thì ném
 * {@link CauHinhThieuException} chứ không tự đoán URI hộ — chương trình thà dừng ngay
 * còn hơn âm thầm kết nối vào một database không phải cái người dùng muốn.
 *
 * <p>Nhờ vậy chuỗi kết nối không nằm trong mã nguồn: máy nào dùng MongoDB ở đâu thì
 * khai ở đó, và nếu URI có mật khẩu thì mật khẩu không bị commit vào git.
 */
public final class CauHinh {

    /**
     * Tên file cấu hình và tên các khoá — đây là <b>tên chỗ chứa</b> cấu hình, không
     * phải giá trị cấu hình, nên buộc phải nằm trong mã nguồn: muốn đọc được file thì
     * trước hết phải biết file tên gì.
     *
     * <p>Không có hằng số nào chứa URI hay tên database thật: nếu người dùng không
     * khai ở bất kỳ nguồn nào thì {@link #doc(String[])} ném lỗi chứ không tự lấy một
     * giá trị mặc định nào.
     */
    private static final String TEN_FILE = "config.properties";
    private static final String TEN_FILE_MAU = "config.properties.example";

    private static final String BIEN_MT_URI = "MONGODB_URI";
    private static final String BIEN_MT_DB = "MONGODB_DB";
    private static final String THUOC_TINH_URI = "mongodb.uri";
    private static final String THUOC_TINH_DB = "mongodb.db";

    /**
     * Loại kho lưu trữ: {@code mongo} (mặc định, giữ hành vi cũ) hoặc {@code db4o}.
     * Không bắt buộc khai — thiếu thì coi như {@code mongo}, nên các máy đã cấu
     * hình từ trước không cần sửa gì.
     */
    private static final String BIEN_MT_KIEU_KHO = "STORAGE_TYPE";
    private static final String THUOC_TINH_KIEU_KHO = "storage.type";
    private static final String KIEU_KHO_MAC_DINH = "mongo";

    private static final String BIEN_MT_FILE_DB4O = "DB4O_FILE";
    private static final String THUOC_TINH_FILE_DB4O = "db4o.file";
    private static final String FILE_DB4O_MAC_DINH = "qltt.db4o";

    private final String uri;
    private final String tenDb;
    private final String nguonUri;
    private final String nguonTenDb;
    private final String kieuKho;
    private final String fileDb4o;

    private CauHinh(String uri, String nguonUri, String tenDb, String nguonTenDb,
                     String kieuKho, String fileDb4o) {
        this.uri = uri;
        this.nguonUri = nguonUri;
        this.tenDb = tenDb;
        this.nguonTenDb = nguonTenDb;
        this.kieuKho = kieuKho;
        this.fileDb4o = fileDb4o;
    }

    /**
     * Dựng cấu hình từ tham số dòng lệnh cộng với các nguồn bên ngoài.
     *
     * <p>Khi {@code storage.type=db4o}, tham số dòng lệnh 0 (nếu có) được hiểu
     * là đường dẫn file db4o thay vì URI MongoDB, và không cần khai tên database.
     *
     * @param args tham số của {@code main}; phần tử 0 là URI (hoặc đường dẫn file
     *             db4o), phần tử 1 là tên database (bỏ qua nếu dùng db4o)
     * @throws CauHinhThieuException nếu thiếu URI/tên database khi dùng MongoDB —
     *                              chương trình không tự đoán URI hộ
     */
    public static CauHinh doc(String[] args) throws CauHinhThieuException {
        Properties tuFile = docFile();

        String kieuKho = timGiaTriTuyChon(BIEN_MT_KIEU_KHO, THUOC_TINH_KIEU_KHO, tuFile)
                .map(String::toLowerCase)
                .orElse(KIEU_KHO_MAC_DINH);

        if ("db4o".equals(kieuKho)) {
            GiaTri file = timGiaTriVoiMacDinh(args, 0, BIEN_MT_FILE_DB4O, THUOC_TINH_FILE_DB4O,
                    tuFile, FILE_DB4O_MAC_DINH);
            return new CauHinh(null, null, null, null, kieuKho, file.giaTri);
        }

        GiaTri uri = timGiaTri("URI kết nối", args, 0, BIEN_MT_URI, THUOC_TINH_URI, tuFile);
        GiaTri tenDb = timGiaTri("tên database", args, 1, BIEN_MT_DB, THUOC_TINH_DB, tuFile);

        return new CauHinh(uri.giaTri, uri.nguon, tenDb.giaTri, tenDb.nguon, kieuKho, null);
    }

    /** Một giá trị cấu hình cùng với nơi nó được lấy ra. */
    private record GiaTri(String giaTri, String nguon) {
    }

    /**
     * Lần lượt thử 4 nguồn theo thứ tự ưu tiên giảm dần, trả về giá trị đầu tiên tìm
     * thấy. Hết cả 4 nguồn mà không có thì ném lỗi kèm hướng dẫn khai ở đâu.
     */
    private static GiaTri timGiaTri(String tenGiaTri, String[] args, int viTriThamSo,
                                    String tenBienMoiTruong, String tenThuocTinh,
                                    Properties tuFile) throws CauHinhThieuException {
        if (args.length > viTriThamSo && khongRong(args[viTriThamSo])) {
            return new GiaTri(args[viTriThamSo].trim(), "tham số dòng lệnh");
        }
        if (khongRong(System.getenv(tenBienMoiTruong))) {
            return new GiaTri(System.getenv(tenBienMoiTruong).trim(),
                    "biến môi trường " + tenBienMoiTruong);
        }
        if (khongRong(System.getProperty(tenThuocTinh))) {
            return new GiaTri(System.getProperty(tenThuocTinh).trim(), "-D" + tenThuocTinh);
        }
        if (khongRong(tuFile.getProperty(tenThuocTinh))) {
            return new GiaTri(tuFile.getProperty(tenThuocTinh).trim(), TEN_FILE);
        }
        throw new CauHinhThieuException(tenGiaTri, tenBienMoiTruong, tenThuocTinh);
    }

    /**
     * Giống {@link #timGiaTri}, nhưng không có tham số dòng lệnh và không bắt buộc
     * phải khai — thiếu cả 3 nguồn còn lại thì trả về rỗng thay vì ném lỗi. Dùng cho
     * {@code storage.type}, giá trị tuỳ chọn với mặc định là MongoDB.
     */
    private static java.util.Optional<String> timGiaTriTuyChon(String tenBienMoiTruong,
            String tenThuocTinh, Properties tuFile) {
        if (khongRong(System.getenv(tenBienMoiTruong))) {
            return java.util.Optional.of(System.getenv(tenBienMoiTruong).trim());
        }
        if (khongRong(System.getProperty(tenThuocTinh))) {
            return java.util.Optional.of(System.getProperty(tenThuocTinh).trim());
        }
        if (khongRong(tuFile.getProperty(tenThuocTinh))) {
            return java.util.Optional.of(tuFile.getProperty(tenThuocTinh).trim());
        }
        return java.util.Optional.empty();
    }

    /**
     * Giống {@link #timGiaTri}, nhưng có giá trị mặc định thay vì ném lỗi khi
     * không nguồn nào khai — dùng cho đường dẫn file db4o, nơi tự đặt tên file mặc
     * định là hợp lý (khác với URI MongoDB, không thể đoán hộ được).
     */
    private static GiaTri timGiaTriVoiMacDinh(String[] args, int viTriThamSo,
            String tenBienMoiTruong, String tenThuocTinh, Properties tuFile, String macDinh) {
        if (args.length > viTriThamSo && khongRong(args[viTriThamSo])) {
            return new GiaTri(args[viTriThamSo].trim(), "tham số dòng lệnh");
        }
        if (khongRong(System.getenv(tenBienMoiTruong))) {
            return new GiaTri(System.getenv(tenBienMoiTruong).trim(),
                    "biến môi trường " + tenBienMoiTruong);
        }
        if (khongRong(System.getProperty(tenThuocTinh))) {
            return new GiaTri(System.getProperty(tenThuocTinh).trim(), "-D" + tenThuocTinh);
        }
        if (khongRong(tuFile.getProperty(tenThuocTinh))) {
            return new GiaTri(tuFile.getProperty(tenThuocTinh).trim(), TEN_FILE);
        }
        return new GiaTri(macDinh, "mặc định");
    }

    /**
     * Thiếu cấu hình bắt buộc. Thông điệp liệt kê đủ mọi cách khai để người dùng sửa
     * được ngay mà không phải mở mã nguồn.
     */
    public static class CauHinhThieuException extends Exception {

        private static final long serialVersionUID = 1L;

        CauHinhThieuException(String tenGiaTri, String tenBienMoiTruong, String tenThuocTinh) {
            super(String.format("""
                    Chưa khai %1$s.

                      Chương trình không dùng giá trị mặc định nào — phải khai rõ theo một
                      trong các cách sau (thứ tự ưu tiên từ trên xuống):

                        1. Tham số dòng lệnh : run.bat <uri> <ten-db>
                        2. Biến môi trường   : set %2$s=...
                        3. Thuộc tính hệ thống: java -D%3$s=...
                        4. File %4$s cạnh chương trình:
                                               %3$s=...

                      Cách nhanh nhất — copy file mẫu rồi sửa giá trị bên trong:

                        copy %5$s %4$s""",
                    tenGiaTri, tenBienMoiTruong, tenThuocTinh, TEN_FILE, TEN_FILE_MAU));
        }
    }

    /**
     * Tìm {@code config.properties} ở thư mục làm việc, rồi ở cạnh file .jar/thư mục
     * lớp, cuối cùng thử trong classpath. Không có file cũng không sao.
     */
    private static Properties docFile() {
        Properties props = new Properties();

        for (Path duongDan : cacViTriCoThe()) {
            if (Files.isRegularFile(duongDan)) {
                try (var doc = Files.newBufferedReader(duongDan, StandardCharsets.UTF_8)) {
                    props.load(doc);
                    return props;
                } catch (IOException loi) {
                    System.out.println("[!] Không đọc được " + duongDan + " — " + loi.getMessage());
                }
            }
        }

        try (InputStream trongClasspath =
                     CauHinh.class.getClassLoader().getResourceAsStream(TEN_FILE)) {
            if (trongClasspath != null) {
                props.load(trongClasspath);
            }
        } catch (IOException bqua) {
            // không có trong classpath thì dùng mặc định
        }
        return props;
    }

    private static List<Path> cacViTriCoThe() {
        List<Path> viTri = new ArrayList<>();
        viTri.add(Paths.get(TEN_FILE));
        try {
            Path goc = Paths.get(CauHinh.class.getProtectionDomain()
                    .getCodeSource().getLocation().toURI());
            Path thuMuc = Files.isDirectory(goc) ? goc : goc.getParent();
            if (thuMuc != null) {
                viTri.add(thuMuc.resolve(TEN_FILE));
                if (thuMuc.getParent() != null) {
                    viTri.add(thuMuc.getParent().resolve(TEN_FILE));
                }
            }
        } catch (RuntimeException | java.net.URISyntaxException bqua) {
            // không xác định được vị trí lớp thì chỉ dùng thư mục làm việc
        }
        return viTri;
    }

    private static boolean khongRong(String giaTri) {
        return giaTri != null && !giaTri.isBlank();
    }

    public String getUri() {
        return uri;
    }

    public String getTenDb() {
        return tenDb;
    }

    /** {@code true} nếu cấu hình chọn db4o thay vì MongoDB (mặc định). */
    public boolean laDb4o() {
        return "db4o".equals(kieuKho);
    }

    /** Đường dẫn file db4o; chỉ có giá trị khi {@link #laDb4o()}. */
    public String getFileDb4o() {
        return fileDb4o;
    }

    /** URI đã ẩn mật khẩu, dùng khi in ra màn hình hoặc ghi log. */
    public String getUriAnToan() {
        return anMatKhau(uri);
    }

    /**
     * Thay mật khẩu trong URI bằng dấu sao, để không in mật khẩu ra console.
     * Ví dụ {@code mongodb://sv:bimat@host:27017} → {@code mongodb://sv:****@host:27017}.
     */
    public static String anMatKhau(String uri) {
        if (uri == null) {
            return "(không có)";
        }
        int viTriApZ = uri.lastIndexOf('@');
        int viTriDauSo = uri.indexOf("//");
        if (viTriApZ < 0 || viTriDauSo < 0 || viTriApZ < viTriDauSo) {
            return uri;
        }
        String phanThongTin = uri.substring(viTriDauSo + 2, viTriApZ);
        int viTriHaiCham = phanThongTin.indexOf(':');
        if (viTriHaiCham < 0) {
            return uri;
        }
        return uri.substring(0, viTriDauSo + 2)
                + phanThongTin.substring(0, viTriHaiCham)
                + ":****"
                + uri.substring(viTriApZ);
    }

    /** Dòng giải thích cấu hình đến từ đâu, in lúc khởi động cho dễ chẩn đoán. */
    public String moTaNguon() {
        if (laDb4o()) {
            return "nguồn cấu hình: db4o.file ← " + fileDb4o;
        }
        if (nguonUri.equals(nguonTenDb)) {
            return "nguồn cấu hình: " + nguonUri;
        }
        return String.format("nguồn cấu hình: uri ← %s, database ← %s", nguonUri, nguonTenDb);
    }
}
