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

    /** Copies every page into private storage, reads the first page, then hands off to review. */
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

            val text = ocrEngine.recognizeOrEmpty(uris.first())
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
