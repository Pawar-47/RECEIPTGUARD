package com.receiptguard.ui.screens.claims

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import com.receiptguard.data.db.entity.PurchaseEntity
import com.receiptguard.domain.model.ClaimType
import com.receiptguard.ui.components.Avatar
import com.receiptguard.ui.components.EmptyState
import com.receiptguard.ui.components.PillTone
import com.receiptguard.ui.components.PrimaryButton
import com.receiptguard.ui.components.StatusPill
import com.receiptguard.ui.components.initialsOf
import com.receiptguard.ui.icons.AppIcons
import com.receiptguard.ui.theme.CardShape
import com.receiptguard.ui.theme.Dimens
import com.receiptguard.ui.theme.PillShape

@Composable
fun ClaimsScreen(
    onOpenClaim: (Long) -> Unit,
    onAddPurchase: () -> Unit,
    viewModel: ClaimsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.pageMargin, vertical = Dimens.gutterSm),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = "${state.open.size} active · ${state.resolved.size} resolved",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text("Claims & repairs", style = MaterialTheme.typography.headlineMedium)
            }
            Surface(
                onClick = viewModel::openSheet,
                shape = PillShape,
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.height(40.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = Dimens.gutterMd),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Dimens.gutterXs),
                ) {
                    Icon(AppIcons.add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("New claim", style = MaterialTheme.typography.labelMedium)
                }
            }
        }

        if (state.open.isEmpty() && state.resolved.isEmpty() && !state.loading) {
            EmptyState(
                icon = AppIcons.claims,
                title = "No claims yet",
                message = "If something breaks, record the claim here and keep every call, ticket and repair in one place.",
                actionLabel = if (state.purchases.isEmpty()) "Add a purchase first" else "Start a claim",
                onAction = {
                    if (state.purchases.isEmpty()) onAddPurchase() else viewModel.openSheet()
                },
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = Dimens.pageMargin,
                    end = Dimens.pageMargin,
                    top = Dimens.gutterSm,
                    bottom = 120.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(Dimens.gutterMd),
            ) {
                if (state.open.isNotEmpty()) {
                    item { SectionLabel("Open") }
                    items(state.open, key = { "open-${it.claim.id}" }) { card ->
                        ClaimCard(card = card, onClick = { onOpenClaim(card.claim.id) })
                    }
                }
                if (state.resolved.isNotEmpty()) {
                    item { SectionLabel("Resolved") }
                    items(state.resolved, key = { "resolved-${it.claim.id}" }) { card ->
                        ClaimCard(card = card, onClick = { onOpenClaim(card.claim.id) })
                    }
                }
            }
        }
    }

    if (state.sheetOpen) {
        NewClaimSheet(
            purchases = state.purchases,
            onDismiss = viewModel::closeSheet,
            onCreate = viewModel::createClaim,
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(top = Dimens.gutterSm),
    )
}

@Composable
private fun ClaimCard(card: ClaimsViewModel.Card, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(Dimens.gutterLg),
            verticalArrangement = Arrangement.spacedBy(Dimens.gutterMd),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Dimens.gutterMd),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Avatar(initials = initialsOf(card.purchaseTitle), seed = card.purchaseTitle)
                    Column(verticalArrangement = Arrangement.spacedBy(Dimens.gutterXs)) {
                        Text(
                            text = card.purchaseTitle,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = if (card.claim.referenceNumber.isBlank()) {
                                "${card.claim.type.label} · ${Dates.format(card.claim.openedDate)}"
                            } else {
                                "Ref ${card.claim.referenceNumber}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                StatusPill(
                    text = card.claim.status.label,
                    tone = if (card.claim.status.isClosed) PillTone.Success else PillTone.Warning,
                )
            }
            if (card.claim.problem.isNotBlank()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                Text(
                    text = card.claim.problem,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun NewClaimSheet(
    purchases: List<PurchaseEntity>,
    onDismiss: () -> Unit,
    onCreate: (Long, ClaimType, String, String, String, String) -> Unit,
) {
    var purchase by remember { mutableStateOf(purchases.firstOrNull()) }
    var type by remember { mutableStateOf(ClaimType.REPAIR) }
    var problem by remember { mutableStateOf("") }
    var reference by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var purchaseMenu by remember { mutableStateOf(false) }
    var typeMenu by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier.padding(Dimens.gutterXl),
            verticalArrangement = Arrangement.spacedBy(Dimens.gutterMd),
        ) {
            Text("Start a claim", style = MaterialTheme.typography.headlineSmall)

            PickerField(
                label = "Purchase",
                value = purchase?.title ?: "Choose a purchase",
                expanded = purchaseMenu,
                onExpand = { purchaseMenu = true },
                onDismiss = { purchaseMenu = false },
            ) {
                purchases.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option.title) },
                        onClick = {
                            purchase = option
                            purchaseMenu = false
                        },
                    )
                }
            }

            PickerField(
                label = "Claim type",
                value = type.label,
                expanded = typeMenu,
                onExpand = { typeMenu = true },
                onDismiss = { typeMenu = false },
            ) {
                ClaimType.entries.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option.label) },
                        onClick = {
                            type = option
                            typeMenu = false
                        },
                    )
                }
            }

            OutlinedTextField(
                value = problem,
                onValueChange = { problem = it },
                label = { Text("What happened?") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp),
                shape = MaterialTheme.shapes.medium,
            )
            OutlinedTextField(
                value = reference,
                onValueChange = { reference = it },
                label = { Text("Reference number") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("Support phone") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
            )

            PrimaryButton(
                label = "Save claim record",
                onClick = {
                    onCreate(
                        purchase?.id ?: 0L,
                        type,
                        problem,
                        reference,
                        phone,
                        purchase?.currencyCode ?: "USD",
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = purchase != null && problem.isNotBlank(),
            )
            Spacer(Modifier.height(Dimens.gutterLg))
        }
    }
}

@Composable
private fun PickerField(
    label: String,
    value: String,
    expanded: Boolean,
    onExpand: () -> Unit,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.gutterXs)) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Box {
            Surface(
                onClick = onExpand,
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(Dimens.gutterLg),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(value, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                    Icon(AppIcons.chevronRight, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
            DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
                content()
            }
        }
    }
}
