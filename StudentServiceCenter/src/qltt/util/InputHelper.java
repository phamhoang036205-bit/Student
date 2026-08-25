package qltt.util;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Scanner;

/**
 * Đọc dữ liệu từ bàn phím có kiểm tra, để tầng giao diện không phải lặp lại
 * cùng một vòng while nhập-lại-nếu-sai.
 *
 * <p>Chỉ dùng {@code nextLine()} — không trộn với {@code nextInt()} để tránh lỗi
 * bỏ sót ký tự xuống dòng.
 */
public class InputHelper {

    public static final DateTimeFormatter DINH_DANG_NGAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final Scanner banPhim = new Scanner(System.in, StandardCharsets.UTF_8);

    /** Đọc một chuỗi bắt buộc có nội dung. */
    public String docChuoi(String nhac) {
        while (true) {
            System.out.print(nhac);
            String dong = banPhim.nextLine().trim();
            if (!dong.isEmpty()) {
                return dong;
            }
            System.out.println("  !! Không được để trống, nhập lại.");
        }
    }

    /** Đọc một chuỗi cho phép bỏ trống (trả về chuỗi rỗng). */
    public String docChuoiTuyChon(String nhac) {
        System.out.print(nhac);
        return banPhim.nextLine().trim();
    }

    public int docSoNguyen(String nhac, int nhoNhat, int lonNhat) {
        while (true) {
            System.out.print(nhac);
            String dong = banPhim.nextLine().trim();
            try {
                int giaTri = Integer.parseInt(dong);
                if (giaTri < nhoNhat || giaTri > lonNhat) {
                    System.out.printf("  !! Phải nằm trong khoảng %d..%d.%n", nhoNhat, lonNhat);
                    continue;
                }
                return giaTri;
            } catch (NumberFormatException loi) {
                System.out.println("  !! Không phải số nguyên, nhập lại.");
            }
        }
    }

    /** Đọc ngày dd/MM/yyyy. Bỏ trống trả về {@code null}. */
    public LocalDate docNgay(String nhac, boolean chophepTrong) {
        while (true) {
            System.out.print(nhac);
            String dong = banPhim.nextLine().trim();
            if (dong.isEmpty()) {
                if (chophepTrong) {
                    return null;
                }
                System.out.println("  !! Không được để trống.");
                continue;
            }
            try {
                return LocalDate.parse(dong, DINH_DANG_NGAY);
            } catch (DateTimeParseException loi) {
                System.out.println("  !! Sai định dạng, cần dd/MM/yyyy (ví dụ 24/08/2026).");
            }
        }
    }

    /** Cho người dùng chọn một hằng số enum bằng số thứ tự. */
    public <T extends Enum<T>> T docEnum(String tieuDe, T[] cacGiaTri) {
        System.out.println(tieuDe);
        for (int i = 0; i < cacGiaTri.length; i++) {
            System.out.printf("   %d. %s%n", i + 1, cacGiaTri[i]);
        }
        int chon = docSoNguyen("   Chọn: ", 1, cacGiaTri.length);
        return cacGiaTri[chon - 1];
    }

    public boolean xacNhan(String nhac) {
        while (true) {
            System.out.print(nhac + " (c/k): ");
            String dong = banPhim.nextLine().trim().toLowerCase();
            if (dong.equals("c") || dong.equals("co") || dong.equals("y")) {
                return true;
            }
            if (dong.equals("k") || dong.equals("khong") || dong.equals("n")) {
                return false;
            }
            System.out.println("  !! Nhập 'c' (có) hoặc 'k' (không).");
        }
    }

    public void tamDung() {
        System.out.print("\n   [Enter để tiếp tục] ");
        banPhim.nextLine();
    }
}
