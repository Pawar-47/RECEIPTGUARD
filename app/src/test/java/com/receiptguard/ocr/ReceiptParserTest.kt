package com.receiptguard.ocr

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReceiptParserTest {

    private val receipt = """
        WILLIAMS SONOMA
        1200 Commerce Ave
        12/04/2026

        Barista Express         699.95
        Tax                      52.50

        TOTAL                  752.45
        VISA ************1234
    """.trimIndent()

    @Test
    fun `merchant is taken from the first text line`() {
        val suggestion = ReceiptParser.parse(receipt, "USD")
        assertEquals("WILLIAMS SONOMA", suggestion.merchant)
    }

    @Test
    fun `total is read from the total line`() {
        val suggestion = ReceiptParser.parse(receipt, "USD")
        assertEquals(75245L, suggestion.totalMinor)
    }

    @Test
    fun `date is recognised`() {
        val suggestion = ReceiptParser.parse(receipt, "USD")
        assertEquals(LocalDate.of(2026, 12, 4), suggestion.date)
    }

    @Test
    fun `currency symbol is detected`() {
        val suggestion = ReceiptParser.parse("TOTAL $12.00", "EUR")
        assertEquals("USD", suggestion.currencyCode)
    }

    @Test
    fun `empty text yields an empty suggestion rather than throwing`() {
        val suggestion = ReceiptParser.parse("   ", "USD")
        assertTrue(suggestion.merchant == null && suggestion.totalMinor == null)
    }
}
