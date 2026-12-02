package com.receiptguard.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.receiptguard.data.db.entity.ClaimEntity
import com.receiptguard.data.db.entity.DeadlineEntity
import com.receiptguard.data.db.entity.DeadlineWithPurchase
import com.receiptguard.data.db.entity.PurchaseEntity
import com.receiptguard.data.db.entity.PurchaseItemEntity
import com.receiptguard.data.db.entity.WarrantyEntity
import com.receiptguard.data.repository.DeadlineRepository
import com.receiptguard.data.repository.ProtectionRepository
import com.receiptguard.data.repository.PurchaseRepository
import com.receiptguard.data.repository.SettingsRepository
import com.receiptguard.domain.model.DeadlineStatus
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
        val id: Long,
        val name: String,
        val quantity: Double,
        val totalMinor: Long,
    )

    /**
     * One product's own deadlines. Two products bought on one receipt carry separate rows, so
     * an expired return window on one never greys the warranty of another.
     */
    data class ProductDeadline(
        val name: String,
        val returnDate: LocalDate?,
        val returnDays: Long?,
        val warrantyDate: LocalDate?,
        val warrantyDays: Long?,
    )

    /** A receipt that needs attention: its store, its products, and their own deadlines. */
    data class AttentionItem(
        val purchaseId: Long,
        val merchant: String,
        val title: String,
        val purchaseDate: LocalDate,
        val reference: String,
        val currencyCode: String,
        val products: List<ProductDeadline>,
    ) {
        /** The soonest deadline on the receipt, for ordering the cards. */
        val daysLeft: Long
            get() = products.flatMap { row ->
                listOfNotNull(row.returnDays, row.warrantyDays)
            }.minOrNull() ?: Long.MAX_VALUE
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
    // of it, so four products on one receipt are still one purchase in every count.
    private val purchases = purchaseRepository.observePurchasesWithItems()
    private val deadlines = deadlineRepository.observeActive()
    private val warranties = protectionRepository.observeAllWarranties()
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
            combine(settings, purchases, deadlines, warranties) {
                    settingsValue, receipts, deadlineList, warrantyList ->
                val productsByPurchase = receipts.associate { receipt ->
                    receipt.purchase.id to productsOf(receipt.items)
                }
                val attention = buildAttention(
                    deadlineList,
                    warrantyList,
                    productsByPurchase,
                )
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
     * Groups everything that needs attention by receipt. A receipt is shown when one of its
     * products has a deadline close, and then every product is listed, each with its own return
     * window and its own warranty, so three products never collapse into one shared countdown.
     */
    private fun buildAttention(
        items: List<DeadlineWithPurchase>,
        warranties: List<com.receiptguard.data.db.entity.WarrantyWithPurchase>,
        productsByPurchase: Map<Long, List<ProductLine>>,
    ): List<AttentionItem> {
        val today = LocalDate.now(clock)
        val deadlinesByPurchase = items.groupBy { it.deadline.purchaseId }
        val warrantiesByPurchase = warranties.groupBy { it.warranty.purchaseId }
        val purchasesById = (items.mapNotNull { it.purchase } +
            warranties.mapNotNull { it.purchase }).distinctBy { it.id }.associateBy { it.id }

        return (deadlinesByPurchase.keys + warrantiesByPurchase.keys)
            .distinct()
            .mapNotNull { purchaseId ->
                val purchase = purchasesById[purchaseId] ?: return@mapNotNull null
                val rows = productRows(
                    purchase = purchase,
                    products = productsByPurchase[purchaseId].orEmpty(),
                    deadlines = deadlinesByPurchase[purchaseId].orEmpty().map { it.deadline },
                    warranties = warrantiesByPurchase[purchaseId].orEmpty().map { it.warranty },
                    today = today,
                )
                if (rows.none { row ->
                        listOfNotNull(row.returnDays, row.warrantyDays)
                            .any { it <= ATTENTION_WINDOW_DAYS }
                    }
                ) {
                    return@mapNotNull null
                }
                AttentionItem(
                    purchaseId = purchaseId,
                    merchant = purchase.merchantName,
                    title = purchase.title,
                    purchaseDate = purchase.purchaseDate,
                    reference = purchase.orderNumber,
                    currencyCode = purchase.currencyCode,
                    products = rows,
                )
            }
            .sortedBy { it.daysLeft }
            .take(ATTENTION_CARDS)
    }

    /**
     * One row per product, each from that product's own records. A receipt saved before products
     * carried their own deadlines keeps its single pair on its first row rather than vanishing.
     */
    private fun productRows(
        purchase: PurchaseEntity,
        products: List<ProductLine>,
        deadlines: List<DeadlineEntity>,
        warranties: List<WarrantyEntity>,
        today: LocalDate,
    ): List<ProductDeadline> {
        fun daysUntil(date: LocalDate?): Long? =
            date?.let { ChronoUnit.DAYS.between(today, it) }

        fun rowFor(name: String, itemId: Long?): ProductDeadline {
            val returnDeadline = deadlines.firstOrNull {
                it.purchaseItemId == itemId && it.type == DeadlineType.RETURN &&
                    it.status == DeadlineStatus.ACTIVE
            }
            val warrantyDeadline = deadlines.firstOrNull {
                it.purchaseItemId == itemId &&
                    (it.type == DeadlineType.WARRANTY || it.type == DeadlineType.EXTENDED_WARRANTY) &&
                    it.status == DeadlineStatus.ACTIVE
            }
            val warranty = warranties
                .filter { it.purchaseItemId == itemId }
                .maxByOrNull { it.endDate ?: LocalDate.MIN }
            val warrantyDate = warrantyDeadline?.dueDate ?: warranty?.endDate
            return ProductDeadline(
                name = name,
                returnDate = returnDeadline?.dueDate,
                returnDays = daysUntil(returnDeadline?.dueDate),
                warrantyDate = warrantyDate,
                warrantyDays = daysUntil(warrantyDate),
            )
        }

        if (products.isEmpty()) return listOf(rowFor(purchase.title, null))

        val rows = products.map { product -> rowFor(product.name, product.id) }
        if (rows.none { it.returnDate != null || it.warrantyDate != null }) {
            // Only the receipt's own records exist: show them on its first product.
            val receiptRow = rowFor(products.first().name, null)
            return listOf(receiptRow) + rows.drop(1)
        }
        return rows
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
                    id = item.id,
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
