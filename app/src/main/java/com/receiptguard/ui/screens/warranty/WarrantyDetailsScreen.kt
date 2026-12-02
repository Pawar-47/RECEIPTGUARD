package com.receiptguard.ui.screens.warranty

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.receiptguard.core.util.Dates
import com.receiptguard.ui.components.ElevatedCard
import com.receiptguard.ui.components.EmptyState
import com.receiptguard.ui.components.IconBubble
import com.receiptguard.ui.components.PillTone
import com.receiptguard.ui.components.ScreenHeader
import com.receiptguard.ui.components.StatusPill
import com.receiptguard.ui.components.deadlineTone
import com.receiptguard.ui.icons.AppIcons
import com.receiptguard.ui.theme.Dimens
import com.receiptguard.ui.theme.extended

@Composable
fun WarrantyDetailsScreen(
    onBack: () -> Unit,
    viewModel: WarrantyDetailsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val warranty = state.warranty

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        ScreenHeader(
            title = "Warranty",
            subtitle = state.purchase?.title,
            onBack = onBack,
        )

        if (warranty == null && !state.loading) {
            EmptyState(
                icon = AppIcons.verified,
                title = "Warranty not found",
                message = "It may have been removed from this device.",
            )
            return@Column
        }
        if (warranty == null) return@Column

        Column(
            modifier = Modifier.padding(horizontal = Dimens.pageMargin),
            verticalArrangement = Arrangement.spacedBy(Dimens.gutterLg),
        ) {
            ElevatedCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(Dimens.gutterMd),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconBubble(
                            icon = AppIcons.verified,
                            container = MaterialTheme.extended.successContainer,
                            content = MaterialTheme.extended.onSuccessContainer,
                        )
                        Column {
                            Text(warranty.type.label, style = MaterialTheme.typography.titleMedium)
                            Text(
                                warranty.provider.ifBlank { "No provider recorded" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    val end = warranty.endDate
                    StatusPill(
                        text = when {
                            end == null -> "No end date"
                            end.isBefore(java.time.LocalDate.now()) -> "Expired"
                            else -> Dates.countdown(end)
                        },
                        tone = if (end == null) {
                            PillTone.Neutral
                        } else {
                            deadlineTone(java.time.temporal.ChronoUnit.DAYS.between(
                                java.time.LocalDate.now(),
                                end,
                            ))
                        },
                        icon = AppIcons.schedule,
                    )
                }

                Spacer(Modifier.height(Dimens.gutterMd))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                Spacer(Modifier.height(Dimens.gutterMd))

                Column(verticalArrangement = Arrangement.spacedBy(Dimens.gutterSm)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            "Coverage starts",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(Dates.format(warranty.startDate), style = MaterialTheme.typography.bodySmall)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            "Coverage ends",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            warranty.endDate?.let { Dates.format(it) } ?: "Not recorded",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    if (warranty.serialNumber.isNotBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                "Serial number",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(warranty.serialNumber, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            ElevatedCard {
                Column(verticalArrangement = Arrangement.spacedBy(Dimens.gutterSm)) {
                    Text("What is covered", style = MaterialTheme.typography.titleMedium)
                    CoverageRow(label = "Parts", covered = warranty.partsCovered)
                    CoverageRow(label = "Labour", covered = warranty.labourCovered)
                }
            }

            if (warranty.terms.isNotBlank() || warranty.notes.isNotBlank()) {
                ElevatedCard {
                    Column(verticalArrangement = Arrangement.spacedBy(Dimens.gutterSm)) {
                        Text("Terms and notes", style = MaterialTheme.typography.titleMedium)
                        if (warranty.terms.isNotBlank()) {
                            Text(warranty.terms, style = MaterialTheme.typography.bodySmall)
                        }
                        if (warranty.notes.isNotBlank()) {
                            Text(
                                warranty.notes,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            Text(
                "Proof of purchase is the purchase record this warranty belongs to, together with any " +
                    "receipt pages you scanned.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(Dimens.section))
        }
    }
}

@Composable
private fun CoverageRow(label: String, covered: Boolean) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(Dimens.gutterSm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            if (covered) AppIcons.check else AppIcons.close,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = if (covered) MaterialTheme.extended.success else MaterialTheme.colorScheme.outline,
        )
        Text(
            if (covered) "$label covered" else "$label not covered",
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}
