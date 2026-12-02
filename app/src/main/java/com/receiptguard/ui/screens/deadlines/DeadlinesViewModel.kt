package com.receiptguard.ui.screens.deadlines

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.receiptguard.data.db.entity.DeadlineEntity
import com.receiptguard.data.db.entity.PurchaseEntity
import com.receiptguard.data.repository.DeadlineRepository
import com.receiptguard.data.repository.PurchaseRepository
import com.receiptguard.domain.model.DeadlineType
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class DeadlinesViewModel @Inject constructor(
    private val deadlineRepository: DeadlineRepository,
    purchaseRepository: PurchaseRepository,
    filterRequest: DeadlineFilterRequest,
    private val clock: Clock,
) : ViewModel() {

    enum class Filter(val label: String) {
        All("All"),
        Returns("Returns"),
        Warranties("Warranties"),
        Repairs("Repairs"),
        Subscriptions("Subscriptions"),
        Custom("Custom"),
    }

    data class Item(
        val deadline: DeadlineEntity,
        val purchaseId: Long,
        val title: String,
        val merchant: String,
        val days: Long,
    )

    data class Group(val label: String, val items: List<Item>, val overdue: Boolean)

    data class UiState(
        val loading: Boolean = true,
        val filter: Filter = Filter.All,
        val groups: List<Group> = emptyList(),
        val activeCount: Int = 0,
        val purchases: List<PurchaseEntity> = emptyList(),
        val sheetOpen: Boolean = false,
    )

    private val filter = MutableStateFlow(
        // Home opens this screen on the list its tile named; a plain visit shows all of them.
        filterRequest.take()?.let { requested ->
            Filter.entries.firstOrNull { it.name.equals(requested, ignoreCase = true) }
        } ?: Filter.All,
    )
    private val sheetOpen = MutableStateFlow(false)

    private val data = combine(
        deadlineRepository.observeActive(),
        purchaseRepository.observePurchasesWithItems(),
    ) { deadlines, receipts ->
        val itemsById = receipts.flatMap { it.items }.associateBy { it.id }
        deadlines to itemsById
    }

    val state: StateFlow<UiState> = combine(
        data,
        filter,
        sheetOpen,
    ) { (deadlines, itemsById), activeFilter, isSheetOpen ->
        val today = LocalDate.now(clock)
        val items = deadlines
            .mapNotNull { row ->
                val purchase = row.purchase ?: return@mapNotNull null
                // A deadline on one product is named after it, never after a sibling product.
                val productName = row.deadline.purchaseItemId
                    ?.let { itemsById[it]?.name }
                    ?.takeIf { it.isNotBlank() }
                Item(
                    deadline = row.deadline,
                    purchaseId = purchase.id,
                    title = productName ?: purchase.title,
                    merchant = purchase.merchantName,
                    days = ChronoUnit.DAYS.between(today, row.deadline.dueDate),
                )
            }
            .filter { item -> matches(item.deadline.type, activeFilter) }

        UiState(
            loading = false,
            filter = activeFilter,
            groups = bucket(items),
            activeCount = deadlines.size,
            purchases = receipts.map { it.purchase },
            sheetOpen = isSheetOpen,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UiState(),
    )

    fun setFilter(value: Filter) {
        filter.value = value
    }

    fun openSheet() {
        sheetOpen.value = true
    }

    fun closeSheet() {
        sheetOpen.value = false
    }

    fun markHandled(deadlineId: Long) {
        viewModelScope.launch { deadlineRepository.markHandled(deadlineId) }
    }

    fun createDeadline(purchaseId: Long, type: DeadlineType, dueDate: LocalDate, notes: String) {
        if (purchaseId <= 0L) return
        viewModelScope.launch {
            deadlineRepository.create(purchaseId, type, dueDate, LocalDate.now(clock), notes)
            sheetOpen.value = false
        }
    }

    private fun matches(type: DeadlineType, filter: Filter): Boolean = when (filter) {
        Filter.All -> true
        Filter.Returns -> type == DeadlineType.RETURN
        Filter.Warranties -> type == DeadlineType.WARRANTY || type == DeadlineType.EXTENDED_WARRANTY
        Filter.Repairs -> type == DeadlineType.REPAIR || type == DeadlineType.MAINTENANCE
        Filter.Subscriptions -> type == DeadlineType.SUBSCRIPTION_RENEWAL
        Filter.Custom -> type == DeadlineType.CUSTOM || type == DeadlineType.REPLACEMENT
    }

    private fun bucket(items: List<Item>): List<Group> {
        val overdue = items.filter { it.days < 0 }.sortedBy { it.days }
        val today = items.filter { it.days == 0L }
        val week = items.filter { it.days in 1..7 }.sortedBy { it.days }
        val month = items.filter { it.days in 8..30 }.sortedBy { it.days }
        val later = items.filter { it.days > 30 }.sortedBy { it.days }
        return buildList {
            if (overdue.isNotEmpty()) add(Group("Overdue", overdue, overdue = true))
            if (today.isNotEmpty()) add(Group("Today", today, overdue = false))
            if (week.isNotEmpty()) add(Group("Next 7 days", week, overdue = false))
            if (month.isNotEmpty()) add(Group("Next 30 days", month, overdue = false))
            if (later.isNotEmpty()) add(Group("Later", later, overdue = false))
        }
    }
}
