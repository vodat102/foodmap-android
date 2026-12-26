package com.example.foodmap.ui.checkin;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class CheckInValidatorTest {

    @Test
    public void caption_isOptional() {
        assertTrue(CheckInValidator.isCaptionValid(null));
        assertTrue(CheckInValidator.isCaptionValid(""));
        assertTrue(CheckInValidator.isCaptionValid("   "));
    }

    @Test
    public void caption_acceptsUpTo200Characters() {
        assertTrue(CheckInValidator.isCaptionValid("Phở ngon, sẽ quay lại"));
        assertTrue(CheckInValidator.isCaptionValid(captionOfLength(200)));
    }

    @Test
    public void caption_rejects201Characters() {
        assertFalse(CheckInValidator.isCaptionValid(captionOfLength(201)));
    }

    @Test
    public void caption_ignoresSurroundingWhitespace() {
        assertTrue(CheckInValidator.isCaptionValid("  " + captionOfLength(200) + "\n"));
        assertFalse(CheckInValidator.isCaptionValid("  " + captionOfLength(201) + "\n"));
    }

    @Test
    public void rating_acceptsOneToFive() {
        for (int rating = 1; rating <= 5; rating++) {
            assertTrue("rating " + rating, CheckInValidator.isRatingValid(rating));
        }
    }

    @Test
    public void rating_rejectsNotSelected() {
        assertFalse(CheckInValidator.isRatingValid(0));
    }

    @Test
    public void rating_rejectsOutOfRange() {
        assertFalse(CheckInValidator.isRatingValid(-1));
        assertFalse(CheckInValidator.isRatingValid(6));
    }

    private static String captionOfLength(int length) {
        return new String(new char[length]).replace('\0', 'a');
    }
}
