package com.receiptguard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.receiptguard.data.repository.SettingsRepository
import com.receiptguard.domain.model.AppSettings
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class MainViewModel @Inject constructor(
    settingsRepository: SettingsRepository,
) : ViewModel() {

    data class UiState(
        val ready: Boolean = false,
        val settings: AppSettings = AppSettings(),
    )

    val state: StateFlow<UiState> = settingsRepository.settings
        .map { UiState(ready = true, settings = it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = UiState(),
        )
}
