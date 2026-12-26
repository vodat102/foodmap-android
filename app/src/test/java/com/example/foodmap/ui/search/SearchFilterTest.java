package com.example.foodmap.ui.search;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class SearchFilterTest {

    @Test
    public void emptyCriteria_isNotActive() {
        FilterCriteria empty = FilterCriteria.empty();

        assertFalse(empty.isActive());
        assertFalse(empty.hasPriceFilter());
        assertEquals(0, empty.getActiveCount());
        assertNull(empty.getMinPrice());
        assertNull(empty.getMaxPrice());
        assertNull(empty.getMinRating());
        assertNull(empty.getMaxDistanceKm());
    }

    @Test
    public void threeCriteria_countsCorrectly() {
        FilterCriteria full = new FilterCriteria(20_000, 50_000, 4.0, 3.0);

        assertTrue(full.isActive());
        assertTrue(full.hasPriceFilter());
        assertEquals(3, full.getActiveCount());
    }

    @Test
    public void priceOnlyOneBound_countsAsOneCriterion() {
        FilterCriteria minOnly = new FilterCriteria(20_000, null, null, null);
        FilterCriteria maxOnly = new FilterCriteria(null, 50_000, null, null);

        assertTrue(minOnly.hasPriceFilter());
        assertEquals(1, minOnly.getActiveCount());
        assertTrue(maxOnly.hasPriceFilter());
        assertEquals(1, maxOnly.getActiveCount());
    }

    @Test
    public void withoutDistance_clearsDistanceOnly() {
        FilterCriteria original = new FilterCriteria(15_000, 40_000, 4.5, 5.0);
        FilterCriteria cleared = original.withoutDistance();

        assertEquals(Integer.valueOf(15_000), cleared.getMinPrice());
        assertEquals(Integer.valueOf(40_000), cleared.getMaxPrice());
        assertEquals(Double.valueOf(4.5), cleared.getMinRating());
        assertNull(cleared.getMaxDistanceKm());
        assertEquals(2, cleared.getActiveCount());
    }

    @Test
    public void validatePriceInputs_bothEmpty_returnsValidNulls() {
        FilterBottomSheetFragment.PriceParseResult result =
                FilterBottomSheetFragment.validatePriceInputs("", "   ");

        assertTrue(result.isValid());
        assertEquals(FilterBottomSheetFragment.PriceError.NONE, result.error);
        assertNull(result.minPrice);
        assertNull(result.maxPrice);
    }

    @Test
    public void validatePriceInputs_minGreaterThanMax_returnsError() {
        FilterBottomSheetFragment.PriceParseResult result =
                FilterBottomSheetFragment.validatePriceInputs("50000", "20000");

        assertFalse(result.isValid());
        assertEquals(FilterBottomSheetFragment.PriceError.MIN_GREATER_THAN_MAX, result.error);
        assertEquals(FilterBottomSheetFragment.PriceError.MIN_GREATER_THAN_MAX, result.minError);
        assertEquals(FilterBottomSheetFragment.PriceError.NONE, result.maxError);
    }

    @Test
    public void validatePriceInputs_negativeOrInvalidOrOverflow_returnsError() {
        FilterBottomSheetFragment.PriceParseResult negative =
                FilterBottomSheetFragment.validatePriceInputs("-1000", "50000");
        assertFalse(negative.isValid());
        assertEquals(FilterBottomSheetFragment.PriceError.NEGATIVE, negative.minError);

        FilterBottomSheetFragment.PriceParseResult invalid =
                FilterBottomSheetFragment.validatePriceInputs("10000", "abc");
        assertFalse(invalid.isValid());
        assertEquals(FilterBottomSheetFragment.PriceError.INVALID_NUMBER, invalid.maxError);

        FilterBottomSheetFragment.PriceParseResult overflow =
                FilterBottomSheetFragment.validatePriceInputs("999999999999", null);
        assertFalse(overflow.isValid());
        assertEquals(FilterBottomSheetFragment.PriceError.INVALID_NUMBER, overflow.minError);
    }
}
