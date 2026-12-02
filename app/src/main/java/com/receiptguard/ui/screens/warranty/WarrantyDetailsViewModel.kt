package com.receiptguard.ui.screens.warranty

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.receiptguard.data.db.entity.PurchaseEntity
import com.receiptguard.data.db.entity.WarrantyEntity
import com.receiptguard.data.repository.ProtectionRepository
import com.receiptguard.data.repository.PurchaseRepository
import com.receiptguard.domain.model.DeadlineType
import com.receiptguard.ui.navigation.Routes
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class WarrantyDetailsViewModel @Inject constructor(
    private val protectionRepository: ProtectionRepository,
    private val purchaseRepository: PurchaseRepository,
    private val deadlineRepository: com.receiptguard.data.repository.DeadlineRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val warrantyId: Long = savedStateHandle.get<Long>(Routes.ARG_WARRANTY_ID) ?: 0L

    data class UiState(
        val loading: Boolean = true,
        val warranty: WarrantyEntity? = null,
        val purchase: PurchaseEntity? = null,
    )

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val warranty = protectionRepository.getWarranty(warrantyId)
            val purchase = warranty?.let { purchaseRepository.getPurchase(it.purchaseId) }
            _state.value = UiState(loading = false, warranty = warranty, purchase = purchase)
        }
    }

    /**
     * Moves this coverage's end date. The deadline that records it follows, and no other
     * product's coverage or deadline moves with it.
     */
    fun setEndDate(date: LocalDate?) {
        val warranty = _state.value.warranty ?: return
        viewModelScope.launch {
            val updated = warranty.copy(endDate = date)
            protectionRepository.updateWarranty(updated)
            val deadline = deadlineRepository.forPurchase(warranty.purchaseId).firstOrNull { row ->
                row.type == DeadlineType.WARRANTY &&
                    row.purchaseItemId == warranty.purchaseItemId
            }
            val newDate = date
            when {
                newDate == null && deadline != null -> deadlineRepository.delete(deadline)
                newDate == null -> Unit
                deadline == null -> deadlineRepository.create(
                    purchaseId = warranty.purchaseId,
                    type = DeadlineType.WARRANTY,
                    dueDate = newDate,
                    startDate = warranty.startDate,
                    purchaseItemId = warranty.purchaseItemId,
                )
                else -> deadlineRepository.update(deadline.copy(dueDate = newDate))
            }
            _state.value = _state.value.copy(warranty = updated)
        }
    }
}
