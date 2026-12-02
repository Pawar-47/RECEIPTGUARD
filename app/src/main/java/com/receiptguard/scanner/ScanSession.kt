package com.receiptguard.scanner

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Carries what the scanner produced across the scanner → OCR review → purchase form
 * screens. Deliberately in memory only: an abandoned scan leaves nothing behind.
 */
@Singleton
class ScanSession @Inject constructor() {

    data class Draft(
        val files: List<StoredFile> = emptyList(),
        val ocrText: String = "",
        val title: String = "",
        val merchant: String = "",
        val dateText: String = "",
        val totalText: String = "",
        val currencyCode: String = "USD",
        val orderNumber: String = "",
        val serialNumber: String = "",
        val returnText: String = "",
        val warrantyText: String = "",
        val items: List<com.receiptguard.ocr.ReceiptParser.Item> = emptyList(),
        val repaired: List<String> = emptyList(),
        val duplicateOfTitle: String? = null,
    )

    private val _draft = MutableStateFlow(Draft())
    val draft: StateFlow<Draft> = _draft.asStateFlow()

    fun start(files: List<StoredFile>, ocrText: String, parsed: com.receiptguard.ocr.ReceiptParser.Suggestion) {
        _draft.value = Draft(
            files = files,
            ocrText = ocrText,
            title = parsed.product.orEmpty(),
            merchant = parsed.merchant.orEmpty(),
            dateText = parsed.date?.toString().orEmpty(),
            totalText = parsed.totalMinor?.let { minor -> formatMinor(minor) }.orEmpty(),
            currencyCode = parsed.currencyCode ?: "USD",
            orderNumber = parsed.orderNumber.orEmpty(),
            serialNumber = parsed.serialNumber.orEmpty(),
            returnText = parsed.returnBy?.toString().orEmpty(),
            warrantyText = parsed.warrantyEnd?.toString().orEmpty(),
            items = parsed.items,
            repaired = parsed.repaired,
        )
    }

    fun update(transform: (Draft) -> Draft) {
        _draft.value = transform(_draft.value)
    }

    fun clear() {
        _draft.value = Draft()
    }

    private fun formatMinor(minor: Long): String {
        val whole = minor / 100
        val cents = (minor % 100).toString().padStart(2, '0')
        return "$whole.$cents"
    }
}
