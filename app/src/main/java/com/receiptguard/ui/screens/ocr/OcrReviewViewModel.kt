package com.receiptguard.ui.screens.ocr

import androidx.lifecycle.ViewModel
import com.receiptguard.scanner.ScanSession
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow

@HiltViewModel
class OcrReviewViewModel @Inject constructor(
    private val scanSession: ScanSession,
) : ViewModel() {

    val draft: StateFlow<ScanSession.Draft> = scanSession.draft

    fun setMerchant(value: String) = scanSession.update { it.copy(merchant = value) }

    fun setDate(value: String) = scanSession.update { it.copy(dateText = value) }

    fun setTotal(value: String) = scanSession.update { it.copy(totalText = value) }

    fun setCurrency(value: String) = scanSession.update { it.copy(currencyCode = value) }

    fun discard() = scanSession.clear()
}
