package com.pm.ridepay.util

import junit.framework.TestCase.assertEquals
import junit.framework.TestCase.assertFalse
import junit.framework.TestCase.assertNull
import junit.framework.TestCase.assertTrue
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDateTime

class FormattersTest {
    @Test
    fun `money drops trailing zeros and shows the rupee sign`() {
        assertEquals("₹80", formatMoney(BigDecimal("80.00")))
        assertEquals("₹22.5", formatMoney(BigDecimal("22.50")))
        assertEquals("₹0", formatMoney(BigDecimal("0.00")))
        assertEquals("₹100", formatMoney(BigDecimal("100")))
    }


    @Test
    fun `isToday is true for now and false for yesterday`() {
        assertTrue(isToday(LocalDateTime.now().toString()))
        assertFalse(isToday(LocalDateTime.now().minusDays(1).toString()))
    }


    @Test
    fun `isToday is false for text that is not a date`() {
        assertFalse(isToday("garbage"))
    }


    @Test
    fun `duration is shown in whole minutes`() {
        assertEquals("12 min", formatDuration("2026-11-10T09:00:00", "2026-11-10T09:12:30"))
        assertEquals("under a minute", formatDuration("2026-11-10T09:00:00", "2026-11-10T09:00:30"))
        assertNull(formatDuration("2026-11-10T09:00:00", null))
    }
}