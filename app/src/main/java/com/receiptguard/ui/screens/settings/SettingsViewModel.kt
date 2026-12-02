package com.receiptguard.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.receiptguard.data.repository.DeadlineRepository
import com.receiptguard.data.repository.SettingsRepository
import com.receiptguard.domain.model.AppSettings
import com.receiptguard.domain.model.ThemeMode
import com.receiptguard.notifications.AlarmScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val deadlineRepository: DeadlineRepository,
    private val alarmScheduler: AlarmScheduler,
) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsRepository.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppSettings(),
    )

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.update { it.copy(themeMode = mode) } }
    }

    fun setUserName(name: String) {
        viewModelScope.launch { settingsRepository.update { it.copy(userName = name.trim()) } }
    }

    fun setCurrency(code: String) {
        viewModelScope.launch { settingsRepository.update { it.copy(defaultCurrency = code) } }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.update { it.copy(notificationsEnabled = enabled) }
            deadlineRepository.rescheduleAll()
        }
    }

    fun setReminderOffsets(offsets: List<Int>) {
        viewModelScope.launch {
            settingsRepository.update { it.copy(reminderOffsets = offsets.sortedDescending()) }
            deadlineRepository.rescheduleAll()
        }
    }

    fun setReminderHour(hour: Int) {
        viewModelScope.launch {
            settingsRepository.update { it.copy(reminderHour = hour.coerceIn(0, 23)) }
            deadlineRepository.rescheduleAll()
        }
    }

    fun setAppLock(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.update { it.copy(appLockEnabled = enabled) } }
    }

    fun canScheduleExactAlarms(): Boolean = alarmScheduler.canScheduleExact()

    fun rescheduleEverything() {
        viewModelScope.launch { deadlineRepository.rescheduleAll() }
    }
}
