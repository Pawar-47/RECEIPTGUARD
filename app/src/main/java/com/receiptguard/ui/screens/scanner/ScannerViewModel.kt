package com.receiptguard.ui.screens.scanner

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.receiptguard.data.repository.PurchaseRepository
import com.receiptguard.data.repository.SettingsRepository
import com.receiptguard.ocr.OcrEngine
import com.receiptguard.ocr.ReceiptParser
import com.receiptguard.scanner.ReceiptFileStore
import com.receiptguard.scanner.ScanSession
import com.receiptguard.scanner.StoredFile
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class ScannerViewModel @Inject constructor(
    private val fileStore: ReceiptFileStore,
    private val ocrEngine: OcrEngine,
    private val scanSession: ScanSession,
    private val purchaseRepository: PurchaseRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    companion object {
        /** A longer receipt is read page by page; three pages hold every normal receipt. */
        private const val MAX_OCR_PAGES = 3
    }

    data class UiState(
        val busy: Boolean = false,
        val message: String? = null,
        val ready: Boolean = false,
        val duplicateOfId: Long? = null,
        val duplicateTitle: String? = null,
    )

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    fun dismissMessage() {
        _state.value = _state.value.copy(message = null)
    }

    fun reportUnavailable(message: String) {
        _state.value = _state.value.copy(busy = false, message = message)
    }

    /**
     * Copies every page into private storage and reads up to three of them, then either
     * hands off to review or says that the receipt is already in the vault.
     */
    fun process(uris: List<Uri>) {
        if (uris.isEmpty()) return
        _state.value = UiState(busy = true)
        viewModelScope.launch {
            val settings = settingsRepository.current()
            val stored = mutableListOf<StoredFile>()
            uris.forEachIndexed { index, uri ->
                fileStore.save(uri, index)?.let { stored += it }
            }
            if (stored.isEmpty()) {
                _state.value = UiState(message = "Those pages could not be saved. Try again.")
                return@launch
            }

            // Every page matters: on an itemised receipt the total is often on the last page.
            val text = buildString {
                uris.take(MAX_OCR_PAGES).forEach { uri ->
                    val page = ocrEngine.recognizeOrEmpty(uri)
                    if (page.isNotBlank()) {
                        if (isNotEmpty()) append('\n')
                        append(page)
                    }
                }
            }
            val suggestion = ReceiptParser.parse(text, settings.defaultCurrency)
            scanSession.start(stored, text, suggestion)

            // A photograph taken again, or read again, is still the same receipt.
            val sameReceipt = purchaseRepository.findSameReceipt(
                merchantName = suggestion.merchant.orEmpty(),
                orderNumber = suggestion.orderNumber.orEmpty(),
                purchaseDate = suggestion.date,
                totalMinor = suggestion.totalMinor,
            )
            if (sameReceipt != null) {
                scanSession.update { it.copy(duplicateOfTitle = sameReceipt.title) }
                _state.value = UiState(
                    message = "This receipt is already saved as \"${sameReceipt.title}\".",
                    duplicateOfId = sameReceipt.id,
                    duplicateTitle = sameReceipt.title,
                )
                return@launch
            }

            // The same file saved twice, even when nothing could be read from it.
            var duplicate: com.receiptguard.data.db.entity.ReceiptDocumentEntity? = null
            for (file in stored) {
                val found = purchaseRepository.findByHash(file.sha256)
                if (found != null) {
                    duplicate = found
                    break
                }
            }
            if (duplicate != null) {
                scanSession.update { it.copy(duplicateOfTitle = "Purchase #${duplicate.purchaseId}") }
            }
            _state.value = UiState(ready = true)
        }
    }

    /** Saves the receipt even though one looking the same is already in the vault. */
    fun saveAnyway() {
        scanSession.update { it.copy(duplicateOfTitle = null) }
        _state.value = UiState(ready = true)
    }

    /** Don't add this receipt: the scan is discarded and the entry screen comes back. */
    fun cancelDuplicate() {
        scanSession.clear()
        _state.value = UiState()
    }
}
