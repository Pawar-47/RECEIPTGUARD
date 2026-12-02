package com.receiptguard.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.receiptguard.data.db.entity.ClaimEntity
import com.receiptguard.data.db.entity.DeadlineWithPurchase
import com.receiptguard.data.db.entity.PurchaseEntity
import com.receiptguard.data.db.entity.PurchaseItemEntity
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

    /** One product of a receipt, with the price printed for it. */
    data class ProductLine(
        val name: String,
        val quantity: Double,
        val totalMinor: Long,
    )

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
        val purchaseDate: LocalDate,
        val reference: String,
        val amountMinor: Long,
        val currencyCode: String,
        /** Every product bought on the receipt, so a three-product receipt stays one entry. */
        val products: List<ProductLine>,
        val alerts: List<AttentionAlert>,
    ) {
        val nextAlert: AttentionAlert get() = alerts.first()
        val dueDate: LocalDate get() = nextAlert.dueDate
        val daysLeft: Long get() = nextAlert.daysLeft
    }

    /** A receipt in the recent list: the purchase itself and the products it carries. */
    data class RecentPurchase(
        val purchase: PurchaseEntity,
        val products: List<ProductLine>,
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
        val recent: List<RecentPurchase> = emptyList(),
    ) {
        val isEmpty: Boolean get() = purchaseCount == 0
    }

    // A receipt is one row whatever it contains: its products are read with it, never instead
    // of it, so three products on one receipt are still one purchase in every count.
    private val purchases = purchaseRepository.observePurchasesWithItems()
    private val deadlines = deadlineRepository.observeActive()
    private val settings = settingsRepository.settings
    private val warrantyCount = protectionRepository.observeWarrantyCount()
    private val openClaims = protectionRepository.observeOpenClaims()
    private val recent = purchaseRepository.observeRecentWithItems(3)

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
        val recent: List<RecentPurchase>,
    )

    val state: StateFlow<UiState> =
        combine(
            combine(settings, purchases, deadlines) { settingsValue, receipts, deadlineList ->
                val productsByPurchase = receipts.associate { receipt ->
                    receipt.purchase.id to productsOf(receipt.items)
                }
                val attention = buildAttention(deadlineList, productsByPurchase)
                Overview(
                    userName = settingsValue.userName,
                    currency = settingsValue.defaultCurrency,
                    purchaseCount = receipts.size,
                    protectedMinor = receipts
                        .filter { it.purchase.currencyCode == settingsValue.defaultCurrency }
                        .sumOf { it.purchase.totalAmountMinor },
                    mixedCurrencies = receipts.any {
                        it.purchase.currencyCode != settingsValue.defaultCurrency
                    },
                    returnCount = deadlineList.count { it.deadline.type == DeadlineType.RETURN },
                    attention = attention,
                    attentionCount = attention.size,
                )
            },
            combine(warrantyCount, openClaims, recent) { warranties, claims, recentReceipts ->
                Protection(
                    warrantyCount = warranties,
                    openClaimCount = claims.size,
                    claims = claims.take(2),
                    recent = recentReceipts.map { receipt ->
                        RecentPurchase(receipt.purchase, productsOf(receipt.items))
                    },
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
    private fun buildAttention(
        items: List<DeadlineWithPurchase>,
        productsByPurchase: Map<Long, List<ProductLine>>,
    ): List<AttentionItem> {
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

        // The purchase row itself is needed for the card's title, total and reference.
        val purchasesById = items.mapNotNull { it.purchase }.associateBy { it.id }

        return alertsByPurchase
            .filterValues { alerts -> alerts.any { it.daysLeft <= ATTENTION_WINDOW_DAYS } }
            .mapNotNull { (purchaseId, alerts) ->
                val purchase = purchasesById[purchaseId] ?: return@mapNotNull null
                AttentionItem(
                    purchaseId = purchaseId,
                    title = purchase.title,
                    merchant = purchase.merchantName,
                    purchaseDate = purchase.purchaseDate,
                    reference = purchase.orderNumber,
                    amountMinor = purchase.totalAmountMinor,
                    currencyCode = purchase.currencyCode,
                    products = productsByPurchase[purchaseId].orEmpty(),
                    alerts = alerts.sortedBy { it.daysLeft },
                )
            }
            .sortedBy { it.daysLeft }
            .take(ATTENTION_CARDS)
    }

    /**
     * The products of one receipt, in the order they were read. A line that carries only a unit
     * price is multiplied out, so every product shows what it cost without changing the total.
     */
    private fun productsOf(items: List<PurchaseItemEntity>): List<ProductLine> =
        items.filter { it.name.isNotBlank() }
            .sortedBy { it.position }
            .map { item ->
                ProductLine(
                    name = item.name.trim(),
                    quantity = item.quantity,
                    totalMinor = if (item.totalMinor != 0L) {
                        item.totalMinor
                    } else {
                        (item.unitPriceMinor * item.quantity).toLong()
                    },
                )
            }
}
