package com.receiptguard.ui.screens.claimdetails

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.receiptguard.core.util.Dates
import com.receiptguard.core.util.Money
import com.receiptguard.domain.model.ClaimStatus
import com.receiptguard.ui.components.DateField
import com.receiptguard.ui.components.ElevatedCard
import com.receiptguard.ui.components.EmptyState
import com.receiptguard.ui.components.InsetGroup
import com.receiptguard.ui.components.PillTone
import com.receiptguard.ui.components.PrimaryButton
import com.receiptguard.ui.components.ScreenHeader
import com.receiptguard.ui.components.StatusPill
import com.receiptguard.ui.icons.AppIcons
import com.receiptguard.ui.theme.Dimens
import com.receiptguard.ui.theme.PillShape
import java.time.LocalDate

@Composable
fun ClaimDetailsScreen(
    onBack: () -> Unit,
    viewModel: ClaimDetailsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = state.claim?.type?.label?.let { "$it claim" } ?: "Claim",
            subtitle = state.purchase?.title,
            onBack = onBack,
        )

        val claim = state.claim
        if (claim == null && !state.loading) {
            EmptyState(
                icon = AppIcons.claims,
                title = "Claim not found",
                message = "It may have been deleted from this device.",
            )
            return@Column
        }
        if (claim == null) return@Column

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.pageMargin),
            verticalArrangement = Arrangement.spacedBy(Dimens.gutterLg),
        ) {
            ElevatedCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(Dimens.gutterLg)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.purchase?.title ?: "Purchase",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = if (claim.referenceNumber.isBlank()) {
                                "Opened ${Dates.format(claim.openedDate)}"
                            } else {
                                "Ref ${claim.referenceNumber}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    StatusPill(
                        text = claim.status.label,
                        tone = if (claim.status.isClosed) PillTone.Success else PillTone.Warning,
                    )
                }
                if (claim.problem.isNotBlank()) {
                    Spacer(Modifier.height(Dimens.gutterMd))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    Spacer(Modifier.height(Dimens.gutterMd))
                    Text(claim.problem, style = MaterialTheme.typography.bodyMedium)
                }
                if (claim.contactPhone.isNotBlank() || claim.contactEmail.isNotBlank()) {
                    Spacer(Modifier.height(Dimens.gutterMd))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(Dimens.gutterLg),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (claim.contactPhone.isNotBlank()) {
                            com.receiptguard.ui.components.IconLabelRow(
                                icon = AppIcons.phone,
                                text = claim.contactPhone,
                            )
                        }
                        if (claim.contactEmail.isNotBlank()) {
                            com.receiptguard.ui.components.IconLabelRow(
                                icon = AppIcons.email,
                                text = claim.contactEmail,
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(Dimens.gutterSm)) {
                Text("Update status", style = MaterialTheme.typography.titleMedium)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.gutterSm),
                ) {
                    ClaimStatus.entries.forEach { status ->
                        val selected = claim.status == status
                        Surface(
                            onClick = { viewModel.setStatus(status) },
                            shape = PillShape,
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLowest
                            },
                            contentColor = if (selected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.height(36.dp),
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = Dimens.gutterLg),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(status.label, style = MaterialTheme.typography.labelMedium)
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
                    Text("Repairs", style = MaterialTheme.typography.titleMedium)
                    Surface(
                        onClick = viewModel::showAddRepair,
                        shape = PillShape,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        contentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.height(34.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = Dimens.gutterMd),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Dimens.gutterXs),
                        ) {
                            Icon(AppIcons.add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("Add", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                if (state.repairs.isEmpty()) {
                    ElevatedCard {
                        Text(
                            "No repairs recorded yet. Add one when a technician or courier touches this product.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    InsetGroup {
                        state.repairs.forEachIndexed { index, repair ->
                            if (index > 0) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(repair.description, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        listOf(
                                            Dates.format(repair.serviceDate),
                                            repair.provider.ifBlank { "No provider" },
                                        ).joinToString(" · "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    Money.format(repair.costMinor, repair.currencyCode),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                    }
                }
            }

            if (state.activity.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(Dimens.gutterSm)) {
                    Text("Claim timeline", style = MaterialTheme.typography.titleMedium)
                    InsetGroup {
                        state.activity.forEachIndexed { index, event ->
                            if (index > 0) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(event.title, style = MaterialTheme.typography.bodyMedium)
                                    if (event.detail.isNotBlank()) {
                                        Text(
                                            event.detail,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                Text(
                                    Dates.formatShort(Dates.toLocalDate(event.occurredAt)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.outline,
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(Dimens.section))
        }
    }

    if (state.addingRepair) {
        AddRepairDialog(
            currencyCode = state.claim?.currencyCode ?: "USD",
            onDismiss = viewModel::hideAddRepair,
            onAdd = viewModel::addRepair,
        )
    }
}

@Composable
private fun AddRepairDialog(
    currencyCode: String,
    onDismiss: () -> Unit,
    onAdd: (String, String, Long, LocalDate) -> Unit,
) {
    var description by remember { mutableStateOf("") }
    var provider by remember { mutableStateOf("") }
    var cost by remember { mutableStateOf("") }
    var date by remember { mutableStateOf<LocalDate?>(LocalDate.now()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record a repair") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.gutterSm)) {
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("What was done") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                )
                OutlinedTextField(
                    value = provider,
                    onValueChange = { provider = it },
                    label = { Text("Shop or technician") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                )
                OutlinedTextField(
                    value = cost,
                    onValueChange = { cost = it },
                    label = { Text("Cost") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = MaterialTheme.shapes.medium,
                )
                DateField(
                    label = "Service date",
                    date = date,
                    onDateChange = { date = it },
                    clearable = false,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onAdd(
                        description,
                        provider,
                        Money.parseToMinor(cost, currencyCode) ?: 0L,
                        date ?: LocalDate.now(),
                    )
                },
            ) { Text("Save repair") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
