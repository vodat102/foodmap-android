package com.example.foodmap.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class TextNormalizerTest {

    @Test
    public void removesToneMarks() {
        assertEquals("bun bo", TextNormalizer.normalize("Bún bò"));
        assertEquals("pho", TextNormalizer.normalize("Phở"));
        assertEquals("goi cuon", TextNormalizer.normalize("Gỏi cuốn"));
    }

    @Test
    public void removesHornAndBreve() {
        // ơ, ư (dấu móc) và ă (dấu trăng), â (dấu mũ)
        assertEquals("com tam", TextNormalizer.normalize("Cơm tấm"));
        assertEquals("ca phe sua", TextNormalizer.normalize("Cà phê sữa"));
        assertEquals("banh can", TextNormalizer.normalize("Bánh căn"));
        assertEquals("lau", TextNormalizer.normalize("Lẩu"));
    }

    @Test
    public void replacesDWithStroke() {
        // "đ" không tách được bằng NFD nên phải thay tay
        assertEquals("dau hu", TextNormalizer.normalize("Đậu hũ"));
        assertEquals("banh dap", TextNormalizer.normalize("bánh đập"));
    }

    @Test
    public void lowercasesUppercaseWithMarks() {
        assertEquals("bun bo hue", TextNormalizer.normalize("BÚN BÒ HUẾ"));
    }

    @Test
    public void trimsAndCollapsesWhitespace() {
        assertEquals("pho ga", TextNormalizer.normalize("  Phở   gà \t"));
    }

    @Test
    public void nullAndBlank_returnEmpty() {
        assertEquals("", TextNormalizer.normalize(null));
        assertEquals("", TextNormalizer.normalize("   "));
    }

    @Test
    public void alreadyNormalized_isUnchanged() {
        assertEquals("bun bo", TextNormalizer.normalize("bun bo"));
    }

    @Test
    public void typedQueryMatchesStoredName() {
        // Đúng cách dùng ở tìm kiếm: chuẩn hóa cả tên đã lưu lẫn chữ người dùng gõ.
        String stored = TextNormalizer.normalize("Bún bò Huế Linh Xuân");
        assertTrue(stored.contains(TextNormalizer.normalize("bun bo")));
        assertTrue(stored.contains(TextNormalizer.normalize("BÚN BÒ")));
        assertFalse(stored.contains(TextNormalizer.normalize("pizza")));
    }
}
