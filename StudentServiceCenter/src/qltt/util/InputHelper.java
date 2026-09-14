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

    /** Mã ký tự NULL — xem giải thích ở {@link #docDongTho()}. */
    private static final char KY_TU_LOI = (char) 0;

    /**
     * Byte Order Mark (U+FEFF). Trên Windows, JVM tự chèn ký tự này vào NGAY ĐẦU
     * luồng {@code System.in} — không phải do bàn phím hay file input, mà là hành
     * vi của bản thân JVM khi decode console stdin trên nền tảng này. Nếu không
     * lọc ra, nó dính vào dòng đầu tiên (thường là "Chọn chức năng" ở menu chính)
     * và làm {@code Integer.parseInt} báo lỗi ngay từ lượt nhập đầu tiên.
     */
    private static final char BOM = '﻿';

    private final Scanner banPhim = new Scanner(System.in, StandardCharsets.UTF_8);
    private boolean laDongDauTien = true;

    /**
     * Đọc một dòng thô từ bàn phím, đã trim.
     *
     * <p>Một số bộ gõ tiếng Việt (Unikey chạy trên console Windows) khiến JVM
     * decode sai vài ký tự có dấu thành ký tự NULL thay vì đúng chữ cái có dấu —
     * lỗi nằm ở tầng console/JVM trên Windows, không sửa được từ phía chương
     * trình. Ở đây chỉ phát hiện và cảnh báo ngay khi đọc, thay vì để dữ liệu
     * hỏng lọt xuống tận database rồi mới phát hiện tên đã mất dấu không thể
     * phục hồi lại được.
     */
    private String docDongTho() {
        String dong = banPhim.nextLine();
        if (laDongDauTien) {
            laDongDauTien = false;
            if (!dong.isEmpty() && dong.charAt(0) == BOM) {
                dong = dong.substring(1);
            }
        }
        dong = dong.trim();
        if (dong.indexOf(KY_TU_LOI) >= 0) {
            System.out.println("  !! Phát hiện ký tự lỗi trong dữ liệu vừa gõ (thường do bộ gõ");
            System.out.println("     tiếng Việt xung đột với console trên Windows) — một vài dấu");
            System.out.println("     đã bị mất. Hãy tắt Unikey rồi gõ lại, hoặc gõ không dấu rồi");
            System.out.println("     sửa lại sau bằng chức năng Sửa trong menu.");
            dong = dong.replace(String.valueOf(KY_TU_LOI), "");
        }
        return dong;
    }

    /** Đọc một chuỗi bắt buộc có nội dung. */
    public String docChuoi(String nhac) {
        while (true) {
            System.out.print(nhac);
            String dong = docDongTho();
            if (!dong.isEmpty()) {
                return dong;
            }
            System.out.println("  !! Không được để trống, nhập lại.");
        }
    }

    /** Đọc một chuỗi cho phép bỏ trống (trả về chuỗi rỗng). */
    public String docChuoiTuyChon(String nhac) {
        System.out.print(nhac);
        return docDongTho();
    }

    public int docSoNguyen(String nhac, int nhoNhat, int lonNhat) {
        while (true) {
            System.out.print(nhac);
            String dong = docDongTho();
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
            String dong = docDongTho();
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
            String dong = docDongTho().toLowerCase();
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
