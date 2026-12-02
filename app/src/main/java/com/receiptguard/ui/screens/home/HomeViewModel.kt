package com.receiptguard.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.receiptguard.data.db.entity.ClaimEntity
import com.receiptguard.data.db.entity.DeadlineWithPurchase
import com.receiptguard.data.db.entity.PurchaseEntity
import com.receiptguard.data.repository.DeadlineRepository
import com.receiptguard.data.repository.ProtectionRepository
import com.receiptguard.data.repository.PurchaseRepository
import com.receiptguard.data.repository.SettingsRepository
import com.receiptguard.domain.model.DeadlineType
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalDate
import java.time.temporal.ChronoUnit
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

    companion object {
        /** How far ahead a deadline still counts as needing attention. */
        private const val ATTENTION_WINDOW_DAYS = 45L

        /** How many purchases the home screen shows at once. */
        private const val ATTENTION_CARDS = 4
    }

    /** One deadline of a purchase: a return window, a warranty, a repair and so on. */
    data class AttentionAlert(
        val deadlineId: Long,
        val type: DeadlineType,
        val dueDate: LocalDate,
        val daysLeft: Long,
    )

    /**
     * Everything that needs attention for *one purchase*. A return window and a warranty
     * belong together — they are two alerts for the same product, not two purchases — so
     * they share one card, and the soonest alert decides how the card reads.
     */
    data class AttentionItem(
        val purchaseId: Long,
        val title: String,
        val merchant: String,
        val amountMinor: Long,
        val currencyCode: String,
        val alerts: List<AttentionAlert>,
    ) {
        val nextAlert: AttentionAlert get() = alerts.first()
        val dueDate: LocalDate get() = nextAlert.dueDate
        val daysLeft: Long get() = nextAlert.daysLeft
    }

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
                val attention = buildAttention(deadlineList)
                Overview(
                    userName = settingsValue.userName,
                    currency = settingsValue.defaultCurrency,
                    purchaseCount = purchaseList.size,
                    protectedMinor = purchaseList
                        .filter { it.currencyCode == settingsValue.defaultCurrency }
                        .sumOf { it.totalAmountMinor },
                    mixedCurrencies = purchaseList.any { it.currencyCode != settingsValue.defaultCurrency },
                    returnCount = deadlineList.count { it.deadline.type == DeadlineType.RETURN },
                    attention = attention,
                    attentionCount = attention.size,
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

    /**
     * Groups the open deadlines by purchase. A purchase is shown when any of its deadlines is
     * close, and then every one of its deadlines is shown: a product three days from its return
     * deadline still says when its warranty ends, even if that is a year away.
     */
    private fun buildAttention(items: List<DeadlineWithPurchase>): List<AttentionItem> {
        val today = LocalDate.now(clock)

        val alertsByPurchase = items.mapNotNull { row ->
            val purchase = row.purchase ?: return@mapNotNull null
            purchase to AttentionAlert(
                deadlineId = row.deadline.id,
                type = row.deadline.type,
                dueDate = row.deadline.dueDate,
                daysLeft = ChronoUnit.DAYS.between(today, row.deadline.dueDate),
            )
        }.groupBy(
            keySelector = { (purchase, _) -> purchase.id },
            valueTransform = { (_, alert) -> alert },
        )

        // The purchase row itself is needed for the card's title and amount.
        val purchasesById = items.mapNotNull { it.purchase }.associateBy { it.id }

        return alertsByPurchase
            .filterValues { alerts -> alerts.any { it.daysLeft <= ATTENTION_WINDOW_DAYS } }
            .mapNotNull { (purchaseId, alerts) ->
                val purchase = purchasesById[purchaseId] ?: return@mapNotNull null
                AttentionItem(
                    purchaseId = purchaseId,
                    title = purchase.title,
                    merchant = purchase.merchantName,
                    amountMinor = purchase.totalAmountMinor,
                    currencyCode = purchase.currencyCode,
                    alerts = alerts.sortedBy { it.daysLeft },
                )
            }
            .sortedBy { it.daysLeft }
            .take(ATTENTION_CARDS)
    }
}
