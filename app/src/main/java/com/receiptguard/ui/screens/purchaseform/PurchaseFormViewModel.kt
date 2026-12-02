package com.receiptguard.ui.screens.purchaseform

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.receiptguard.core.util.Money
import com.receiptguard.data.db.dao.CategoryDao
import com.receiptguard.data.db.entity.CategoryEntity
import com.receiptguard.data.repository.DeadlineRepository
import com.receiptguard.data.repository.ProtectionRepository
import com.receiptguard.data.repository.PurchaseRepository
import com.receiptguard.data.repository.SettingsRepository
import com.receiptguard.domain.model.DeadlineType
import com.receiptguard.domain.model.WarrantyType
import com.receiptguard.domain.security.AppLockSession
import com.receiptguard.scanner.ReceiptFileStore
import com.receiptguard.scanner.ScanSession
import com.receiptguard.ui.navigation.Routes
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@HiltViewModel
class PurchaseFormViewModel @Inject constructor(
    private val purchaseRepository: PurchaseRepository,
    private val deadlineRepository: DeadlineRepository,
    private val protectionRepository: ProtectionRepository,
    private val categoryDao: CategoryDao,
    private val settingsRepository: SettingsRepository,
    private val scanSession: ScanSession,
    private val fileStore: ReceiptFileStore,
    private val appLockSession: AppLockSession,
    savedStateHandle: SavedStateHandle,
    private val clock: Clock,
) : ViewModel() {

    companion object {
        const val FREE_PURCHASE_LIMIT = 30
    }

    data class ItemRow(
        val key: Int,
        val name: String = "",
        val amountText: String = "",
    )

    data class UiState(
        val loading: Boolean = true,
        val isEditing: Boolean = false,
        val purchaseId: Long = 0,
        val title: String = "",
        val merchant: String = "",
        val purchaseDate: LocalDate = LocalDate.now(),
        val amountText: String = "",
        val currency: String = "USD",
        val categoryId: Long? = null,
        val serialNumber: String = "",
        val orderNumber: String = "",
        val notes: String = "",
        val returnDate: LocalDate? = null,
        val warrantyEndDate: LocalDate? = null,
        val items: List<ItemRow> = emptyList(),
        val ocrText: String = "",
        val categories: List<CategoryEntity> = emptyList(),
        /** A receipt already in the vault that this one looks like, if any. */
        val duplicateOfId: Long? = null,
        val duplicateTitle: String? = null,
        val error: String? = null,
        val savedId: Long? = null,
        val saving: Boolean = false,
        val showProUpsell: Boolean = false,
    )

    private val _state = MutableStateFlow(UiState(purchaseDate = LocalDate.now(clock)))
    val state: StateFlow<UiState> = _state.asStateFlow()

    private var nextItemKey = 1

    init {
        viewModelScope.launch {
            val settings = settingsRepository.current()
            val categories = categoryDao.getAll()
            val id = savedStateHandle.get<Long>(Routes.ARG_PURCHASE_ID) ?: 0L
            if (id > 0) {
                val draft = purchaseRepository.getDraft(id)
                _state.value = _state.value.copy(
                    loading = false,
                    isEditing = true,
                    purchaseId = id,
                    title = draft.title,
                    merchant = draft.merchantName,
                    purchaseDate = draft.purchaseDate,
                    amountText = formatAmountInput(draft.totalAmountMinor, draft.currencyCode),
                    currency = draft.currencyCode,
                    categoryId = draft.categoryId,
                    serialNumber = draft.serialNumber,
                    orderNumber = draft.orderNumber,
                    notes = draft.notes,
                    ocrText = draft.ocrText,
                    items = draft.items.map { item ->
                        nextItemKey += 1
                        ItemRow(
                            key = nextItemKey,
                            name = item.name,
                            amountText = formatAmountInput(item.totalMinor, draft.currencyCode),
                        )
                    },
                    categories = categories,
                )
            } else {
                val scan = scanSession.draft.value
                val scannedCurrency = scan.currencyCode.ifBlank { settings.defaultCurrency }
                _state.value = _state.value.copy(
                    loading = false,
                    currency = scannedCurrency,
                    categories = categories,
                    title = scan.title,
                    merchant = scan.merchant,
                    amountText = scan.totalText,
                    purchaseDate = parseDate(scan.dateText) ?: _state.value.purchaseDate,
                    serialNumber = scan.serialNumber,
                    orderNumber = scan.orderNumber,
                    returnDate = parseDate(scan.returnText),
                    warrantyEndDate = parseDate(scan.warrantyText),
                    items = scan.items.map { item ->
                        nextItemKey += 1
                        ItemRow(
                            key = nextItemKey,
                            name = item.name,
                            amountText = item.totalMinor
                                ?.let { minor -> formatAmountInput(minor, scannedCurrency) }
                                .orEmpty(),
                        )
                    },
                    ocrText = scan.ocrText,
                )
            }
        }
    }

    fun setTitle(value: String) = update { it.copy(title = value, error = null) }
    fun setMerchant(value: String) = update { it.copy(merchant = value) }
    fun setAmount(value: String) = update { it.copy(amountText = value, error = null) }
    fun setCurrency(value: String) = update { it.copy(currency = value) }
    fun setCategory(value: Long?) = update { it.copy(categoryId = value) }
    fun setSerial(value: String) = update { it.copy(serialNumber = value) }
    fun setOrderNumber(value: String) = update { it.copy(orderNumber = value) }
    fun setNotes(value: String) = update { it.copy(notes = value) }
    fun setPurchaseDate(value: LocalDate) = update { it.copy(purchaseDate = value) }
    fun setReturnDate(value: LocalDate?) = update { it.copy(returnDate = value) }
    fun setWarrantyEnd(value: LocalDate?) = update { it.copy(warrantyEndDate = value) }
    fun dismissProUpsell() = update { it.copy(showProUpsell = false) }

    fun addItem() {
        nextItemKey += 1
        update { it.copy(items = it.items + ItemRow(key = nextItemKey)) }
    }

    fun updateItem(key: Int, name: String, amountText: String) = update { current ->
        current.copy(
            items = current.items.map {
                if (it.key == key) it.copy(name = name, amountText = amountText) else it
            },
        )
    }

    fun removeItem(key: Int) = update { current ->
        current.copy(items = current.items.filterNot { it.key == key })
    }

    /** True once the user said to keep this one although it is already in the vault. */
    private var keepDuplicate = false

    /**
     * Saves once the vault is unlocked. The form stays composed under the lock screen, and a
     * press that arrives just as it locks is run when it unlocks, so a filled-in receipt that
     * was captured before the lock is never lost.
     */
    fun requestSave() {
        appLockSession.runWhenUnlocked { save() }
    }

    /** Saves a receipt that looks like one already in the vault, because the user said so. */
    fun saveDuplicateAnyway() {
        keepDuplicate = true
        update { it.copy(duplicateOfId = null, duplicateTitle = null) }
        requestSave()
    }

    /** Keeps the form as it is, so what made it look like a duplicate can be changed. */
    fun dismissDuplicate() {
        update { it.copy(duplicateOfId = null, duplicateTitle = null) }
    }

    fun save() {
        val current = _state.value
        if (current.saving || current.savedId != null) return
        if (current.title.isBlank()) {
            update { it.copy(error = "Give this purchase a name so you can find it later.") }
            return
        }
        val amountMinor = if (current.amountText.isBlank()) {
            0L
        } else {
            Money.parseToMinor(current.amountText, current.currency)
                ?: run {
                    update { it.copy(error = "That amount could not be read. Try something like 129.99.") }
                    return
                }
        }

        update { it.copy(error = null) }
        viewModelScope.launch {
            try {
                // A receipt saved twice stays one record. The shop, the day, the amount and the
                // printed reference are compared — never the file, and never the product names
                // alone — so a receipt read again is offered however it was photographed.
            if (!current.isEditing && !keepDuplicate) {
                val same = purchaseRepository.findSameReceipt(
                    merchantName = current.merchant,
                    orderNumber = current.orderNumber,
                    purchaseDate = current.purchaseDate,
                    totalMinor = amountMinor,
                )
                if (same != null && same.id != current.purchaseId) {
                    update {
                        it.copy(duplicateOfId = same.id, duplicateTitle = same.title, error = null)
                    }
                    return@launch
                }
            }

            update { it.copy(saving = true, error = null) }
            val settings = settingsRepository.current()
            if (!current.isEditing && !settings.proEntitled &&
                purchaseRepository.count() >= FREE_PURCHASE_LIMIT
            ) {
                update {
                    it.copy(
                        saving = false,
                        showProUpsell = true,
                        error = "The free plan holds $FREE_PURCHASE_LIMIT purchases. " +
                            "Everything you have already saved stays available.",
                    )
                }
                return@launch
            }

            val draft = PurchaseRepository.Draft(
                id = current.purchaseId,
                title = current.title,
                merchantName = current.merchant,
                purchaseDate = current.purchaseDate,
                totalAmountMinor = amountMinor,
                currencyCode = current.currency,
                categoryId = current.categoryId,
                serialNumber = current.serialNumber,
                orderNumber = current.orderNumber,
                notes = current.notes,
                ocrText = current.ocrText,
                items = current.items
                    .filter { it.name.isNotBlank() }
                    .map { item ->
                        PurchaseRepository.ItemDraft(
                            name = item.name,
                            totalMinor = Money.parseToMinor(item.amountText, current.currency) ?: 0L,
                            unitPriceMinor = Money.parseToMinor(item.amountText, current.currency) ?: 0L,
                        )
                    },
            )
            val id = purchaseRepository.save(draft)

            // Deadlines and warranties are only seeded for a brand-new purchase so editing
            // never multiplies them. Each product gets its own records, so changing one
            // product's date never moves another product's.
            if (!current.isEditing) {
                val savedItems = if (current.items.isEmpty()) {
                    emptyList()
                } else {
                    purchaseRepository.observeItems(id).first()
                }
                if (savedItems.isEmpty()) {
                    current.returnDate?.let { due ->
                        deadlineRepository.create(id, DeadlineType.RETURN, due, current.purchaseDate)
                    }
                    current.warrantyEndDate?.let { end ->
                        protectionRepository.addWarranty(
                            purchaseId = id,
                            type = WarrantyType.MANUFACTURER,
                            provider = current.merchant,
                            startDate = current.purchaseDate,
                            endDate = end,
                            partsCovered = true,
                            labourCovered = true,
                            terms = "",
                            serialNumber = current.serialNumber,
                            notes = "",
                        )
                        deadlineRepository.create(id, DeadlineType.WARRANTY, end, current.purchaseDate)
                    }
                } else {
                    savedItems.forEach { item ->
                        current.returnDate?.let { due ->
                            deadlineRepository.create(
                                purchaseId = id,
                                type = DeadlineType.RETURN,
                                dueDate = due,
                                startDate = current.purchaseDate,
                                purchaseItemId = item.id,
                            )
                        }
                        current.warrantyEndDate?.let { end ->
                            protectionRepository.addWarranty(
                                purchaseId = id,
                                type = WarrantyType.MANUFACTURER,
                                provider = current.merchant,
                                startDate = current.purchaseDate,
                                endDate = end,
                                partsCovered = true,
                                labourCovered = true,
                                terms = "",
                                serialNumber = current.serialNumber,
                                notes = "",
                                purchaseItemId = item.id,
                            )
                            deadlineRepository.create(
                                purchaseId = id,
                                type = DeadlineType.WARRANTY,
                                dueDate = end,
                                startDate = current.purchaseDate,
                                purchaseItemId = item.id,
                            )
                        }
                    }
                }
            }

            val scanned = scanSession.draft.value.files
            scanned.forEachIndexed { index, file ->
                purchaseRepository.addDocument(fileStore.toEntity(id, index, file))
            }
            if (scanned.isNotEmpty()) scanSession.clear()

            keepDuplicate = false
            update { it.copy(saving = false, savedId = id) }
            } catch (failure: Throwable) {
                // A save that fails says so instead of leaving the button doing nothing.
                update {
                    it.copy(
                        saving = false,
                        error = "This purchase could not be saved. Your receipt and what you " +
                            "typed are still here — try Save again.",
                    )
                }
            }
        }
    }

    private fun update(transform: (UiState) -> UiState) {
        _state.value = transform(_state.value)
    }

    private fun parseDate(text: String): LocalDate? =
        if (text.isBlank()) null else runCatching { LocalDate.parse(text) }.getOrNull()

    private fun formatAmountInput(amountMinor: Long, currencyCode: String): String {
        val digits = Money.fractionDigits(currencyCode)
        if (digits == 0) return amountMinor.toString()
        val scale = generateSequence(1L) { it * 10 }.elementAt(digits)
        val whole = amountMinor / scale
        val fraction = (amountMinor % scale).toString().padStart(digits, '0')
        return "$whole.$fraction"
    }
}
