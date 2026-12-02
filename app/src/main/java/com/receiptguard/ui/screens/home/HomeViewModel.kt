package com.receiptguard.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.receiptguard.data.db.entity.ClaimEntity
import com.receiptguard.data.db.entity.ClaimWithPurchase
import com.receiptguard.data.db.entity.PurchaseEntity
import com.receiptguard.data.repository.DeadlineRepository
import com.receiptguard.data.repository.ProtectionRepository
import com.receiptguard.data.repository.PurchaseRepository
import com.receiptguard.data.repository.SettingsRepository
import com.receiptguard.domain.model.DeadlineType
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class HomeViewModel @Inject constructor(
    purchaseRepository: PurchaseRepository,
    deadlineRepository: DeadlineRepository,
    protectionRepository: ProtectionRepository,
    settingsRepository: SettingsRepository,
    private val clock: Clock,
) : ViewModel() {

    data class AttentionItem(
        val deadlineId: Long,
        val purchaseId: Long,
        val title: String,
        val merchant: String,
        val amountMinor: Long,
        val currencyCode: String,
        val dueDate: LocalDate,
        val type: DeadlineType,
        val daysLeft: Long,
    )

    data class UiState(
        val loading: Boolean = true,
        val userName: String = "",
        val purchaseCount: Int = 0,
        val protectedMinor: Long = 0,
        val currency: String = "USD",
        val mixedCurrencies: Boolean = false,
        val warrantyCount: Int = 0,
        val returnCount: Int = 0,
        val openClaimCount: Int = 0,
        val attention: List<AttentionItem> = emptyList(),
        val attentionCount: Int = 0,
        val activeClaims: List<ClaimEntity> = emptyList(),
        val recent: List<PurchaseEntity> = emptyList(),
    ) {
        val isEmpty: Boolean get() = purchaseCount == 0
    }

    private val purchases = purchaseRepository.observePurchases()
    private val deadlines = deadlineRepository.observeActive()
    private val settings = settingsRepository.settings
    private val warrantyCount = protectionRepository.observeWarrantyCount()
    private val openClaims = protectionRepository.observeOpenClaims()
    private val recent = purchaseRepository.observeRecent(3)

    private data class Overview(
        val userName: String,
        val currency: String,
        val purchaseCount: Int,
        val protectedMinor: Long,
        val mixedCurrencies: Boolean,
        val returnCount: Int,
        val attention: List<AttentionItem>,
        val attentionCount: Int,
    )

    private data class Protection(
        val warrantyCount: Int,
        val openClaimCount: Int,
        val claims: List<ClaimEntity>,
        val recent: List<PurchaseEntity>,
    )

    val state: StateFlow<UiState> =
        combine(
            combine(settings, purchases, deadlines) { settingsValue, purchaseList, deadlineList ->
                Overview(
                    userName = settingsValue.userName,
                    currency = settingsValue.defaultCurrency,
                    purchaseCount = purchaseList.size,
                    protectedMinor = purchaseList
                        .filter { it.currencyCode == settingsValue.defaultCurrency }
                        .sumOf { it.totalAmountMinor },
                    mixedCurrencies = purchaseList.any { it.currencyCode != settingsValue.defaultCurrency },
                    returnCount = deadlineList.count { it.deadline.type == DeadlineType.RETURN },
                    attention = buildAttention(deadlineList),
                    attentionCount = deadlineList.count {
                        val days = java.time.temporal.ChronoUnit.DAYS.between(
                            LocalDate.now(clock),
                            it.deadline.dueDate,
                        )
                        days in 0..30
                    },
                )
            },
            combine(warrantyCount, openClaims, recent) { warranties, claims, recentPurchases ->
                Protection(
                    warrantyCount = warranties,
                    openClaimCount = claims.size,
                    claims = claims.take(2),
                    recent = recentPurchases,
                )
            },
        ) { overview, protection ->
            UiState(
                loading = false,
                userName = overview.userName,
                purchaseCount = overview.purchaseCount,
                protectedMinor = overview.protectedMinor,
                currency = overview.currency,
                mixedCurrencies = overview.mixedCurrencies,
                warrantyCount = protection.warrantyCount,
                returnCount = overview.returnCount,
                openClaimCount = protection.openClaimCount,
                attention = overview.attention,
                attentionCount = overview.attentionCount,
                activeClaims = protection.claims,
                recent = protection.recent,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UiState(),
        )

    private fun buildAttention(
        items: List<com.receiptguard.data.db.entity.DeadlineWithPurchase>,
    ): List<AttentionItem> {
        val today = LocalDate.now(clock)
        return items
            .mapNotNull { row ->
                val purchase = row.purchase ?: return@mapNotNull null
                AttentionItem(
                    deadlineId = row.deadline.id,
                    purchaseId = purchase.id,
                    title = purchase.title,
                    merchant = purchase.merchantName,
                    amountMinor = purchase.totalAmountMinor,
                    currencyCode = purchase.currencyCode,
                    dueDate = row.deadline.dueDate,
                    type = row.deadline.type,
                    daysLeft = java.time.temporal.ChronoUnit.DAYS.between(today, row.deadline.dueDate),
                )
            }
            .filter { it.daysLeft <= 45 }
            .sortedBy { it.daysLeft }
            .take(4)
    }
}
