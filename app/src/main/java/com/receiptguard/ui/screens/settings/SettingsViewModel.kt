package com.receiptguard.ui.screens.settings

import android.app.KeyguardManager
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.receiptguard.data.repository.DeadlineRepository
import com.receiptguard.data.repository.SettingsRepository
import com.receiptguard.domain.model.AppSettings
import com.receiptguard.domain.model.ThemeMode
import com.receiptguard.domain.security.AppLockSession
import com.receiptguard.notifications.AlarmScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val deadlineRepository: DeadlineRepository,
    private val alarmScheduler: AlarmScheduler,
    private val appLockSession: AppLockSession,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    /** Whether the device has a screen lock for the app lock to defer to. */
    data class AppLockState(
        val deviceSecure: Boolean = true,
        val error: String? = null,
    )

    val settings: StateFlow<AppSettings> = settingsRepository.settings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppSettings(),
    )

    private val _appLock = MutableStateFlow(AppLockState(deviceSecure = isDeviceSecure()))
    val appLock: StateFlow<AppLockState> = _appLock.asStateFlow()

    fun isDeviceSecure(): Boolean {
        val keyguard = context.getSystemService(KeyguardManager::class.java) ?: return false
        return keyguard.isDeviceSecure
    }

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

    /** "30 days before" and a custom number of days are the same setting. */
    fun addReminderOffset(days: Int) {
        if (days !in 0..365) return
        viewModelScope.launch {
            val current = settingsRepository.current()
            val next = (current.reminderOffsets + days).distinct()
            settingsRepository.update { it.copy(reminderOffsets = next.sortedDescending()) }
            deadlineRepository.rescheduleAll()
        }
    }

    fun setReminderTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            settingsRepository.update {
                it.copy(reminderHour = hour.coerceIn(0, 23), reminderMinute = minute.coerceIn(0, 59))
            }
            deadlineRepository.rescheduleAll()
        }
    }

    /**
     * The app lock defers to the device's own credential check, so it can only be turned on
     * when the device has one. Turning it on keeps this session open — the vault is locked
     * again when the app goes to the background, and on every launch.
     */
    fun setAppLock(enabled: Boolean) {
        if (enabled && !isDeviceSecure()) {
            _appLock.value = AppLockState(
                deviceSecure = false,
                error = "ReceiptGuard uses your device screen lock. Set a PIN, pattern or " +
                    "password in Android's own settings first, then turn this on.",
            )
            return
        }
        _appLock.value = AppLockState(deviceSecure = true)
        if (enabled) appLockSession.unlock() else appLockSession.lock()
        viewModelScope.launch { settingsRepository.update { it.copy(appLockEnabled = enabled) } }
    }

    fun dismissAppLockMessage() {
        _appLock.value = _appLock.value.copy(error = null)
    }

    fun canScheduleExactAlarms(): Boolean = alarmScheduler.canScheduleExact()

    fun rescheduleEverything() {
        viewModelScope.launch { deadlineRepository.rescheduleAll() }
    }
}
