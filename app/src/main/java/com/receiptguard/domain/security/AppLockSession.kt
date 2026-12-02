package com.receiptguard.domain.security

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Whether this run of the app has already been unlocked. Kept in memory on purpose: the
 * app is locked again whenever it goes to the background and on every new launch, so the
 * device's own credential check is what protects the vault, not this flag.
 */
@Singleton
class AppLockSession @Inject constructor() {

    private val _unlocked = MutableStateFlow(false)
    val unlocked: StateFlow<Boolean> = _unlocked.asStateFlow()

    fun unlock() {
        _unlocked.value = true
    }

    fun lock() {
        _unlocked.value = false
    }
}
