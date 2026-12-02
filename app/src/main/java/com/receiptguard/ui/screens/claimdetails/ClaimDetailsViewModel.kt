package com.receiptguard.ui.screens.claimdetails

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.receiptguard.data.db.entity.ActivityEventEntity
import com.receiptguard.data.db.entity.ClaimEntity
import com.receiptguard.data.db.entity.PurchaseEntity
import com.receiptguard.data.db.entity.RepairRecordEntity
import com.receiptguard.data.repository.ProtectionRepository
import com.receiptguard.data.repository.PurchaseRepository
import com.receiptguard.domain.model.ClaimStatus
import com.receiptguard.domain.model.RepairStatus
import com.receiptguard.ui.navigation.Routes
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
class ClaimDetailsViewModel @Inject constructor(
    private val protectionRepository: ProtectionRepository,
    purchaseRepository: PurchaseRepository,
    savedStateHandle: SavedStateHandle,
    private val clock: Clock,
) : ViewModel() {

    private val claimId: Long = savedStateHandle.get<Long>(Routes.ARG_CLAIM_ID) ?: 0L

    data class UiState(
        val loading: Boolean = true,
        val claim: ClaimEntity? = null,
        val purchase: PurchaseEntity? = null,
        val repairs: List<RepairRecordEntity> = emptyList(),
        val activity: List<ActivityEventEntity> = emptyList(),
        val addingRepair: Boolean = false,
    )

    private val addingRepair = MutableStateFlow(false)

    private val data = combine(
        protectionRepository.observeClaim(claimId),
        protectionRepository.observeRepairsForClaim(claimId),
        protectionRepository.observeActivityForClaim(claimId),
    ) { claim, repairs, activity -> Triple(claim, repairs, activity) }

    val state: StateFlow<UiState> = combine(
        data,
        purchaseRepository.observePurchases(),
        addingRepair,
    ) { (claim, repairs, activity), purchases, sheet ->
        UiState(
            loading = false,
            claim = claim,
            purchase = claim?.let { c -> purchases.firstOrNull { it.id == c.purchaseId } },
            repairs = repairs,
            activity = activity,
            addingRepair = sheet,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UiState(),
    )

    fun setStatus(status: ClaimStatus) {
        viewModelScope.launch { protectionRepository.updateClaimStatus(claimId, status) }
    }

    fun showAddRepair() {
        addingRepair.value = true
    }

    fun hideAddRepair() {
        addingRepair.value = false
    }

    fun addRepair(description: String, provider: String, costMinor: Long, serviceDate: LocalDate) {
        val claim = state.value.claim ?: return
        if (description.isBlank()) return
        viewModelScope.launch {
            protectionRepository.addRepair(
                purchaseId = claim.purchaseId,
                claimId = claimId,
                serviceDate = serviceDate,
                description = description,
                provider = provider,
                costMinor = costMinor,
                currencyCode = claim.currencyCode,
                status = RepairStatus.COMPLETED,
                notes = "",
            )
            addingRepair.value = false
        }
    }
}
