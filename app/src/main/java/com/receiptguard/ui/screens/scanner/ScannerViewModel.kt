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
    )

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    fun dismissMessage() {
        _state.value = _state.value.copy(message = null)
    }

    /** Copies every page into private storage, reads up to three of them, then hands off. */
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

            var duplicate: com.receiptguard.data.db.entity.ReceiptDocumentEntity? = null
            for (file in stored) {
                val found = purchaseRepository.findByHash(file.sha256)
                if (found != null) {
                    duplicate = found
                    break
                }
            }

            scanSession.start(stored, text, suggestion)
            if (duplicate != null) {
                scanSession.update { it.copy(duplicateOfTitle = "Purchase #${duplicate.purchaseId}") }
            }
            _state.value = UiState(ready = true)
        }
    }
}
