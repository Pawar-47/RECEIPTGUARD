package com.receiptguard.core.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MoneyTest {

    @Test
    fun `plain decimal parses to minor units`() {
        assertEquals(34999L, Money.parseToMinor("349.99", "USD"))
    }

    @Test
    fun `thousands separator is ignored`() {
        assertEquals(129900L, Money.parseToMinor("1,299.00", "USD"))
    }

    @Test
    fun `comma decimal separator is understood`() {
        assertEquals(1250L, Money.parseToMinor("12,50", "EUR"))
    }

    @Test
    fun `zero decimal currency keeps whole units`() {
        assertEquals(1500L, Money.parseToMinor("1500", "JPY"))
    }

    @Test
    fun `unreadable text returns null`() {
        assertNull(Money.parseToMinor("not an amount", "USD"))
    }

    @Test
    fun `single decimal digit is padded`() {
        assertEquals(1290L, Money.parseToMinor("12.9", "USD"))
    }
}
