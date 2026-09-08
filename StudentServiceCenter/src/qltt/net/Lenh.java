package qltt.net;

/**
 * Danh mục tên lệnh trong giao thức client — server.
 *
 * <p>Khai báo tập trung ở một chỗ để hai bên không lệch nhau: client gửi
 * {@code Lenh.SV_DS} thì server cũng đối chiếu bằng chính hằng đó, nên gõ sai
 * tên lệnh là lỗi biên dịch chứ không phải lỗi lúc chạy.
 *
 * <p>Quy ước đặt tên: {@code <ĐỐI_TƯỢNG>_<HÀNH_ĐỘNG>}.
 */
public final class Lenh {

    private Lenh() {
        // Lớp chỉ chứa hằng số, không cho tạo đối tượng.
    }

    // ---------- Phiên làm việc ----------
    public static final String CHAO       = "CHAO";        // bắt tay, kiểm tra kết nối
    public static final String THOAT      = "THOAT";       // client báo ngắt kết nối

    // ---------- Sinh viên ----------
    public static final String SV_DS      = "SV_DS";       // ()
    public static final String SV_THEM    = "SV_THEM";     // (hoTen, gioiTinh, ngaySinh, lop, khoa, email, sdt)
    public static final String SV_SUA     = "SV_SUA";      // (maSV, hoTen, gioiTinh, ngaySinh, lop, khoa, email, sdt)
    public static final String SV_XOA     = "SV_XOA";      // (maSV)

    // ---------- Nhân viên ----------
    public static final String NV_DS      = "NV_DS";       // ()
    public static final String NV_THEM    = "NV_THEM";     // (boPhan, hoTen, gioiTinh, ngaySinh, email, sdt, ...)
    public static final String NV_SUA     = "NV_SUA";      // (maNV, hoTen, gioiTinh, ngaySinh, email, sdt)
    public static final String NV_XOA     = "NV_XOA";      // (maNV)

    // ---------- Thiết bị ----------
    public static final String TB_DS      = "TB_DS";       // ()
    public static final String TB_THEM    = "TB_THEM";     // (tenTB, chungLoai, tinhTrang)
    public static final String TB_XOA     = "TB_XOA";      // (maTB)
    public static final String TB_TINHTRANG = "TB_TINHTRANG"; // (maTB, tinhTrang)
    public static final String TB_KHADUNG = "TB_KHADUNG";  // ()

    // ---------- Loại yêu cầu ----------
    public static final String LOAI_DS    = "LOAI_DS";     // ()
    public static final String LOAI_THEM  = "LOAI_THEM";   // (ten, moTa, soNgayXuLy)
    public static final String LOAI_XOA   = "LOAI_XOA";    // (maLoai)

    // ---------- Yêu cầu ----------
    public static final String YC_DS      = "YC_DS";       // ()
    public static final String YC_HOCVU   = "YC_HOCVU";    // (maSV, maLoai, noiDung, monHoc, hocKy)
    public static final String YC_GIAYTO  = "YC_GIAYTO";   // (maSV, maLoai, noiDung, loaiGiay, soBan)
    public static final String YC_MUONTB  = "YC_MUONTB";   // (maSV, maLoai, noiDung, ngayMuon, ngayTra)
    public static final String YC_CHITIET  = "YC_CHITIET"; // (maYC)
    public static final String YC_THEO_SV  = "YC_THEO_SV"; // (maSV)
    public static final String YC_THEO_TT  = "YC_THEO_TT"; // (tenTrangThai)
    public static final String YC_QUAHAN    = "YC_QUAHAN";     // ()
    public static final String YC_CHUAPHANCONG = "YC_CHUAPHANCONG"; // ()

    // ---------- Phân công & phản hồi ----------
    public static final String PHANCONG   = "PHANCONG";    // (maYC, maNV)
    public static final String NV_PHUHOP  = "NV_PHUHOP";   // (maYC)
    public static final String PHANHOI_TAO = "PHANHOI_TAO"; // (maYC, maNV, noiDung, trangThaiMoi)
    public static final String PHANHOI_DS  = "PHANHOI_DS";  // ()

    // ---------- Mượn / trả thiết bị ----------
    public static final String CAP_TB     = "CAP_TB";      // (maYC, maTB)
    public static final String TRA_TB     = "TRA_TB";      // (maPhieu)
    public static final String PHIEU_DS   = "PHIEU_DS";    // ()
    public static final String PHIEU_CHUATRA = "PHIEU_CHUATRA"; // ()
    public static final String PHIEU_TREHAN  = "PHIEU_TREHAN";  // ()

    // ---------- Thống kê ----------
    public static final String TK_TRANGTHAI = "TK_TRANGTHAI"; // ()
    public static final String TK_LOAI      = "TK_LOAI";      // ()
    public static final String TK_NHANVIEN  = "TK_NHANVIEN";  // ()

    // ---------- Lưu trữ (MongoDB nằm ở phía server) ----------
    public static final String KHO_LUU     = "KHO_LUU";     // ()
    public static final String KHO_NAP     = "KHO_NAP";     // ()
    public static final String KHO_DEM     = "KHO_DEM";     // ()
    public static final String KHO_XOASACH = "KHO_XOASACH"; // ()
    public static final String KHO_NGUON   = "KHO_NGUON";   // ()
}
