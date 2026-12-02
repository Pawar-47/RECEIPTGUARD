package com.receiptguard.ui.screens.purchasedetails

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import android.net.Uri
import com.receiptguard.data.export.ExportManager
import com.receiptguard.data.export.ExportResult
import com.receiptguard.data.db.entity.ActivityEventEntity
import com.receiptguard.data.db.entity.AttachmentEntity
import com.receiptguard.data.db.entity.ClaimEntity
import com.receiptguard.data.db.entity.DeadlineEntity
import com.receiptguard.data.db.entity.PurchaseEntity
import com.receiptguard.data.db.entity.PurchaseItemEntity
import com.receiptguard.data.db.entity.ReceiptDocumentEntity
import com.receiptguard.data.db.entity.WarrantyEntity
import com.receiptguard.data.repository.DeadlineRepository
import com.receiptguard.data.repository.ProtectionRepository
import com.receiptguard.data.repository.PurchaseRepository
import com.receiptguard.domain.model.DeadlineType
import com.receiptguard.domain.model.WarrantyType
import com.receiptguard.scanner.ReceiptFileStore
import com.receiptguard.ui.navigation.Routes
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class PurchaseDetailsViewModel @Inject constructor(
    private val purchaseRepository: PurchaseRepository,
    private val deadlineRepository: DeadlineRepository,
    private val protectionRepository: ProtectionRepository,
    private val exportManager: ExportManager,
    private val fileStore: ReceiptFileStore,
    savedStateHandle: SavedStateHandle,
    private val clock: Clock,
) : ViewModel() {

    val purchaseId: Long = savedStateHandle.get<Long>(Routes.ARG_PURCHASE_ID) ?: 0L

    data class DeadlineRow(val deadline: DeadlineEntity, val days: Long)

    data class UiState(
        val loading: Boolean = true,
        val purchase: PurchaseEntity? = null,
        /** Every product on the receipt, each with the price printed for it. */
        val items: List<PurchaseItemEntity> = emptyList(),
        val deadlines: List<DeadlineRow> = emptyList(),
        val warranties: List<WarrantyEntity> = emptyList(),
        val claims: List<ClaimEntity> = emptyList(),
        val repairsSpendMinor: Long = 0,
        val documents: List<ReceiptDocumentEntity> = emptyList(),
        val attachments: List<AttachmentEntity> = emptyList(),
        val activity: List<ActivityEventEntity> = emptyList(),
        val deleted: Boolean = false,
    )

    private val timeline = combine(
        protectionRepository.observeActivity(purchaseId),
        protectionRepository.observeClaimsForPurchase(purchaseId),
        protectionRepository.observeRepairSpend(purchaseId),
    ) { activity, claims, repairSpend -> Triple(activity, claims, repairSpend) }

    private val protection = combine(
        deadlineRepository.observeForPurchase(purchaseId),
        protectionRepository.observeWarranties(purchaseId),
        purchaseRepository.observeDocuments(purchaseId),
        purchaseRepository.observeAttachments(purchaseId),
        purchaseRepository.observeItems(purchaseId),
    ) { deadlines, warranties, documents, attachments, items ->
        ProtectionLists(deadlines, warranties, documents, attachments, items)
    }

    private data class ProtectionLists(
        val deadlines: List<DeadlineEntity>,
        val warranties: List<WarrantyEntity>,
        val documents: List<ReceiptDocumentEntity>,
        val attachments: List<AttachmentEntity>,
        val items: List<PurchaseItemEntity>,
    )

    val state: StateFlow<UiState> = combine(
        purchaseRepository.observePurchase(purchaseId),
        protection,
        timeline,
    ) { purchase, lists, (activity, claims, repairSpend) ->
        val today = LocalDate.now(clock)
        UiState(
            loading = false,
            purchase = purchase,
            items = lists.items.sortedBy { it.position },
            deadlines = lists.deadlines
                .filter { it.status == com.receiptguard.domain.model.DeadlineStatus.ACTIVE }
                .sortedBy { it.dueDate }
                .map { DeadlineRow(it, ChronoUnit.DAYS.between(today, it.dueDate)) },
            warranties = lists.warranties,
            claims = claims,
            repairsSpendMinor = repairSpend,
            documents = lists.documents,
            attachments = lists.attachments,
            activity = activity,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UiState(),
    )

    fun markDeadlineHandled(deadlineId: Long) {
        viewModelScope.launch { deadlineRepository.markHandled(deadlineId) }
    }

    /**
     * Moves one deadline's date. A deadline that names a product changes alone, so a new
     * return window for one product never moves the warranty of another.
     */
    fun setDeadlineDate(deadlineId: Long, dueDate: LocalDate) {
        viewModelScope.launch {
            val deadline = deadlineRepository.get(deadlineId) ?: return@launch
            deadlineRepository.update(deadline.copy(dueDate = dueDate))
        }
    }

    fun archive(archived: Boolean) {
        viewModelScope.launch { purchaseRepository.setArchived(purchaseId, archived) }
    }

    fun addNote(note: String) {
        if (note.isBlank()) return
        viewModelScope.launch { protectionRepository.addNote(purchaseId, note) }
    }

    /**
     * Adds one more independent coverage period. Each warranty is its own record, so a product
     * can carry manufacturer, seller and extended cover at the same time.
     */
    fun addWarranty(
        type: WarrantyType,
        provider: String,
        startDate: LocalDate,
        endDate: LocalDate?,
    ) {
        viewModelScope.launch {
            protectionRepository.addWarranty(
                purchaseId = purchaseId,
                type = type,
                provider = provider,
                startDate = startDate,
                endDate = endDate,
                partsCovered = true,
                labourCovered = true,
                terms = "",
                serialNumber = state.value.purchase?.serialNumber.orEmpty(),
                notes = "",
            )
            if (endDate != null) {
                deadlineRepository.create(purchaseId, DeadlineType.WARRANTY, endDate)
            }
        }
    }

    /**
     * Deletes the purchase and everything that hangs off it: the database rows cascade, and
     * the stored receipt pages and attachments are removed from the device as well, so no
     * orphaned files are left behind.
     */
    fun delete(onDeleted: () -> Unit) {
        viewModelScope.launch {
            val documents = state.value.documents
            val attachments = state.value.attachments
            purchaseRepository.delete(purchaseId)
            documents.forEach { document -> fileStore.delete(document.storagePath) }
            attachments.forEach { attachment -> fileStore.delete(attachment.storagePath) }
            onDeleted()
        }
    }

    fun exportClaimReport(uri: Uri) {        viewModelScope.launch {
            when (val result = exportManager.exportClaimReport(uri, purchaseId)) {
                is ExportResult.Success -> Unit
                is ExportResult.Failure -> Unit
            }
        }
    }
}
