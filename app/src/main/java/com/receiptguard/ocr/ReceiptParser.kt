package com.receiptguard.ocr

import java.text.Normalizer
import java.time.LocalDate
import java.util.Locale

/**
 * Turns OCR text into *suggestions*. Every field is optional and the review screen shows
 * them as editable proposals; nothing here ever overwrites something the person typed.
 *
 * Receipts are printed in every layout, language and date convention there is, so this
 * parser deliberately follows no fixed template. It looks for evidence by what a line
 * *says* rather than by where it sits, then reconciles the evidence across the whole
 * receipt: a day-first date proves the receipt is day-first, an unambiguous month-first
 * date proves the opposite, and only when the receipt settles nothing does the currency
 * decide. Amounts are read in either decimal convention ("1,234.56" or "1.234,56").
 */
object ReceiptParser {

    data class Suggestion(
        val merchant: String? = null,
        val product: String? = null,
        val orderNumber: String? = null,
        val date: LocalDate? = null,
        val totalMinor: Long? = null,
        val currencyCode: String? = null,
        val items: List<String> = emptyList(),
    )

    /** The merchant name is printed near the top; no need to read the whole receipt for it. */
    private const val MERCHANT_SEARCH_LINES = 14

    /** A single purchase is never worth more than a million in its own currency. */
    private const val MAX_AMOUNT_MINOR = 100_000_000L

    /** Currencies whose everyday writing puts the month first; everything else is day-first. */
    private val monthFirstCurrencies = setOf("USD")

    private val diacritics = Regex("\\p{M}+")
    private val whitespace = Regex("\\s+")
    private val amountToken = Regex("""\d[\d.,'’]*\d|\d""")
    private val leaderDots = Regex("""[.·•]{2,}|[-_=]{3,}""")
    private val quantityPrefix = Regex("""^\s*\d+\s*[xX*]\s+""")

    /** A space between digit groups is a thousands separator: "1 234,56" is one number. */
    private val digitGrouping = Regex("""(?<=\d)[ \u00A0](?=\d{3}(?!\d))""")

    private val isoDate = Regex("""(?:^|[^\d])(\d{4})[/.\-](\d{1,2})[/.\-](\d{1,2})(?!\d)""")
    private val numericDate = Regex("""(?:^|[^\d])(\d{1,2})[/.\-](\d{1,2})[/.\-](\d{4}|\d{2})(?!\d)""")

    // The day and the year must be separated by something: "MAY 2026" is a month and a
    // year, not the twentieth of May.
    private val dayBeforeMonthName =
        Regex("""(?:^|[^\d])(\d{1,2})[\s.,\-/]+([A-Za-z]{3,10})\.?[\s.,\-/]+(\d{4}|\d{2})(?!\d)""")
    private val monthNameBeforeDay =
        Regex("""(?:^|[^\d])([A-Za-z]{3,10})\.?[\s.,\-/]+(\d{1,2})[\s.,\-/]+(\d{4}|\d{2})(?!\d)""")

    /** Month names in the Latin-script languages the on-device model can actually read. */
    private val monthNames: Map<String, Int> = buildMap {
        listOf(
            1 to listOf("jan", "january", "janvier", "januar", "enero", "gennaio", "janeiro", "januari"),
            2 to listOf("feb", "february", "fevrier", "februar", "febrero", "febbraio", "fevereiro", "februari"),
            3 to listOf("mar", "march", "mars", "marz", "maerz", "marzo", "marco", "maart"),
            4 to listOf("apr", "april", "avril", "abril", "aprile"),
            5 to listOf("may", "mai", "mayo", "maggio", "maio", "mei"),
            6 to listOf("jun", "june", "juin", "juni", "junio", "giugno", "junho"),
            7 to listOf("jul", "july", "juillet", "juli", "julio", "luglio", "julho"),
            8 to listOf("aug", "august", "aout", "agosto", "augustus"),
            9 to listOf("sep", "sept", "september", "septembre", "septiembre", "settembre", "setembro"),
            10 to listOf("oct", "october", "octobre", "oktober", "octubre", "ottobre", "outubro"),
            11 to listOf("nov", "november", "novembre", "noviembre", "novembro"),
            12 to listOf("dec", "december", "decembre", "dezember", "diciembre", "dicembre", "dezembro"),
        ).forEach { (month, names) -> names.forEach { put(it, month) } }
    }

    private val currencyCodes = listOf(
        "USD", "EUR", "GBP", "INR", "JPY", "CNY", "KRW", "RUB", "CAD", "AUD", "NZD", "CHF",
        "SEK", "NOK", "DKK", "PLN", "CZK", "HUF", "RON", "TRY", "BRL", "MXN", "ARS", "CLP",
        "COP", "ZAR", "AED", "SAR", "QAR", "KWD", "SGD", "HKD", "TWD", "THB", "IDR", "MYR",
        "PHP", "VND", "ILS", "EGP", "NGN", "PKR", "LKR", "BDT", "UAH", "KZT",
    )

    /** Printed in upper case on receipts, so only upper case is read: no "try it" is TRY. */
    private val currencyCodeRegex = Regex("""\b(?:${currencyCodes.joinToString("|")})\b""")

    /** Longest first, so "R$" reads as Brazil instead of as a plain dollar. */
    private val currencySymbols = listOf(
        "R$" to "BRL", "$" to "USD", "€" to "EUR", "£" to "GBP", "₹" to "INR", "¥" to "JPY",
        "₩" to "KRW", "₽" to "RUB", "₺" to "TRY", "₪" to "ILS", "฿" to "THB", "₱" to "PHP",
        "₦" to "NGN", "₴" to "UAH", "₸" to "KZT", "₫" to "VND",
    )

    private val grandTotalWords = listOf(
        "grand total", "total due", "amount due", "balance due", "total amount", "total paid",
        "amount paid", "total to pay", "total payable", "montant total", "gesamtbetrag",
        "importe total", "valor total", "total a pagar", "total ttc",
    )

    private val totalWords = listOf("total", "totale", "gesamt", "importe", "montant", "totaal")
    private val totalWordsExact = wordRegexes(listOf("sum", "suma"))

    private val taxWords = wordRegexes(listOf("tax", "taxes", "vat", "gst", "hst", "pst", "sales tax"))

    /** Lines that talk about a part of the bill, or about money that is not the total. */
    private val notATotalWords = listOf(
        "subtotal", "sub-total", "sub total", "subtotale", "zwischensumme", "sous-total",
        "change", "cash", "tendered", "savings", "you saved", "discount", "remise", "rabatt",
        "descuento", "deposit", "tip", "gratuity", "rounding", "round off", "loyalty", "points",
    )

    /** Date lines that talk about another date than the purchase: returns, warranties, offers. */
    private val otherDateWords = listOf(
        "return", "expir", "valid", "warrant", "best before", "use by", "deliver", "due",
        "cut-off", "cutoff", "until", "offer", "renew", "replac",
    )

    private val merchantRejectWords = wordRegexes(
        listOf(
            "receipt", "invoice", "tax", "vat", "gst", "hst", "pst", "abn", "acn", "tel",
            "phone", "fax", "duplicate", "terminal", "thank", "signature", "customer",
        ),
    )
    private val merchantRejectSubstrings = listOf("@", "www", "http", "****", "....")

    private val weakMerchantWords = wordRegexes(
        listOf(
            "total", "subtotal", "change", "card", "visa", "mastercard", "amex", "eftpos",
            "order", "table", "server", "cashier", "date", "time", "amount", "balance", "qty",
            "item", "items", "price", "discount", "saving", "gift",
        ),
    )

    private val businessWords = listOf(
        "ltd", "limited", "inc", "llc", "gmbh", "corp", "company", "co.", "srl", "pty",
        " bv", " ag", "s.a", "sdn", "bhd",
    )

    private val retailWords = listOf(
        "store", "shop", "market", "cafe", "café", "coffee", "restaurant", "pharmacy",
        "boutique", "electronics", "outfitters", "supermarket", "bakery", "deli", "wine",
        "spirits", "gallery", "studio", "salon", "hardware", "supply", "grocer",
    )

    private val merchantLabel =
        Regex("""^\s*(?:merchant|store name|seller|vendor|shop)\s*[:\-]\s*(\S.*)$""", RegexOption.IGNORE_CASE)

    /**
     * Headings that introduce a product. A receipt says "Item", "Product", "Description",
     * "Goods" or "Article": the heading is the label, never the product itself.
     */
    private val productHeadings = setOf(
        "item", "items", "product", "products", "description", "goods", "article",
        "articles", "particulars", "item name", "item description", "product name",
        "product description", "product info", "item details", "product details",
    )

    /** A labelled product on one line: "Item: Headphones", "Product — USB-C cable". */
    private val productLabel = Regex(
        """^\s*(?:item|product|description|goods|article|particulars)(?:\s*(?:name|description|details|info))?\s*[:.\-–]\s*(\S.*)$""",
        RegexOption.IGNORE_CASE,
    )

    /** The columns of an itemised table, so a header row is not read as a product. */
    private val tableColumnWords = wordRegexes(
        listOf("qty", "quantity", "price", "amount", "rate", "unit", "total", "code", "sku", "discount", "tax", "uom"),
    )

    /** "Order no.", "Invoice #", "Receipt 0042": the reference a retailer prints. */
    private val orderLabel = Regex(
        """\b(?:order|invoice|receipt|bill|ref|reference|transaction)\s*(?:no\.?|number|#|id)?\s*[:#\-]?\s*([A-Za-z0-9][A-Za-z0-9\-/]{3,})\b""",
        RegexOption.IGNORE_CASE,
    )

    private val itemSkipWords = wordRegexes(
        listOf(
            "receipt", "invoice", "tel", "phone", "fax", "thank", "welcome", "change", "cash",
            "card", "visa", "mastercard", "amex", "eftpos", "auth", "terminal", "date", "time",
            "server", "table", "cashier", "order", "gst", "abn", "vat", "tax", "total",
            "subtotal", "balance", "amount", "qty", "quantity", "points",
        ),
    )
    private val itemSkipSubstrings = listOf("@", "www", "http", "****")

    fun parse(text: String, defaultCurrency: String): Suggestion {
        val lines = normaliseLines(text)
        if (lines.isEmpty()) return Suggestion()

        val currency = guessCurrency(text, defaultCurrency)
        val items = guessItems(lines)
        return Suggestion(
            merchant = guessMerchant(lines),
            product = guessProduct(lines) ?: items.firstOrNull(),
            orderNumber = guessOrderNumber(lines),
            date = guessDate(lines, currency),
            totalMinor = guessTotal(lines),
            currencyCode = currency,
            items = items,
        )
    }

    // --- lines -------------------------------------------------------------------

    private fun normaliseLines(text: String): List<String> =
        text.lines()
            .map { line ->
                line.replace('\u00A0', ' ')
                    .replace('–', '-')
                    .replace('—', '-')
                    .replace('•', ' ')
                    .let { whitespace.replace(it, " ") }
                    .trim()
            }
            .filter { it.isNotEmpty() }

    private fun normaliseWord(raw: String): String =
        diacritics.replace(Normalizer.normalize(raw.lowercase(Locale.ROOT), Normalizer.Form.NFD), "")

    private fun wordRegexes(words: List<String>): List<Regex> =
        words.map { Regex("\\b${Regex.escape(it)}\\b", RegexOption.IGNORE_CASE) }

    private fun containsAnyWord(text: String, words: List<Regex>): Boolean =
        words.any { it.containsMatchIn(text) }

    // --- dates -------------------------------------------------------------------

    /**
     * One date found in one line. A numeric date is stored twice because "12/04/2026" is
     * December 4 in one convention and April 12 in the other; only the receipt can say.
     */
    private data class DateMatch(
        val range: IntRange,
        val dayFirst: LocalDate? = null,
        val monthFirst: LocalDate? = null,
        val fixed: LocalDate? = null,
    )

    private fun dateMatchesOn(line: String): List<DateMatch> {
        val matches = mutableListOf<DateMatch>()

        isoDate.findAll(line).forEach { match ->
            val date = localDate(
                year = match.groupValues[1].toIntOrNull(),
                month = match.groupValues[2].toIntOrNull(),
                day = match.groupValues[3].toIntOrNull(),
            )
            if (date != null) matches += DateMatch(range = match.range, fixed = date)
        }

        numericDate.findAll(line).forEach { match ->
            val first = match.groupValues[1].toIntOrNull()
            val second = match.groupValues[2].toIntOrNull()
            val year = expandYear(match.groupValues[3].toIntOrNull())
            if (first == null || second == null || year == null) return@forEach
            val dayFirst = localDate(year, month = second, day = first)
            val monthFirst = localDate(year, month = first, day = second)
            if (dayFirst == null && monthFirst == null) return@forEach
            matches += DateMatch(range = match.range, dayFirst = dayFirst, monthFirst = monthFirst)
        }

        dayBeforeMonthName.findAll(line).forEach { match ->
            val date = localDate(
                year = expandYear(match.groupValues[3].toIntOrNull()),
                month = monthIndex(match.groupValues[2]),
                day = match.groupValues[1].toIntOrNull(),
            )
            if (date != null) matches += DateMatch(range = match.range, fixed = date)
        }

        monthNameBeforeDay.findAll(line).forEach { match ->
            val date = localDate(
                year = expandYear(match.groupValues[3].toIntOrNull()),
                month = monthIndex(match.groupValues[1]),
                day = match.groupValues[2].toIntOrNull(),
            )
            if (date != null) matches += DateMatch(range = match.range, fixed = date)
        }

        return matches
    }

    private fun guessDate(lines: List<String>, currency: String): LocalDate? {
        val matches = lines.flatMapIndexed { index, line ->
            dateMatchesOn(line).map { match -> index to match }
        }
        if (matches.isEmpty()) return null

        // A date that only works one way round settles the convention for the whole receipt.
        val dayFirstOnly = matches.count { it.second.dayFirst != null && it.second.monthFirst == null }
        val monthFirstOnly = matches.count { it.second.monthFirst != null && it.second.dayFirst == null }
        val monthFirst = when {
            monthFirstOnly > dayFirstOnly -> true
            dayFirstOnly > monthFirstOnly -> false
            else -> currency.uppercase(Locale.ROOT) in monthFirstCurrencies
        }

        val resolved = matches.mapNotNull { (index, match) ->
            val date = match.fixed ?: if (monthFirst) match.monthFirst else match.dayFirst
            if (date == null) null else Triple(index, lines[index], date)
        }
        if (resolved.isEmpty()) return null

        // A return-by or warranty date is not the day the purchase was made.
        return (resolved.firstOrNull { !isAnotherKindOfDate(it.second) } ?: resolved.first()).third
    }

    private fun isAnotherKindOfDate(line: String): Boolean {
        val lower = line.lowercase(Locale.ROOT)
        return otherDateWords.any { lower.contains(it) }
    }

    private fun localDate(year: Int?, month: Int?, day: Int?): LocalDate? {
        if (year == null || month == null || day == null) return null
        if (year !in 1990..2100 || month !in 1..12 || day !in 1..31) return null
        return runCatching { LocalDate.of(year, month, day) }.getOrNull()
    }

    private fun expandYear(year: Int?): Int? = when {
        year == null -> null
        year >= 100 -> year.takeIf { it in 1990..2100 }
        year >= 70 -> 1900 + year
        else -> 2000 + year
    }

    private fun monthIndex(raw: String): Int? {
        val word = normaliseWord(raw)
        return monthNames[word] ?: monthNames[word.take(3)]
    }

    // --- money -------------------------------------------------------------------

    private fun guessTotal(lines: List<String>): Long? {
        val ranked = lines.mapNotNull { line ->
            val rank = totalRank(line)
            if (rank == 0) null else largestAmountOn(line)?.let { rank to it }
        }
        if (ranked.isEmpty()) {
            // No line names a total: the largest amount on the receipt is the best guess.
            return lines.mapNotNull { largestAmountOn(it) }.maxOrNull()
        }
        val bestRank = ranked.maxOf { it.first }
        return ranked.filter { it.first == bestRank }.maxOf { it.second }
    }

    /** 3 for "grand total", 2 for "total", 1 for a total that is really a tax line, 0 for none. */
    private fun totalRank(line: String): Int {
        val lower = line.lowercase(Locale.ROOT)
        if (notATotalWords.any { lower.contains(it) }) return 0

        val tier = when {
            grandTotalWords.any { lower.contains(it) } -> 3
            totalWords.any { lower.contains(it) } -> 2
            containsAnyWord(lower, totalWordsExact) -> 2
            else -> 0
        }
        if (tier == 0) return 0

        // "VAT TOTAL" is the tax part of the bill, not the bill: rank it below a plain total.
        return if (containsAnyWord(lower, taxWords)) maxOf(1, tier - 1) else tier
    }

    private fun largestAmountOn(line: String): Long? = amountsOn(line).maxOrNull()

    /** Every amount on the line, in minor units, never the digits inside a date. */
    private fun amountsOn(line: String): List<Long> {
        val text = digitGrouping.replace(line, "")
        val dateRanges = dateMatchesOn(text).map { it.range }
        return amountToken.findAll(text)
            .filterNot { match ->
                dateRanges.any { range -> range.first <= match.range.first && match.range.last <= range.last }
            }
            .mapNotNull { parseAmount(it.value) }
            .toList()
    }

    /**
     * "1,234.56", "1.234,56", "1 234,56" and "12,50" all mean what the receipt says: the
     * last separator is the decimal one when it is followed by one or two digits.
     */
    private fun parseAmount(raw: String): Long? {
        val token = raw.trim { it == '.' || it == ',' || it == '\'' || it == '’' }
        if (token.isEmpty()) return null

        val lastSeparator = token.indexOfLast { it == '.' || it == ',' }
        val fraction = if (lastSeparator >= 0) token.substring(lastSeparator + 1) else ""
        val decimal = lastSeparator > 0 &&
            fraction.length in 1..2 &&
            token.substring(0, lastSeparator).any(Char::isDigit)

        val wholePart = if (decimal) token.substring(0, lastSeparator) else token
        val whole = wholePart.filter(Char::isDigit).toLongOrNull() ?: return null
        val cents = if (decimal) {
            fraction.filter(Char::isDigit).padEnd(2, '0').take(2).toLongOrNull() ?: 0L
        } else {
            0L
        }
        return (whole * 100 + cents).takeIf { it in 1..MAX_AMOUNT_MINOR }
    }

    private fun guessCurrency(text: String, defaultCurrency: String): String {
        currencyCodeRegex.find(text)?.value?.let { return it }
        currencySymbols.firstOrNull { (symbol, _) -> text.contains(symbol) }?.let { return it.second }
        return defaultCurrency
    }

    // --- merchant ----------------------------------------------------------------

    private fun guessMerchant(lines: List<String>): String? {
        lines.firstNotNullOfOrNull { line ->
            merchantLabel.find(line)?.groupValues?.get(1)
                ?.trim()
                ?.takeIf { it.count(Char::isLetter) >= 2 }
        }?.let { return it }

        val best = lines.take(MERCHANT_SEARCH_LINES)
            .mapIndexedNotNull { index, line -> merchantScore(index, line) }
            .maxByOrNull { it.second }
        if (best != null && best.second >= 1) return best.first

        return lines.firstOrNull { line -> line.any(Char::isLetter) && line.length in 3..44 }
    }

    private fun merchantScore(index: Int, line: String): Pair<String, Int>? {
        if (!looksLikeMerchant(line)) return null
        val lower = line.lowercase(Locale.ROOT)
        val letters = line.count(Char::isLetter)

        var score = when (index) {
            0 -> 6
            1 -> 3
            2 -> 2
            3 -> 1
            else -> 0
        }
        if (letters >= 3 && line == line.uppercase(Locale.ROOT)) score += 4
        if (businessWords.any { lower.contains(it) }) score += 4
        if (retailWords.any { lower.contains(it) }) score += 2
        if (containsAnyWord(lower, weakMerchantWords)) score -= 6
        if (line.any(Char::isDigit)) score -= 4
        if (line.length > 44) score -= 2
        return line to score
    }

    private fun looksLikeMerchant(line: String): Boolean {
        if (line.length !in 3..60) return false
        if (line.count(Char::isLetter) < 3) return false
        val lower = line.lowercase(Locale.ROOT)
        if (containsAnyWord(lower, merchantRejectWords)) return false
        if (merchantRejectSubstrings.any { lower.contains(it) }) return false
        if (dateMatchesOn(line).isNotEmpty()) return false
        return true
    }

    // --- products ----------------------------------------------------------------

    /**
     * The product name. A receipt labels it "Item", "Product", "Description", "Goods" or
     * "Article", on one line with the name or as a heading above it; the label is read as
     * meaning, never as one fixed field name.
     */
    private fun guessProduct(lines: List<String>): String? {
        lines.firstNotNullOfOrNull { line -> labelledProduct(line) }?.let { return it }
        lines.forEachIndexed { index, line ->
            if (isProductHeading(line)) {
                nextProductValue(lines, index)?.let { return it }
            }
        }
        return null
    }

    private fun labelledProduct(line: String): String? {
        val value = productLabel.find(line)?.groupValues?.get(1) ?: return null
        val name = itemName(value)
        return name.takeIf { it.length in 2..60 && it.count(Char::isLetter) >= 2 }
    }

    /** "Item", "Product", "Description", "Goods": a heading, never the product itself. */
    private fun isProductHeading(line: String): Boolean {
        if (line.length > 30) return false
        if (amountsOn(line).isNotEmpty()) return false
        return line.trim(':','.','-',' ').lowercase(Locale.ROOT) in productHeadings
    }

    /**
     * The name under a heading: the first following line that describes something rather
     * than being another heading, a table header, a price or a date.
     */
    private fun nextProductValue(lines: List<String>, headingIndex: Int): String? {
        val limit = minOf(lines.size, headingIndex + 4)
        for (index in headingIndex + 1 until limit) {
            val line = lines[index]
            if (isProductHeading(line)) continue
            if (totalRank(line) > 0) return null
            if (looksLikeTableHeader(line)) continue
            if (dateMatchesOn(line).isNotEmpty()) return null

            val name = itemName(line)
            if (name.length !in 2..60) continue
            if (name.count(Char::isLetter) < 2) continue
            return name
        }
        return null
    }

    private fun looksLikeTableHeader(line: String): Boolean {
        val lower = line.lowercase(Locale.ROOT)
        return tableColumnWords.count { it.containsMatchIn(lower) } >= 2
    }

    // --- order numbers -----------------------------------------------------------

    /** "Order no.", "Invoice #", "Receipt 0042": the reference the retailer prints. */
    private fun guessOrderNumber(lines: List<String>): String? {
        lines.forEach { line ->
            val match = orderLabel.find(line) ?: return@forEach
            val reference = match.groupValues[1].trim('-', '/', ':')
            if (reference.length !in 4..24) return@forEach
            if (reference.none(Char::isDigit)) return@forEach
            if (reference.count(Char::isLetter) > reference.length / 2 + 1) return@forEach
            return reference
        }
        return null
    }

    // --- items -------------------------------------------------------------------

    /**
     * Lines that name a product: a labelled value ("Item: Headphones"), a name under a
     * heading ("Item" and then "Headphones"), a heading and a name on one line, or any
     * other line that carries a description and a price. No "items" heading is required.
     */
    private fun guessItems(lines: List<String>): List<String> {
        val seen = mutableSetOf<String>()
        val items = mutableListOf<String>()

        lines.forEachIndexed { index, line ->
            if (items.size >= 20) return@forEachIndexed

            labelledProduct(line)?.let { name ->
                if (addItem(items, seen, name)) return@forEachIndexed
            }

            if (isProductHeading(line)) {
                nextProductValue(lines, index)?.let { addItem(items, seen, it) }
                return@forEachIndexed
            }

            // "Item Headphones 199.00": the heading and the name share a line.
            if (isProductHeading(line.substringBefore(' '))) {
                if (!looksLikeTableHeader(line)) {
                    stripHeading(line)?.let { name -> addItem(items, seen, name) }
                }
                return@forEachIndexed
            }

            if (totalRank(line) > 0) return@forEachIndexed
            if (!looksLikeItemLine(line)) return@forEachIndexed
            addItem(items, seen, itemName(line))
        }
        return items
    }

    private fun addItem(items: MutableList<String>, seen: MutableSet<String>, name: String): Boolean {
        if (name.length !in 2..60) return false
        if (name.count(Char::isLetter) < 2) return false
        if (!seen.add(name.lowercase(Locale.ROOT))) return false
        items += name
        return true
    }

    /** "Item Headphones 199.00" → "Headphones"; a line that is only a heading → null. */
    private fun stripHeading(line: String): String? {
        val first = line.substringBefore(' ')
        val rest = line.removePrefix(first).trim()
        if (rest.count(Char::isLetter) < 2) return null
        return itemName(rest).takeIf { it.length in 2..60 && it.count(Char::isLetter) >= 2 }
    }

    private fun looksLikeItemLine(line: String): Boolean {
        val lower = line.lowercase(Locale.ROOT)
        if (containsAnyWord(lower, itemSkipWords)) return false
        if (itemSkipSubstrings.any { lower.contains(it) }) return false
        if (dateMatchesOn(line).isNotEmpty()) return false
        return amountsOn(line).isNotEmpty()
    }

    private fun itemName(line: String): String {
        val withoutQuantity = quantityPrefix.replace(line, "")
        return leaderDots.replace(withoutQuantity, " ")
            .replace(amountToken, " ")
            .let { whitespace.replace(it, " ") }
            .trim()
            .trim('.', ',', ':', ';', '-', '$', '€', '£', '₹', '¥', '*', '@', '|')
            .trim()
    }
}
