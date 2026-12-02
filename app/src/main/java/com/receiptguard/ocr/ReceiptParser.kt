package com.receiptguard.ocr

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Turns OCR text into *suggestions*. Every field is optional and the UI shows them as
 * editable proposals; nothing here ever overwrites something the person typed.
 */
object ReceiptParser {

    data class Suggestion(
        val merchant: String? = null,
        val date: LocalDate? = null,
        val totalMinor: Long? = null,
        val currencyCode: String? = null,
        val items: List<String> = emptyList(),
    )

    private val totalKeywords = listOf(
        "total", "amount due", "balance due", "grand total", "total due", "amount paid",
    )

    private val dateFormats = listOf(
        DateTimeFormatter.ISO_LOCAL_DATE,
        DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH),
        DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH),
        DateTimeFormatter.ofPattern("MMM d yyyy", Locale.ENGLISH),
        // Month-first is tried before day-first because receipts are ambiguous by nature and
        // this ordering is deterministic rather than dependent on the device locale.
        DateTimeFormatter.ofPattern("M/d/yyyy", Locale.ENGLISH),
        DateTimeFormatter.ofPattern("d/M/yyyy", Locale.ENGLISH),
        DateTimeFormatter.ofPattern("d-M-yyyy", Locale.ENGLISH),
        DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale.ENGLISH),
    )

    private val currencySymbols = mapOf(
        '$' to "USD",
        '€' to "EUR",
        '£' to "GBP",
        '₹' to "INR",
        '¥' to "JPY",
    )

    private val amountRegex = Regex("""(\d{1,3}(?:[ ,]\d{3})*|\d+)([.,]\d{2})?""")

    fun parse(text: String, defaultCurrency: String): Suggestion {
        val lines = text.lines().map { it.trim() }.filter { it.isNotBlank() }
        if (lines.isEmpty()) return Suggestion()

        return Suggestion(
            merchant = guessMerchant(lines),
            date = guessDate(lines),
            totalMinor = guessTotal(lines),
            currencyCode = guessCurrency(text) ?: defaultCurrency,
            items = guessItems(lines),
        )
    }

    private fun guessMerchant(lines: List<String>): String? =
        lines.firstOrNull { line ->
            line.length in 3..44 &&
                line.any { it.isLetter() } &&
                line.none { it.isDigit() && line.count { c -> c.isDigit() } > line.length / 2 } &&
                !line.contains("receipt", ignoreCase = true) || line.contains("store", ignoreCase = true)
        } ?: lines.firstOrNull { it.any(Char::isLetter) }

    private fun guessDate(lines: List<String>): LocalDate? {
        lines.forEach { line ->
            val candidate = line.filter { it.isDigit() || it == '/' || it == '-' || it == '.' || it.isLetter() || it == ' ' }
                .trim()
            dateFormats.forEach { format ->
                val parsed = runCatching { LocalDate.parse(candidate, format) }.getOrNull()
                if (parsed != null && parsed.year in 1990..2100) return parsed
            }
            Regex("""(\d{4})-(\d{2})-(\d{2})""").find(line)?.let { match ->
                val parsed = runCatching {
                    LocalDate.of(
                        match.groupValues[1].toInt(),
                        match.groupValues[2].toInt(),
                        match.groupValues[3].toInt(),
                    )
                }.getOrNull()
                if (parsed != null) return parsed
            }
        }
        return null
    }

    private fun guessTotal(lines: List<String>): Long? {
        val candidateLines = lines.filter { line ->
            totalKeywords.any { line.contains(it, ignoreCase = true) }
        }
        if (candidateLines.isEmpty()) {
            // Fall back to the largest amount on the receipt; usually the total.
            return lines.mapNotNull { lastAmountOn(it) }.maxOrNull()
        }
        return candidateLines.mapNotNull { lastAmountOn(it) }.maxOrNull()
    }

    private fun guessCurrency(text: String): String? =
        currencySymbols.entries.firstOrNull { text.contains(it.key) }?.value

    private fun guessItems(lines: List<String>): List<String> {
        val start = lines.indexOfFirst { it.contains("item", ignoreCase = true) }
        val end = lines.indexOfFirst { line -> totalKeywords.any { line.contains(it, ignoreCase = true) } }
        if (start < 0 || end <= start) return emptyList()
        return lines.subList(start + 1, end)
            .filter { it.length in 2..60 }
            .take(20)
    }

    private fun lastAmountOn(line: String): Long? {
        val matches = amountRegex.findAll(line).toList()
        val match = matches.lastOrNull() ?: return null
        val whole = match.groupValues[1].replace(" ", "").replace(",", "")
        val fraction = match.groupValues[2].replace(',', '.')
        val value = runCatching { whole.toLong() * 100 + parseFraction(fraction) }.getOrNull()
        return value?.takeIf { it in 1..100_000_000 }
    }

    private fun parseFraction(fraction: String): Long {
        if (fraction.isBlank()) return 0
        val digits = fraction.drop(1)
        return digits.padEnd(2, '0').take(2).toLongOrNull() ?: 0
    }
}
