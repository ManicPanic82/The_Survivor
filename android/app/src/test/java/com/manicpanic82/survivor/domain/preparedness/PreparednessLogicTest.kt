package com.manicpanic82.survivor.domain.preparedness

import org.junit.Assert.assertEquals
import org.junit.Test

class PreparednessLogicTest {
    private val today = 20_000L

    @Test fun `expiry boundaries`() {
        assertEquals(ExpiryStatus.EXPIRED, PreparednessLogic.expiryStatus(today - 1, today))
        assertEquals(ExpiryStatus.EXPIRING_SOON, PreparednessLogic.expiryStatus(today, today))
        assertEquals(ExpiryStatus.EXPIRING_SOON, PreparednessLogic.expiryStatus(today + 30, today))
        assertEquals(ExpiryStatus.OK, PreparednessLogic.expiryStatus(today + 31, today))
        assertEquals(ExpiryStatus.NO_EXPIRY, PreparednessLogic.expiryStatus(null, today))
    }

    @Test fun `days until expiry sign`() {
        assertEquals(10L, PreparednessLogic.daysUntilExpiry(today + 10, today))
        assertEquals(-3L, PreparednessLogic.daysUntilExpiry(today - 3, today))
        assertEquals(null, PreparednessLogic.daysUntilExpiry(null, today))
    }

    @Test fun `completion percent`() {
        fun item(done: Boolean) = PreparedItem("i", "x", PreparedKind.CHECKLIST, done = done)
        assertEquals(0, PreparednessLogic.completionPercent(emptyList()))
        assertEquals(0, PreparednessLogic.completionPercent(listOf(item(false), item(false))))
        assertEquals(50, PreparednessLogic.completionPercent(listOf(item(true), item(false))))
        assertEquals(100, PreparednessLogic.completionPercent(listOf(item(true))))
        assertEquals(33, PreparednessLogic.completionPercent(listOf(item(true), item(false), item(false))))
    }

    @Test fun `expiry label is text`() {
        assertEquals("No expiry recorded", PreparednessLogic.expiryLabel(ExpiryStatus.NO_EXPIRY, null))
        assertEquals("Expires today", PreparednessLogic.expiryLabel(ExpiryStatus.EXPIRING_SOON, 0L))
        assertEquals("Expired 3d ago", PreparednessLogic.expiryLabel(ExpiryStatus.EXPIRED, -3L))
    }
}
