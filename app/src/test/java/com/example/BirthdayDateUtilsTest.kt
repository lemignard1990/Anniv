package com.example

import com.example.data.model.BirthdayDateUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class BirthdayDateUtilsTest {

    @Test
    fun `nextBirthdayInfo computes exact J-7 countdown and celebration year`() {
        val today = Calendar.getInstance().apply {
            set(Calendar.YEAR, 2026)
            set(Calendar.MONTH, Calendar.DECEMBER)
            set(Calendar.DAY_OF_MONTH, 18)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val (daysDec25, yearDec25) = BirthdayDateUtils.nextBirthdayInfo(25, 12, today)
        assertEquals(7, daysDec25)
        assertEquals(2026, yearDec25)

        val (daysToday, yearToday) = BirthdayDateUtils.nextBirthdayInfo(18, 12, today)
        assertEquals(0, daysToday)
        assertEquals(2026, yearToday)

        val (daysPassed, yearPassed) = BirthdayDateUtils.nextBirthdayInfo(10, 12, today)
        assertEquals(357, daysPassed)
        assertEquals(2027, yearPassed)
    }

    @Test
    fun `formatCountdownLabel formats J-7 and today labels in French`() {
        assertEquals("Aujourd'hui !", BirthdayDateUtils.formatCountdownLabel(0))
        assertEquals("Demain", BirthdayDateUtils.formatCountdownLabel(1))
        assertEquals("J-7", BirthdayDateUtils.formatCountdownLabel(7))
        assertEquals("Dans 12 j", BirthdayDateUtils.formatCountdownLabel(12))
    }

    @Test
    fun `computeExactAge enforces exact 25 year boundary`() {
        val today = Calendar.getInstance().apply {
            set(Calendar.YEAR, 2026)
            set(Calendar.MONTH, Calendar.DECEMBER)
            set(Calendar.DAY_OF_MONTH, 18)
        }

        assertEquals(25, BirthdayDateUtils.computeExactAge(18, 12, 2001, today))
        assertEquals(24, BirthdayDateUtils.computeExactAge(19, 12, 2001, today))
        assertEquals(26, BirthdayDateUtils.computeExactAge(17, 12, 2000, today))
    }

    @Test
    fun `isValidCalendarDate validates leap years and month lengths`() {
        assertTrue(BirthdayDateUtils.isValidCalendarDate(29, 2, 2000))
        assertFalse(BirthdayDateUtils.isValidCalendarDate(29, 2, 2001))
        assertFalse(BirthdayDateUtils.isValidCalendarDate(31, 4, 1995))
        assertTrue(BirthdayDateUtils.isValidCalendarDate(30, 4, 1995))
    }
}
