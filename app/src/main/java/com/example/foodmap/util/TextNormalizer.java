package com.example.foodmap.util;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Chuẩn hóa chuỗi tiếng Việt để tìm kiếm không phân biệt dấu và hoa/thường.
 *
 * <p>Ví dụ: "Bún Bò  Huế" → "bun bo hue", "Đậu hũ" → "dau hu".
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
    private static final Pattern WHITESPACE = Pattern.compile("\\s+");

    private TextNormalizer() {
        // Lớp tiện ích: chỉ có hàm static, không tạo đối tượng.
    }

    /**
     * Bỏ dấu, chuyển chữ thường, cắt khoảng trắng hai đầu và gộp khoảng trắng liên tiếp.
     *
     * @param text chuỗi gốc, có thể null
     * @return chuỗi đã chuẩn hóa; {@code ""} nếu {@code text} là null hoặc chỉ có khoảng trắng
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
        // 4. Chữ thường (Locale.ROOT để kết quả không phụ thuộc ngôn ngữ của máy) và gộp khoảng trắng.
        String lower = noD.toLowerCase(Locale.ROOT).trim();
        return WHITESPACE.matcher(lower).replaceAll(" ");
    }
}
