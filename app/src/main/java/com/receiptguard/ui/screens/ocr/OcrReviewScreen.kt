package com.receiptguard.ui.screens.ocr

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.receiptguard.core.util.Dates
import com.receiptguard.core.util.Money
import com.receiptguard.ui.components.ElevatedCard
import com.receiptguard.ui.components.IconLabelRow
import com.receiptguard.ui.components.PillTone
import com.receiptguard.ui.components.PrimaryButton
import com.receiptguard.ui.components.ScreenHeader
import com.receiptguard.ui.components.SecondaryButton
import com.receiptguard.ui.components.StatusPill
import com.receiptguard.ui.icons.AppIcons
import com.receiptguard.ui.theme.Dimens
import com.receiptguard.ui.theme.MonoFamily
import com.receiptguard.ui.theme.extended
import java.time.LocalDate

@Composable
fun OcrReviewScreen(
    onBack: () -> Unit,
    onContinue: () -> Unit,
    onManualEntry: () -> Unit,
    viewModel: OcrReviewViewModel = hiltViewModel(),
) {
    val draft by viewModel.draft.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        ScreenHeader(
            title = "Check what we read",
            subtitle = if (draft.files.isEmpty()) "No pages" else "${draft.files.size} page(s) saved",
            onBack = onBack,
        )

        Column(
            modifier = Modifier.padding(horizontal = Dimens.pageMargin),
            verticalArrangement = Arrangement.spacedBy(Dimens.gutterLg),
        ) {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(Dimens.gutterLg),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.gutterMd),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        AppIcons.info,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        "These are suggestions, not facts. Correct anything that looks wrong — the " +
                            "original receipt image is kept exactly as captured.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (draft.duplicateOfTitle != null) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.extended.warningContainer,
                    contentColor = MaterialTheme.extended.onWarningContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(Dimens.gutterLg),
                        horizontalArrangement = Arrangement.spacedBy(Dimens.gutterMd),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(AppIcons.warning, contentDescription = null, modifier = Modifier.size(20.dp))
                        Text(
                            "This looks like a receipt you already saved. You can still keep it as a " +
                                "separate purchase.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }

            if (draft.repaired.isNotEmpty()) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.extended.warningContainer,
                    contentColor = MaterialTheme.extended.onWarningContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(Dimens.gutterLg),
                        verticalArrangement = Arrangement.spacedBy(Dimens.gutterXs),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(Dimens.gutterMd),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(AppIcons.info, contentDescription = null, modifier = Modifier.size(20.dp))
                            Text(
                                "Checked against the receipt's own arithmetic",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        draft.repaired.forEach { repair ->
                            Text("· $repair", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            ElevatedCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(Dimens.gutterLg)) {
                Column(verticalArrangement = Arrangement.spacedBy(Dimens.gutterMd)) {
                    Text("Suggested details", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = draft.title,
                        onValueChange = viewModel::setTitle,
                        label = { Text("Product name") },
                        placeholder = { Text("Sony WH-1000XM5") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                    )
                    OutlinedTextField(
                        value = draft.merchant,
                        onValueChange = viewModel::setMerchant,
                        label = { Text("Store") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                    )
                    OutlinedTextField(
                        value = draft.dateText,
                        onValueChange = viewModel::setDate,
                        label = { Text("Date (YYYY-MM-DD)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(Dimens.gutterSm)) {
                        OutlinedTextField(
                            value = draft.totalText,
                            onValueChange = viewModel::setTotal,
                            label = { Text("Total") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium,
                        )
                        OutlinedTextField(
                            value = draft.currencyCode,
                            onValueChange = viewModel::setCurrency,
                            label = { Text("Currency") },
                            modifier = Modifier.width(120.dp),
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium,
                        )
                    }
                    OutlinedTextField(
                        value = draft.orderNumber,
                        onValueChange = viewModel::setOrderNumber,
                        label = { Text("Order number") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                    )
                    if (draft.title.isBlank() && draft.merchant.isBlank() && draft.totalText.isBlank()) {
                        StatusPill(
                            text = "Nothing could be read — enter it manually",
                            tone = PillTone.Warning,
                            icon = AppIcons.warning,
                        )
                    }
                }
            }

            if (draft.items.isNotEmpty()) {
                ElevatedCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(Dimens.gutterLg)) {
                    Column(verticalArrangement = Arrangement.spacedBy(Dimens.gutterSm)) {
                        Text("Items we found", style = MaterialTheme.typography.titleMedium)
                        draft.items.forEach { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(Dimens.gutterSm),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        AppIcons.check,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.extended.success,
                                    )
                                    Text(
                                        text = if ((item.quantity ?: 1) > 1) {
                                            "${item.quantity} × ${item.name}"
                                        } else {
                                            item.name
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                }
                                if (item.totalMinor != null) {
                                    Text(
                                        text = Money.format(item.totalMinor, draft.currencyCode),
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                }
                            }
                        }
                        Text(
                            text = "They are filled into the purchase form, where you can change or remove them.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            val returnDate = readableDate(draft.returnText)
            val warrantyDate = readableDate(draft.warrantyText)
            if (returnDate != null || warrantyDate != null) {
                ElevatedCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(Dimens.gutterLg)) {
                    Column(verticalArrangement = Arrangement.spacedBy(Dimens.gutterSm)) {
                        Text("Protection we found", style = MaterialTheme.typography.titleMedium)
                        if (returnDate != null) {
                            IconLabelRow(
                                icon = AppIcons.schedule,
                                text = "Return window ends $returnDate",
                                tint = MaterialTheme.extended.warning,
                            )
                        }
                        if (warrantyDate != null) {
                            IconLabelRow(
                                icon = AppIcons.shield,
                                text = "Warranty ends $warrantyDate",
                                tint = MaterialTheme.extended.success,
                            )
                        }
                        Text(
                            text = "They are filled into the purchase form, where you can change them.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (draft.ocrText.isNotBlank()) {
                ElevatedCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(Dimens.gutterLg)) {
                    Column(verticalArrangement = Arrangement.spacedBy(Dimens.gutterSm)) {
                        Text("Text we found on the receipt", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = draft.ocrText.take(1200),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = MonoFamily,
                                fontSize = 12.sp,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            PrimaryButton(
                label = "Continue to details",
                onClick = onContinue,
                icon = AppIcons.chevronRight,
                modifier = Modifier.fillMaxWidth(),
            )
            SecondaryButton(
                label = "Start over without these values",
                onClick = {
                    viewModel.discard()
                    onManualEntry()
                },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(Dimens.section))
        }
    }
}

/** The stored date is ISO; a person reads "Dec 18, 2026". */
private fun readableDate(text: String): String? {
    if (text.isBlank()) return null
    return runCatching { Dates.format(LocalDate.parse(text)) }.getOrDefault(text)
}
