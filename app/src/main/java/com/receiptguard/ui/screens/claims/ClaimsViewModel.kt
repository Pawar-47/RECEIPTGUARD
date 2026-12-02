package com.receiptguard.ui.screens.claims

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.receiptguard.data.db.entity.ClaimEntity
import com.receiptguard.data.db.entity.PurchaseEntity
import com.receiptguard.data.repository.ProtectionRepository
import com.receiptguard.data.repository.PurchaseRepository
import com.receiptguard.domain.model.ClaimType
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
class ClaimsViewModel @Inject constructor(
    private val protectionRepository: ProtectionRepository,
    purchaseRepository: PurchaseRepository,
    private val clock: Clock,
) : ViewModel() {

    data class Card(
        val claim: ClaimEntity,
        val purchaseTitle: String,
        val purchaseId: Long,
    )

    data class UiState(
        val loading: Boolean = true,
        val open: List<Card> = emptyList(),
        val resolved: List<Card> = emptyList(),
        val purchases: List<PurchaseEntity> = emptyList(),
        val sheetOpen: Boolean = false,
    )

    private val sheetOpen = MutableStateFlow(false)

    private val data = combine(
        protectionRepository.observeAllClaims(),
        purchaseRepository.observePurchases(),
    ) { claims, purchases -> claims to purchases }

    val state: StateFlow<UiState> = combine(data, sheetOpen) { (claims, purchases), isSheetOpen ->
        val cards = claims.map { row ->
            Card(
                claim = row.claim,
                purchaseTitle = row.purchase?.title ?: "Purchase",
                purchaseId = row.claim.purchaseId,
            )
        }
        UiState(
            loading = false,
            open = cards.filterNot { it.claim.status.isClosed },
            resolved = cards.filter { it.claim.status.isClosed },
            purchases = purchases,
            sheetOpen = isSheetOpen,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UiState(),
    )

    fun openSheet() {
        sheetOpen.value = true
    }

    fun closeSheet() {
        sheetOpen.value = false
    }

    fun createClaim(
        purchaseId: Long,
        type: ClaimType,
        problem: String,
        reference: String,
        contactPhone: String,
        currencyCode: String,
    ) {
        if (purchaseId <= 0L || problem.isBlank()) return
        viewModelScope.launch {
            protectionRepository.createClaim(
                purchaseId = purchaseId,
                type = type,
                problem = problem,
                referenceNumber = reference,
                contactName = "",
                contactPhone = contactPhone,
                contactEmail = "",
                openedDate = LocalDate.now(clock),
                currencyCode = currencyCode,
            )
            sheetOpen.value = false
        }
    }
}
