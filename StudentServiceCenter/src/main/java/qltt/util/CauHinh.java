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

    private final String uri;
    private final String tenDb;
    private final String nguonUri;
    private final String nguonTenDb;

    private CauHinh(String uri, String nguonUri, String tenDb, String nguonTenDb) {
        this.uri = uri;
        this.nguonUri = nguonUri;
        this.tenDb = tenDb;
        this.nguonTenDb = nguonTenDb;
    }

    /**
     * Dựng cấu hình từ tham số dòng lệnh cộng với các nguồn bên ngoài.
     *
     * @param args tham số của {@code main}; phần tử 0 là URI, phần tử 1 là tên database
     * @throws CauHinhThieuException nếu một trong hai giá trị không được khai ở bất kỳ
     *                              nguồn nào — chương trình không tự đoán URI hộ
     */
    public static CauHinh doc(String[] args) throws CauHinhThieuException {
        Properties tuFile = docFile();

        GiaTri uri = timGiaTri("URI kết nối", args, 0, BIEN_MT_URI, THUOC_TINH_URI, tuFile);
        GiaTri tenDb = timGiaTri("tên database", args, 1, BIEN_MT_DB, THUOC_TINH_DB, tuFile);

        return new CauHinh(uri.giaTri, uri.nguon, tenDb.giaTri, tenDb.nguon);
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
     * Số cấp thư mục cha cần dò ngược lên từ vị trí file lớp. Khi chạy bằng Maven,
     * lớp nằm ở {@code <goc>/target/classes} nên file cấu hình ở gốc dự án cách
     * đó 2 cấp; khi chạy từ file .jar thì chỉ cách 1 cấp.
     */
    private static final int SO_CAP_CHA_DO_NGUOC = 2;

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
            for (int cap = 0; thuMuc != null && cap <= SO_CAP_CHA_DO_NGUOC; cap++) {
                viTri.add(thuMuc.resolve(TEN_FILE));
                thuMuc = thuMuc.getParent();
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
        if (nguonUri.equals(nguonTenDb)) {
            return "nguồn cấu hình: " + nguonUri;
        }
        return String.format("nguồn cấu hình: uri ← %s, database ← %s", nguonUri, nguonTenDb);
    }
}
