package com.receiptguard.ui.screens.purchasedetails

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.receiptguard.core.util.Dates
import com.receiptguard.core.util.Money
import com.receiptguard.ui.components.DateField
import com.receiptguard.data.db.entity.ActivityEventEntity
import com.receiptguard.data.db.entity.PurchaseItemEntity
import com.receiptguard.domain.model.ClaimStatus
import com.receiptguard.domain.model.WarrantyType
import com.receiptguard.ui.components.Avatar
import com.receiptguard.ui.components.ElevatedCard
import com.receiptguard.ui.components.EmptyState
import com.receiptguard.ui.components.IconBubble
import com.receiptguard.ui.components.InsetGroup
import com.receiptguard.ui.components.PillTone
import com.receiptguard.ui.components.RoundIconButton
import com.receiptguard.ui.components.ScreenHeader
import com.receiptguard.ui.components.SecondaryButton
import com.receiptguard.ui.components.StatusPill
import com.receiptguard.ui.components.deadlineTone
import com.receiptguard.ui.components.initialsOf
import com.receiptguard.ui.icons.AppIcons
import com.receiptguard.ui.theme.CardShape
import com.receiptguard.ui.theme.Dimens
import com.receiptguard.ui.theme.MonoFamily
import com.receiptguard.ui.theme.extended
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import java.time.LocalDate

@Composable
fun PurchaseDetailsScreen(
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onOpenClaim: (Long) -> Unit,
    onStartClaim: (Long) -> Unit,
    onOpenWarranty: (Long) -> Unit,
    onAddReceipt: () -> Unit,
    viewModel: PurchaseDetailsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val filesDir = androidx.compose.ui.platform.LocalContext.current.filesDir
    var confirmDelete by remember { mutableStateOf(false) }
    var editingDeadline by remember {
        mutableStateOf<PurchaseDetailsViewModel.DeadlineRow?>(null)
    }
    var showWarrantyDialog by remember { mutableStateOf(false) }
    val reportLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/pdf"),
    ) { uri -> if (uri != null) viewModel.exportClaimReport(uri) }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            // A receipt of several products is named by its store, with the count underneath.
            title = state.purchase?.let { purchase ->
                if (state.items.size > 1) {
                    purchase.merchantName.ifBlank { purchase.title }
                } else {
                    purchase.title.takeIf { it.isNotBlank() }
                }
            } ?: "Purchase",
            subtitle = state.purchase?.let { purchase ->
                if (state.items.size > 1) {
                    "${state.items.size} products · ${Dates.format(purchase.purchaseDate)}"
                } else {
                    purchase.merchantName.takeIf { it.isNotBlank() }
                }
            },
            onBack = onBack,
            actions = {
                IconButton(onClick = { onEdit(viewModel.purchaseId) }) {
                    Icon(AppIcons.edit, contentDescription = "Edit purchase")
                }
                // Red on a pale red circle, and larger than the quiet actions beside it, so the
                // destructive action is never mistaken for one of them.
                RoundIconButton(
                    icon = AppIcons.delete,
                    label = "Delete purchase",
                    onClick = { confirmDelete = true },
                    tint = MaterialTheme.colorScheme.error,
                    container = MaterialTheme.colorScheme.errorContainer,
                    size = 44.dp,
                    iconSize = 22.dp,
                )
            },
        )

        if (state.purchase == null && !state.loading) {
            EmptyState(
                icon = AppIcons.purchases,
                title = "Purchase not found",
                message = "It may have been deleted from this device.",
            )
            return@Column
        }

        val purchase = state.purchase ?: return@Column

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.pageMargin),
            verticalArrangement = Arrangement.spacedBy(Dimens.gutterLg),
        ) {
            ElevatedCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(Dimens.gutterLg)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Dimens.gutterMd),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Avatar(initials = initialsOf(purchase.title), seed = purchase.title)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = Money.format(purchase.totalAmountMinor, purchase.currencyCode),
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontFamily = MonoFamily,
                                fontWeight = FontWeight.Medium,
                            ),
                        )
                        Text(
                            text = listOf(purchase.merchantName, Dates.format(purchase.purchaseDate))
                                .filter { it.isNotBlank() }
                                .joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (purchase.isArchived) {
                        StatusPill(text = "Archived", tone = PillTone.Neutral)
                    }
                }
                if (purchase.serialNumber.isNotBlank() || purchase.orderNumber.isNotBlank()) {
                    Spacer(Modifier.height(Dimens.gutterMd))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    Spacer(Modifier.height(Dimens.gutterMd))
                    Column(verticalArrangement = Arrangement.spacedBy(Dimens.gutterSm)) {
                        if (purchase.serialNumber.isNotBlank()) {
                            DetailRow("Serial number", purchase.serialNumber, mono = true)
                        }
                        if (purchase.orderNumber.isNotBlank()) {
                            DetailRow("Order number", purchase.orderNumber, mono = true)
                        }
                    }
                }
                if (purchase.notes.isNotBlank()) {
                    Spacer(Modifier.height(Dimens.gutterMd))
                    Text(
                        text = purchase.notes,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // One receipt, whatever it holds: its products keep their own prices, and the card
            // above keeps the transaction total.
            if (state.items.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(Dimens.gutterSm)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (state.items.size == 1) "Product" else "Products",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = "${state.items.size} on this receipt",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    InsetGroup {
                        state.items.forEachIndexed { index, item ->
                            if (index > 0) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                    modifier = Modifier.padding(start = Dimens.gutterLg),
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(Dimens.gutterLg),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(Dimens.gutterXs),
                                ) {
                                    Text(
                                        text = item.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (item.quantity != 1.0) {
                                        Text(
                                            text = "Quantity ${quantityText(item.quantity)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                Spacer(Modifier.width(Dimens.gutterMd))
                                Text(
                                    text = Money.format(
                                        itemAmountMinor(item),
                                        purchase.currencyCode,
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.gutterSm)) {
                SecondaryButton(
                    label = "Add receipt",
                    onClick = onAddReceipt,
                    icon = AppIcons.camera,
                    modifier = Modifier.weight(1f),
                )
                SecondaryButton(
                    label = "Start a claim",
                    onClick = { onStartClaim(viewModel.purchaseId) },
                    icon = AppIcons.claims,
                    modifier = Modifier.weight(1f),
                )
            }

            SecondaryButton(
                label = "Export claim-ready PDF",
                onClick = {
                    val safeName = purchase.title
                        .replace(Regex("[^A-Za-z0-9 \\-]"), "")
                        .trim()
                        .replace(' ', '-')
                        .ifBlank { "purchase" }
                    reportLauncher.launch("receiptguard-$safeName-report.pdf")
                },
                icon = AppIcons.pdf,
                modifier = Modifier.fillMaxWidth(),
            )

            SecondaryButton(
                label = "Add warranty coverage",
                onClick = { showWarrantyDialog = true },
                icon = AppIcons.verified,
                modifier = Modifier.fillMaxWidth(),
            )

            if (state.deadlines.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(Dimens.gutterSm)) {
                    Text("Deadlines", style = MaterialTheme.typography.titleMedium)
                    InsetGroup {
                        state.deadlines.forEachIndexed { index, row ->
                            if (index > 0) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                                    modifier = Modifier.padding(start = Dimens.gutterLg),
                                )
                            }
                            // Each deadline is its own record: tapping it changes that date alone.
                            Surface(
                                onClick = { editingDeadline = row },
                                color = androidx.compose.ui.graphics.Color.Transparent,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(Dimens.gutterLg),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = state.items
                                                .firstOrNull { it.id == row.deadline.purchaseItemId }
                                                ?.name
                                                ?: row.deadline.type.label,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = listOf(
                                                row.deadline.type.label,
                                                Dates.format(row.deadline.dueDate),
                                            ).joinToString(" · "),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    StatusPill(
                                        text = Dates.countdown(row.deadline.dueDate),
                                        tone = deadlineTone(row.days),
                                    )
                                    IconButton(onClick = { viewModel.markDeadlineHandled(row.deadline.id) }) {
                                        Icon(
                                            AppIcons.check,
                                            contentDescription = "Mark handled",
                                            tint = MaterialTheme.extended.success,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (state.warranties.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(Dimens.gutterSm)) {
                    Text("Warranty coverage", style = MaterialTheme.typography.titleMedium)
                    InsetGroup {
                        state.warranties.forEachIndexed { index, warranty ->
                            if (index > 0) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                                    modifier = Modifier.padding(start = Dimens.gutterLg),
                                )
                            }
                            Surface(
                                onClick = { onOpenWarranty(warranty.id) },
                                color = androidx.compose.ui.graphics.Color.Transparent,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(Dimens.gutterLg),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(Dimens.gutterMd),
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        IconBubble(
                                            icon = AppIcons.verified,
                                            container = MaterialTheme.extended.successContainer,
                                            content = MaterialTheme.extended.onSuccessContainer,
                                        )
                                        Column {
                                            Text(warranty.type.label, style = MaterialTheme.typography.titleSmall)
                                            Text(
                                                warranty.endDate?.let { "Until ${Dates.format(it)}" } ?: "No end date",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    Icon(
                                        AppIcons.chevronRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.outline,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (state.claims.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(Dimens.gutterSm)) {
                    Text("Claims", style = MaterialTheme.typography.titleMedium)
                    InsetGroup {
                        state.claims.forEachIndexed { index, claim ->
                            if (index > 0) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                                    modifier = Modifier.padding(start = Dimens.gutterLg),
                                )
                            }
                            Surface(
                                onClick = { onOpenClaim(claim.id) },
                                color = androidx.compose.ui.graphics.Color.Transparent,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(Dimens.gutterLg),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(claim.type.label, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            if (claim.referenceNumber.isBlank()) {
                                                Dates.format(claim.openedDate)
                                            } else {
                                                "Ref ${claim.referenceNumber}"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    StatusPill(
                                        text = claim.status.label,
                                        tone = if (claim.status == ClaimStatus.RESOLVED) {
                                            PillTone.Success
                                        } else {
                                            PillTone.Warning
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(Dimens.gutterSm)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Documents", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "${state.documents.size} receipt · ${state.attachments.size} files",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (state.documents.isEmpty() && state.attachments.isEmpty()) {
                    ElevatedCard {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(Dimens.gutterMd),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconBubble(
                                icon = AppIcons.document,
                                container = MaterialTheme.colorScheme.surfaceContainer,
                                content = MaterialTheme.colorScheme.onSurface,
                            )
                            Column {
                                Text("No receipt attached", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Scan the receipt so the original is always here.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                } else {
                    ElevatedCard {
                        Column(verticalArrangement = Arrangement.spacedBy(Dimens.gutterMd)) {
                            state.documents.forEach { document ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(Dimens.gutterMd),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    coil.compose.AsyncImage(
                                        model = java.io.File(filesDir, document.storagePath),
                                        contentDescription = "Receipt page ${document.pageIndex + 1}",
                                        modifier = Modifier.size(64.dp),
                                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                    )
                                    Column {
                                        Text(
                                            "Receipt page ${document.pageIndex + 1}",
                                            style = MaterialTheme.typography.titleSmall,
                                        )
                                        Text(
                                            "${document.mimeType} · ${document.byteSize / 1024} KB",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                            state.attachments.forEach { attachment ->
                                Text(attachment.displayName, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            if (state.activity.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(Dimens.gutterSm)) {
                    Text("Timeline", style = MaterialTheme.typography.titleMedium)
                    LongTimeline(events = state.activity)
                }
            }

            Spacer(Modifier.height(Dimens.section))
        }
    }

    if (showWarrantyDialog) {
        AddWarrantyDialog(
            onDismiss = { showWarrantyDialog = false },
            onAdd = { type, provider, start, end ->
                viewModel.addWarranty(type, provider, start, end)
                showWarrantyDialog = false
            },
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete this purchase?") },
            text = {
                Text(
                    text = buildString {
                        append("This deletes \"${state.purchase?.title.orEmpty()}\"")
                        val also = deletionSummary(state)
                        if (also.isNotEmpty()) append(", together with $also")
                        append(". This cannot be undone.")
                    },
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        viewModel.delete(onBack)
                    },
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
            },
        )
    }

    // One product's deadline, changed on its own: nothing else on the receipt moves.
    val editing = editingDeadline
    if (editing != null) {
        var date by remember(editing.deadline.id) {
            mutableStateOf<LocalDate?>(editing.deadline.dueDate)
        }
        AlertDialog(
            onDismissRequest = { editingDeadline = null },
            title = { Text("Change this date") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(Dimens.gutterMd)) {
                    Text(
                        text = "This date belongs to one product on the receipt. Changing it " +
                            "never moves another product's date.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    DateField(
                        label = editing.deadline.type.label,
                        date = date,
                        onDateChange = { date = it },
                        clearable = false,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        date?.let { viewModel.setDeadlineDate(editing.deadline.id, it) }
                        editingDeadline = null
                    },
                ) { Text("Save date") }
            },
            dismissButton = {
                TextButton(onClick = { editingDeadline = null }) { Text("Cancel") }
            },
        )
    }
}

/** "2 receipt pages, 1 deadline, 1 warranty and 1 claim", in plain words. */
private fun deletionSummary(state: PurchaseDetailsViewModel.UiState): String = buildList {
    if (state.documents.isNotEmpty()) add(count(state.documents.size, "receipt page"))
    if (state.deadlines.isNotEmpty()) add(count(state.deadlines.size, "deadline"))
    if (state.warranties.isNotEmpty()) add(count(state.warranties.size, "warranty", "warranties"))
    if (state.claims.isNotEmpty()) add(count(state.claims.size, "claim"))
}.joinToString(", ")

private fun count(value: Int, singular: String, plural: String = "${singular}s"): String =
    if (value == 1) "$value $singular" else "$value $plural"

/** A product with only a unit price still shows what it cost; the total is never changed. */
private fun itemAmountMinor(item: PurchaseItemEntity): Long =
    if (item.totalMinor != 0L) item.totalMinor else (item.unitPriceMinor * item.quantity).toLong()

/** "1", "2", "1.5": a whole quantity carries no decimal point. */
private fun quantityText(quantity: Double): String =
    if (quantity % 1.0 == 0.0) quantity.toLong().toString() else quantity.toString()

@Composable
private fun AddWarrantyDialog(
    onDismiss: () -> Unit,
    onAdd: (WarrantyType, String, LocalDate, LocalDate?) -> Unit,
) {
    var type by remember { mutableStateOf(WarrantyType.MANUFACTURER) }
    var provider by remember { mutableStateOf("") }
    var start by remember { mutableStateOf<LocalDate?>(LocalDate.now()) }
    var end by remember { mutableStateOf<LocalDate?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add warranty coverage") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.gutterSm)) {
                Row(horizontalArrangement = Arrangement.spacedBy(Dimens.gutterXs)) {
                    WarrantyType.entries.forEach { option ->
                        val selected = type == option
                        Surface(
                            onClick = { type = option },
                            shape = com.receiptguard.ui.theme.PillShape,
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            },
                            contentColor = if (selected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        ) {
                            Text(
                                option.label,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(
                                    horizontal = Dimens.gutterMd,
                                    vertical = Dimens.gutterSm,
                                ),
                            )
                        }
                    }
                }
                androidx.compose.material3.OutlinedTextField(
                    value = provider,
                    onValueChange = { provider = it },
                    label = { Text("Provider") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                )
                DateField(
                    label = "Coverage starts",
                    date = start,
                    onDateChange = { start = it },
                    clearable = false,
                )
                DateField(
                    label = "Coverage ends",
                    date = end,
                    onDateChange = { end = it },
                    clearable = true,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onAdd(type, provider, start ?: LocalDate.now(), end) },
            ) { Text("Add cover") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun DetailRow(label: String, value: String, mono: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = if (mono) {
                MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFamily, fontSize = 13.sp)
            } else {
                MaterialTheme.typography.bodySmall
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun LongTimeline(events: List<ActivityEventEntity>) {
    Surface(
        shape = CardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(Dimens.gutterLg)) {
            events.forEachIndexed { index, event ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.gutterMd),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .padding(top = 4.dp),
                        ) {
                            Surface(
                                shape = CardShape,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(9.dp),
                            ) {}
                        }
                        if (index != events.lastIndex) {
                            Box(
                                modifier = Modifier
                                    .width(1.5.dp)
                                    .height(34.dp),
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                                    modifier = Modifier
                                        .width(1.5.dp)
                                        .height(34.dp),
                                ) {}
                            }
                        }
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(bottom = if (index == events.lastIndex) 0.dp else Dimens.gutterMd),
                    ) {
                        Text(event.title, style = MaterialTheme.typography.titleSmall)
                        if (event.detail.isNotBlank()) {
                            Text(
                                event.detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            Dates.format(Dates.toLocalDate(event.occurredAt)),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline,
                        )
                    }
                }
            }
        }
    }
}
