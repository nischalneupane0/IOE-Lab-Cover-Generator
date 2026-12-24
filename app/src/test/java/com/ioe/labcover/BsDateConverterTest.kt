package com.ioe.labcover

import com.ioe.labcover.model.AdDate
import com.ioe.labcover.model.BsDate
import com.ioe.labcover.util.BsDateConverter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BsDateConverterTest {

    @Test
    fun anchorDateMapsExactly() {
        val anchorBs = BsDate(1978, 1, 1)
        val expectedAd = AdDate(1921, 4, 13)
        assertEquals(expectedAd, BsDateConverter.toAd(anchorBs))
        assertEquals(anchorBs, BsDateConverter.toBs(expectedAd))
        // 1921-04-13 was a Wednesday (3)
        assertEquals(3, BsDateConverter.dayOfWeekAd(expectedAd))
    }

    @Test
    fun outOfRangeAdReturnsNull() {
        assertNull(BsDateConverter.toBs(AdDate(1921, 4, 12)))
        assertNull(BsDateConverter.toBs(AdDate(2044, 1, 1)))
    }

    @Test
    fun fullRangeRoundTripForEveryBsMonthBoundary() {
        for (year in BsDateConverter.FIRST_BS_YEAR..BsDateConverter.LAST_BS_YEAR) {
            for (month in 1..12) {
                val maxDay = BsDateConverter.daysInBsMonth(year, month)
                assertTrue("Invalid month length for $year-$month", maxDay in 29..32)

                val first = BsDate(year, month, 1)
                val last = BsDate(year, month, maxDay)

                val firstAd = BsDateConverter.toAd(first)
                val lastAd = BsDateConverter.toAd(last)

                assertEquals(first, BsDateConverter.toBs(firstAd))
                assertEquals(last, BsDateConverter.toBs(lastAd))

                // Consecutive day count inside the month must match AD epoch difference
                val daySpan = BsDateConverter.daysFromCivil(lastAd.year, lastAd.month, lastAd.day) -
                    BsDateConverter.daysFromCivil(firstAd.year, firstAd.month, firstAd.day)
                assertEquals(maxDay - 1, daySpan)
            }
        }
    }

    @Test
    fun adLeapYearAndMonthLengths() {
        assertTrue(BsDateConverter.isAdLeapYear(2024))
        assertTrue(BsDateConverter.isAdLeapYear(2000))
        assertFalse(BsDateConverter.isAdLeapYear(1900))
        assertFalse(BsDateConverter.isAdLeapYear(2025))
        assertEquals(29, BsDateConverter.daysInAdMonth(2024, 2))
        assertEquals(28, BsDateConverter.daysInAdMonth(2025, 2))
    }

    @Test
    fun weekdayAndFormattingChecks() {
        // 2026-01-01 was a Thursday (4)
        assertEquals(4, BsDateConverter.dayOfWeekAd(AdDate(2026, 1, 1)))
        assertEquals(4, BsDateConverter.firstDayOfWeekOfAdMonth(2026, 1))

        assertEquals("Baisakh 1, 2083", BsDateConverter.formatBs(BsDate(2083, 1, 1)))
        assertEquals("Apr 14, 2026", BsDateConverter.formatAd(AdDate(2026, 4, 14)))
        assertNotNull(BsDateConverter.toBs(AdDate(2026, 4, 14)))
    }
}
