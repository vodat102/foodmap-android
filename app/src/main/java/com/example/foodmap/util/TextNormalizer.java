package com.example.foodmap.util;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Chuẩn hóa chuỗi tiếng Việt để tìm kiếm không phân biệt dấu, hoa/thường và dấu câu.
 *
 * <p>Ví dụ: "Bún Bò  Huế" → "bun bo hue", "Đậu hũ" → "dau hu",
 * "Cơm tấm - Sườn bì" → "com tam suon bi".
 *
 * <p>Dùng ở hai chỗ, và <b>phải là cùng một hàm</b> thì so khớp mới đúng:
 * <ul>
 *   <li>SeedLoader (S1-09) tính cột {@code nameNormalized} của Restaurant và Food lúc nạp seed.</li>
 *   <li>Repository tìm kiếm (S2-03) chuẩn hóa chữ người dùng gõ trước khi {@code LIKE}.</li>
 * </ul>
 * Xem quyết định #5 trong {@code docs/database-design.md}.
 */
public final class TextNormalizer {

    /** Các dấu kết hợp (dấu thanh, dấu mũ, dấu móc...) sau khi tách bằng NFD. */
    private static final Pattern COMBINING_MARKS = Pattern.compile("\\p{M}+");
    /** Mọi chuỗi ký tự không phải chữ cái hoặc chữ số (dấu câu, khoảng trắng, \u00A0...). */
    private static final Pattern NON_ALPHANUMERIC = Pattern.compile("[^\\p{L}\\p{N}]+");

    private TextNormalizer() {
        // Lớp tiện ích: chỉ có hàm static, không tạo đối tượng.
    }

    /**
     * Chuẩn hóa chuỗi theo thứ tự: tách dấu (NFD) → xóa dấu kết hợp → thay {@code đ}/{@code Đ}
     * → chuyển chữ thường ({@link Locale#ROOT}) → gom mọi ký tự không phải chữ/số (dấu câu,
     * ký tự phân cách, khoảng trắng gồm cả {@code \t}, {@code \n}, {@code \u00A0}) thành một
     * khoảng trắng đơn → cắt khoảng trắng hai đầu.
     *
     * @param text chuỗi gốc, có thể null
     * @return chuỗi đã chuẩn hóa; {@code ""} nếu {@code text} là null, rỗng hoặc không có chữ/số
     */
    public static String normalize(String text) {
        if (text == null) {
            return "";
        }
        // 1. NFD tách chữ có dấu thành chữ gốc + dấu rời: "ú" → "u" + U+0301.
        String decomposed = Normalizer.normalize(text, Normalizer.Form.NFD);
        // 2. Xóa các dấu rời.
        String noMarks = COMBINING_MARKS.matcher(decomposed).replaceAll("");
        // 3. "đ"/"Đ" là chữ cái riêng, NFD không tách được nên phải thay tay.
        String noD = noMarks.replace('đ', 'd').replace('Đ', 'D');
        // 4. Chữ thường (Locale.ROOT để kết quả không phụ thuộc ngôn ngữ của máy).
        String lower = noD.toLowerCase(Locale.ROOT);
        // 5. Thay mọi chuỗi ký tự không phải chữ/số (dấu câu, khoảng trắng, \u00A0...) bằng " " rồi trim.
        return NON_ALPHANUMERIC.matcher(lower).replaceAll(" ").trim();
    }
}
