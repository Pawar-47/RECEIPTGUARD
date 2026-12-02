package com.receiptguard

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.material3.FabPosition
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.receiptguard.domain.model.ThemeMode
import com.receiptguard.domain.security.AppLockSession
import com.receiptguard.ui.components.AddPurchasePill
import com.receiptguard.ui.components.AppBottomBar
import com.receiptguard.ui.navigation.ReceiptGuardNavHost
import com.receiptguard.ui.navigation.Routes
import com.receiptguard.ui.screens.deadlines.DeadlineFilterRequest
import com.receiptguard.ui.screens.lock.AppLockScreen
import com.receiptguard.ui.theme.ReceiptGuardTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var appLockSession: AppLockSession
    @Inject lateinit var deadlineFilterRequest: DeadlineFilterRequest

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            // Leaving the app locks the vault again; coming back asks for the credential.
            LifecycleEventEffect(Lifecycle.Event.ON_STOP) { appLockSession.lock() }

            val viewModel: MainViewModel = hiltViewModel()
            val state by viewModel.state.collectAsStateWithLifecycle()
            val unlocked by appLockSession.unlocked.collectAsStateWithLifecycle()

            // With the lock off nothing ever waits for an unlock, so a save is never parked:
            // the session follows the setting instead of assuming the vault is locked.
            LaunchedEffect(state.ready, state.settings.appLockEnabled) {
                if (state.ready) appLockSession.setEnabled(state.settings.appLockEnabled)
            }

            val systemDark = isSystemInDarkTheme()
            val dark = when (state.settings.themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            ReceiptGuardTheme(darkTheme = dark) {
                if (state.ready) {
                    Box(Modifier.fillMaxSize()) {
                        // The shell stays composed under the lock, so a captured receipt, a
                        // filled-in form and a save in flight all survive the prompt.
                        ReceiptGuardShell(
                            startOnboarding = !state.settings.onboardingComplete,
                            onOpenDeadlines = deadlineFilterRequest::set,
                        )
                        if (state.settings.appLockEnabled && !unlocked) {
                            // Opaque and clickable: nothing underneath can be seen or tapped.
                            Surface(
                                onClick = {},
                                color = MaterialTheme.colorScheme.background,
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                AppLockScreen(
                                    onUnlocked = appLockSession::unlock,
                                    session = appLockSession,
                                )
                            }
                        }
                    }
                } else {
                    Surface(
                        color = MaterialTheme.colorScheme.background,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        Box(Modifier.fillMaxSize())
                    }
                }
            }
        }
    }
}

@Composable
private fun ReceiptGuardShell(
    startOnboarding: Boolean,
    onOpenDeadlines: (String?) -> Unit,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val isTopLevel = currentRoute in Routes.topLevel

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.systemBars,
        bottomBar = {
            if (isTopLevel) {
                AppBottomBar(currentRoute = currentRoute) { route ->
                    navController.navigate(route) {
                        popUpTo(Routes.HOME) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            }
        },
        floatingActionButton = {
            if (isTopLevel) {
                AddPurchasePill { navController.navigate(Routes.ADD_PURCHASE) }
            }
        },
        floatingActionButtonPosition = FabPosition.End,
    ) { innerPadding ->
        ReceiptGuardNavHost(
            navController = navController,
            startOnboarding = startOnboarding,
            onOpenDeadlines = onOpenDeadlines,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        )
    }
}
