package com.receiptguard.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.receiptguard.ui.screens.addpurchase.AddPurchaseScreen
import com.receiptguard.ui.screens.backup.BackupScreen
import com.receiptguard.ui.screens.claimdetails.ClaimDetailsScreen
import com.receiptguard.ui.screens.claims.ClaimsScreen
import com.receiptguard.ui.screens.deadlines.DeadlinesScreen
import com.receiptguard.ui.screens.home.HomeScreen
import com.receiptguard.ui.screens.ocr.OcrReviewScreen
import com.receiptguard.ui.screens.onboarding.OnboardingScreen
import com.receiptguard.ui.screens.pro.ProScreen
import com.receiptguard.ui.screens.purchasedetails.PurchaseDetailsScreen
import com.receiptguard.ui.screens.purchaseform.PurchaseFormScreen
import com.receiptguard.ui.screens.purchases.PurchasesScreen
import com.receiptguard.ui.screens.scanner.ScannerScreen
import com.receiptguard.ui.screens.search.SearchScreen
import com.receiptguard.ui.screens.settings.SettingsScreen
import com.receiptguard.ui.screens.warranty.WarrantyDetailsScreen

@Composable
fun ReceiptGuardNavHost(
    navController: NavHostController,
    startOnboarding: Boolean,
    modifier: Modifier = Modifier,
) {
    val openPurchase: (Long) -> Unit = { id -> navController.navigate(Routes.purchase(id)) }
    val openSettings: () -> Unit = { navController.navigate(Routes.SETTINGS) }
    val openAddFlow: () -> Unit = { navController.navigate(Routes.ADD_PURCHASE) }

    NavHost(
        navController = navController,
        startDestination = if (startOnboarding) Routes.ONBOARDING else Routes.HOME,
        modifier = modifier,
    ) {
        composable(Routes.ONBOARDING) {
            OnboardingScreen(
                onFinish = {
                    navController.navigate(Routes.HOME) {
                        popUpTo(Routes.ONBOARDING) { inclusive = true }
                    }
                },
            )
        }

        composable(Routes.HOME) {
            HomeScreen(
                onAddPurchase = openAddFlow,
                onOpenPurchase = openPurchase,
                onOpenDeadlines = { navController.navigate(Routes.DEADLINES) },
                onOpenClaims = { navController.navigate(Routes.CLAIMS) },
                onOpenSettings = openSettings,
                onOpenPro = { navController.navigate(Routes.PRO) },
            )
        }

        composable(Routes.PURCHASES) {
            PurchasesScreen(
                onOpenPurchase = openPurchase,
                onAddPurchase = openAddFlow,
                onOpenSettings = openSettings,
            )
        }

        composable(Routes.DEADLINES) {
            DeadlinesScreen(
                onOpenPurchase = openPurchase,
                onOpenSettings = openSettings,
            )
        }

        composable(Routes.CLAIMS) {
            ClaimsScreen(
                onOpenClaim = { id -> navController.navigate(Routes.claim(id)) },
                onAddPurchase = openAddFlow,
            )
        }

        composable(Routes.SEARCH) {
            SearchScreen(onOpenPurchase = openPurchase)
        }

        composable(Routes.ADD_PURCHASE) {
            AddPurchaseScreen(
                onBack = { navController.popBackStack() },
                onScanReceipt = { navController.navigate(Routes.SCANNER) },
                onImportGallery = { navController.navigate(Routes.SCANNER) },
                onImportPdf = { navController.navigate(Routes.SCANNER) },
                onManualEntry = {
                    navController.navigate(Routes.editPurchase(0L)) {
                        popUpTo(Routes.ADD_PURCHASE) { inclusive = true }
                    }
                },
            )
        }

        composable(Routes.SCANNER) {
            ScannerScreen(
                onBack = { navController.popBackStack() },
                onReady = {
                    navController.navigate(Routes.OCR_REVIEW) {
                        popUpTo(Routes.SCANNER) { inclusive = true }
                    }
                },
                onManualEntry = {
                    navController.navigate(Routes.editPurchase(0L)) {
                        popUpTo(Routes.ADD_PURCHASE) { inclusive = true }
                    }
                },
            )
        }

        composable(Routes.OCR_REVIEW) {
            OcrReviewScreen(
                onBack = { navController.popBackStack() },
                onContinue = {
                    navController.navigate(Routes.editPurchase(0L)) {
                        popUpTo(Routes.ADD_PURCHASE) { inclusive = true }
                    }
                },
                onManualEntry = {
                    navController.navigate(Routes.editPurchase(0L)) {
                        popUpTo(Routes.ADD_PURCHASE) { inclusive = true }
                    }
                },
            )
        }

        composable(
            route = Routes.EDIT_PURCHASE,
            arguments = listOf(navArgument(Routes.ARG_PURCHASE_ID) { type = NavType.LongType }),
        ) {
            PurchaseFormScreen(
                onBack = { navController.popBackStack() },
                onSaved = { id ->
                    navController.navigate(Routes.purchase(id)) {
                        popUpTo(Routes.HOME)
                    }
                },
                onUpgrade = { navController.navigate(Routes.PRO) },
            )
        }

        composable(
            route = Routes.PURCHASE_DETAILS,
            arguments = listOf(navArgument(Routes.ARG_PURCHASE_ID) { type = NavType.LongType }),
        ) {
            PurchaseDetailsScreen(
                onBack = { navController.popBackStack() },
                onEdit = { id -> navController.navigate(Routes.editPurchase(id)) },
                onOpenClaim = { id -> navController.navigate(Routes.claim(id)) },
                onStartClaim = {
                    navController.navigate(Routes.CLAIMS) {
                        popUpTo(Routes.HOME)
                    }
                },
                onOpenWarranty = { id -> navController.navigate(Routes.warranty(id)) },
                onAddReceipt = { navController.navigate(Routes.SCANNER) },
            )
        }

        composable(
            route = Routes.CLAIM_DETAILS,
            arguments = listOf(navArgument(Routes.ARG_CLAIM_ID) { type = NavType.LongType }),
        ) {
            ClaimDetailsScreen(onBack = { navController.popBackStack() })
        }

        composable(
            route = Routes.WARRANTY_DETAILS,
            arguments = listOf(navArgument(Routes.ARG_WARRANTY_ID) { type = NavType.LongType }),
        ) {
            WarrantyDetailsScreen(onBack = { navController.popBackStack() })
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(
                onBack = { navController.popBackStack() },
                onOpenBackup = { navController.navigate(Routes.BACKUP) },
                onOpenPro = { navController.navigate(Routes.PRO) },
            )
        }

        composable(Routes.BACKUP) {
            BackupScreen(onBack = { navController.popBackStack() })
        }

        composable(Routes.PRO) {
            ProScreen(onBack = { navController.popBackStack() })
        }
    }
}
