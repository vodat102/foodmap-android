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
        assertEquals("dac biet", TextNormalizer.normalize("ĐẶC BIỆT"));
    }

    @Test
    public void removesMarksOnIAndY() {
        assertEquals("mi y", TextNormalizer.normalize("Mì Ý"));
        assertEquals("my tho", TextNormalizer.normalize("Mỹ Tho"));
    }

    @Test
    public void lowercasesUppercaseWithMarks() {
        assertEquals("bun bo hue", TextNormalizer.normalize("BÚN BÒ HUẾ"));
    }

    @Test
    public void trimsAndCollapsesWhitespace() {
        assertEquals("pho ga", TextNormalizer.normalize("  Phở   gà \t"));
        assertEquals("bun bo hue", TextNormalizer.normalize("Bún\nbò\r\nHuế\t"));
        assertEquals("com tam suon", TextNormalizer.normalize("Cơm\u00A0tấm\u00A0\u00A0sườn"));
    }

    @Test
    public void replacesPunctuationAndSeparatorsWithSingleSpace() {
        assertEquals("com tam suon bi", TextNormalizer.normalize("Cơm tấm - Sườn bì"));
        assertEquals("bun pho dac biet", TextNormalizer.normalize("Bún/Phở \u2013 (Đặc biệt)"));
        assertEquals("quan 123 q thu duc", TextNormalizer.normalize("Quán 123, Q.Thủ Đức!"));
    }

    @Test
    public void nullEmptyBlankAndPunctuationOnly_returnEmpty() {
        assertEquals("", TextNormalizer.normalize(null));
        assertEquals("", TextNormalizer.normalize(""));
        assertEquals("", TextNormalizer.normalize("   "));
        assertEquals("", TextNormalizer.normalize("\t\n"));
        assertEquals("", TextNormalizer.normalize("\u00A0"));
        assertEquals("", TextNormalizer.normalize("--- / ()"));
    }

    @Test
    public void alreadyNormalized_isUnchanged() {
        assertEquals("bun bo", TextNormalizer.normalize("bun bo"));
    }

    @Test
    public void typedQueryMatchesStoredName() {
        // Đúng cách dùng ở tìm kiếm: chuẩn hóa cả tên đã lưu lẫn chữ người dùng gõ.
        String stored = TextNormalizer.normalize("Bún bò Huế Linh Xuân");
        assertEquals("bun bo hue linh xuan", stored);
        assertTrue(stored.contains(TextNormalizer.normalize("bun bo")));
        assertTrue(stored.contains(TextNormalizer.normalize("BÚN BÒ")));
        assertFalse(stored.contains(TextNormalizer.normalize("pizza")));

        // Tên quán có dấu gạch ngang vẫn khớp khi người dùng không gõ dấu gạch.
        String storedWithDash = TextNormalizer.normalize("Cơm tấm - Sườn bì");
        assertEquals("com tam suon bi", storedWithDash);
        assertTrue(storedWithDash.contains(TextNormalizer.normalize("com tam suon bi")));
    }
}
