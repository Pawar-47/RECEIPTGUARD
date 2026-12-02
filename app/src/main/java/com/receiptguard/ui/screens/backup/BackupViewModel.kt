package com.receiptguard.ui.screens.backup

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.receiptguard.data.backup.BackupManager
import com.receiptguard.data.backup.BackupResult
import com.receiptguard.data.export.ExportManager
import com.receiptguard.data.export.ExportResult
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class BackupViewModel @Inject constructor(
    private val backupManager: BackupManager,
    private val exportManager: ExportManager,
) : ViewModel() {

    data class UiState(
        val working: Boolean = false,
        val message: String? = null,
        val isError: Boolean = false,
    )

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    fun export(uri: Uri) {
        _state.value = UiState(working = true)
        viewModelScope.launch {
            when (val result = backupManager.export(uri)) {
                is BackupResult.Success -> _state.value = UiState(
                    message = "Backup written: ${result.purchases} purchases and ${result.files} files.",
                )
                is BackupResult.Failure -> _state.value = UiState(
                    message = result.message,
                    isError = true,
                )
            }
        }
    }

    fun restore(uri: Uri) {
        _state.value = UiState(working = true)
        viewModelScope.launch {
            when (val result = backupManager.restore(uri)) {
                is BackupResult.Success -> _state.value = UiState(
                    message = "Restored ${result.purchases} purchases and ${result.files} files. " +
                        "Reminders have been rebuilt.",
                )
                is BackupResult.Failure -> _state.value = UiState(
                    message = result.message,
                    isError = true,
                )
            }
        }
    }

    fun dismissMessage() {
        _state.value = _state.value.copy(message = null)
    }

    fun exportCsv(uri: Uri) {
        _state.value = UiState(working = true)
        viewModelScope.launch {
            when (val result = exportManager.exportCsv(uri)) {
                is ExportResult.Success -> _state.value = UiState(message = result.message)
                is ExportResult.Failure -> _state.value = UiState(message = result.message, isError = true)
            }
        }
    }
}
