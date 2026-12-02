package com.receiptguard.ui.screens.purchases

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.receiptguard.data.db.entity.CategoryEntity
import com.receiptguard.data.db.model.PurchaseSummary
import com.receiptguard.data.db.dao.CategoryDao
import com.receiptguard.data.repository.PurchaseRepository
import com.receiptguard.data.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class PurchasesViewModel @Inject constructor(
    private val purchaseRepository: PurchaseRepository,
    categoryDao: CategoryDao,
    settingsRepository: SettingsRepository,
    private val clock: Clock,
) : ViewModel() {

    enum class Sort { Newest, HighestValue, ExpiringSoon }

    data class Filters(
        val query: String = "",
        val categoryId: Long? = null,
        val sort: Sort = Sort.Newest,
    )

    data class UiState(
        val loading: Boolean = true,
        val filters: Filters = Filters(),
        val rows: List<PurchaseSummary> = emptyList(),
        val total: Int = 0,
        val categories: List<CategoryEntity> = emptyList(),
        val currency: String = "USD",
    )

    private val filters = MutableStateFlow(Filters())

    private val data = combine(
        purchaseRepository.observeSummaries(),
        categoryDao.observeAll(),
        settingsRepository.settings,
    ) { summaries, categories, settings ->
        Triple(summaries, categories, settings.defaultCurrency)
    }

    val state: StateFlow<UiState> = combine(data, filters) { (summaries, categories, currency), activeFilters ->
        UiState(
            loading = false,
            filters = activeFilters,
            rows = applyFilters(summaries, activeFilters),
            total = summaries.size,
            categories = categories,
            currency = currency,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UiState(),
    )

    fun setQuery(value: String) {
        filters.value = filters.value.copy(query = value)
    }

    fun setCategory(id: Long?) {
        filters.value = filters.value.copy(categoryId = id)
    }

    fun setSort(sort: Sort) {
        filters.value = filters.value.copy(sort = sort)
    }

    private fun applyFilters(rows: List<PurchaseSummary>, filters: Filters): List<PurchaseSummary> {
        val query = filters.query.trim().lowercase()
        val filtered = rows.filter { row ->
            val matchesCategory = filters.categoryId == null || row.purchase.categoryId == filters.categoryId
            val matchesQuery = query.isEmpty() || listOf(
                row.purchase.title,
                row.purchase.merchantName,
                row.purchase.notes,
                row.purchase.serialNumber,
                row.purchase.orderNumber,
                row.purchase.ocrText,
                row.purchase.itemsText,
            ).any { it.lowercase().contains(query) }
            matchesCategory && matchesQuery
        }
        return when (filters.sort) {
            Sort.Newest -> filtered.sortedByDescending { it.purchase.purchaseDate }
            Sort.HighestValue -> filtered.sortedByDescending { it.purchase.totalAmountMinor }
            Sort.ExpiringSoon -> {
                val today = LocalDate.now(clock)
                filtered.sortedWith(
                    compareBy<PurchaseSummary> { row ->
                        val due = row.nextReturnDue
                        if (due == null || due.isBefore(today)) Long.MAX_VALUE else due.toEpochDay()
                    }.thenByDescending { it.purchase.purchaseDate },
                )
            }
        }
    }
}
