package com.receiptguard.ui.screens.purchases

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.receiptguard.data.db.model.PurchaseSummary
import com.receiptguard.ui.components.AmountText
import com.receiptguard.ui.components.Avatar
import com.receiptguard.ui.components.EmptyState
import com.receiptguard.ui.components.ElevatedCard
import com.receiptguard.ui.components.PillTone
import com.receiptguard.ui.components.SelectablePill
import com.receiptguard.ui.components.StatusPill
import com.receiptguard.ui.components.initialsOf
import com.receiptguard.ui.icons.AppIcons
import com.receiptguard.ui.theme.Dimens
import com.receiptguard.ui.theme.PillShape
import com.receiptguard.ui.theme.DollarAmountStyle

@Composable
fun PurchasesScreen(
    onOpenPurchase: (Long) -> Unit,
    onAddPurchase: () -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: PurchasesViewModel = hiltViewModel(),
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
                    text = "${state.total} protected items",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "Purchases",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            com.receiptguard.ui.components.RoundIconButton(
                icon = AppIcons.settings,
                label = "Settings",
                onClick = onOpenSettings,
            )
        }

        SearchField(
            query = state.filters.query,
            onQueryChange = viewModel::setQuery,
        )

        CategoryChips(
            categories = state.categories,
            selectedId = state.filters.categoryId,
            onSelect = viewModel::setCategory,
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.pageMargin, vertical = Dimens.gutterSm),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (state.rows.size == 1) "Showing 1 purchase" else "Showing ${state.rows.size} purchases",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SortMenu(sort = state.filters.sort, onSort = viewModel::setSort)
        }

        if (state.rows.isEmpty() && !state.loading) {
            if (state.total == 0) {
                EmptyState(
                    icon = AppIcons.purchases,
                    title = "No purchases yet",
                    message = "Add a receipt and ReceiptGuard will watch the return window and warranty for you.",
                    actionLabel = "Add purchase",
                    onAction = onAddPurchase,
                )
            } else {
                EmptyState(
                    icon = AppIcons.search,
                    title = "Nothing matches",
                    message = "Try a different store, product or serial number.",
                    actionLabel = "Clear filters",
                    onAction = {
                        viewModel.setQuery("")
                        viewModel.setCategory(null)
                    },
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(
                    start = Dimens.pageMargin,
                    end = Dimens.pageMargin,
                    top = Dimens.gutterXs,
                    bottom = 120.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(Dimens.gutterMd),
            ) {
                items(state.rows, key = { it.purchase.id }) { row ->
                    PurchaseCard(row = row, onClick = { onOpenPurchase(row.purchase.id) })
                }
            }
        }
    }
}

@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.pageMargin),
        placeholder = { Text("Search product, store, or serial...") },
        leadingIcon = { Icon(AppIcons.search, contentDescription = null, modifier = Modifier.size(20.dp)) },
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        keyboardOptions = KeyboardOptions.Default,
    )
}

@Composable
private fun CategoryChips(
    categories: List<com.receiptguard.data.db.entity.CategoryEntity>,
    selectedId: Long?,
    onSelect: (Long?) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = Dimens.pageMargin, vertical = Dimens.gutterSm),
        horizontalArrangement = Arrangement.spacedBy(Dimens.gutterSm),
    ) {
        CategoryChip(label = "All", selected = selectedId == null, onClick = { onSelect(null) })
        categories.forEach { category ->
            CategoryChip(
                label = category.name,
                selected = selectedId == category.id,
                onClick = { onSelect(if (selectedId == category.id) null else category.id) },
            )
        }
    }
}

@Composable
private fun CategoryChip(label: String, selected: Boolean, onClick: () -> Unit) {
    SelectablePill(label = label, selected = selected, onClick = onClick)
}

@Composable
private fun SortMenu(sort: PurchasesViewModel.Sort, onSort: (PurchasesViewModel.Sort) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Surface(
            onClick = { expanded = true },
            shape = PillShape,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            contentColor = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.heightIn(min = 36.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = Dimens.gutterMd, vertical = Dimens.gutterXs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.gutterXs),
            ) {
                Icon(AppIcons.schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                Text(
                    text = when (sort) {
                        PurchasesViewModel.Sort.Newest -> "Newest first"
                        PurchasesViewModel.Sort.HighestValue -> "Highest value"
                        PurchasesViewModel.Sort.ExpiringSoon -> "Expiring soon"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            PurchasesViewModel.Sort.entries.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Text(
                            when (option) {
                                PurchasesViewModel.Sort.Newest -> "Newest first"
                                PurchasesViewModel.Sort.HighestValue -> "Highest value"
                                PurchasesViewModel.Sort.ExpiringSoon -> "Expiring soon"
                            },
                        )
                    },
                    onClick = {
                        onSort(option)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
private fun PurchaseCard(row: PurchaseSummary, onClick: () -> Unit) {
    val purchase = row.purchase
    ElevatedCard(onClick = onClick) {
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
                Avatar(
                    initials = initialsOf(purchase.merchantName.ifBlank { purchase.title }),
                    seed = purchase.merchantName.ifBlank { purchase.title },
                )
                Column(verticalArrangement = Arrangement.spacedBy(Dimens.gutterXs)) {
                    // A receipt of several products reads as its store, not as one of its products.
                    Text(
                        text = if (row.itemCount > 1 && purchase.merchantName.isNotBlank()) {
                            purchase.merchantName
                        } else {
                            purchase.title
                        },
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = listOf(purchase.merchantName, Dates.format(purchase.purchaseDate))
                            .filter { it.isNotBlank() }
                            .joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    // One receipt can hold several products: they are listed here, not hidden.
                    if (row.itemCount > 1) {
                        Text(
                            text = "${row.itemCount} products · ${row.itemNames.orEmpty()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Spacer(Modifier.width(Dimens.gutterSm))
            AmountText(
                amountMinor = purchase.totalAmountMinor,
                currencyCode = purchase.currencyCode,
                style = DollarAmountStyle,
            )
        }

        Spacer(Modifier.height(Dimens.gutterMd))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
        Spacer(Modifier.height(Dimens.gutterSm))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            when {
                row.openClaims > 0 -> StatusPill(
                    text = "Claim in review",
                    tone = PillTone.Neutral,
                    icon = AppIcons.claims,
                )
                row.warrantyEnd != null -> StatusPill(
                    text = "Warranty to ${Dates.formatShort(row.warrantyEnd)}",
                    tone = PillTone.Success,
                    icon = AppIcons.verified,
                )
                else -> StatusPill(text = "No warranty", tone = PillTone.Neutral, icon = AppIcons.info)
            }

            ReturnWindowLabel(row = row)
        }
    }
}

@Composable
private fun ReturnWindowLabel(row: PurchaseSummary) {
    val due = row.nextReturnDue
    if (due == null) {
        Text(
            text = "Return closed",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.outline,
        )
        return
    }
    val days = java.time.temporal.ChronoUnit.DAYS.between(java.time.LocalDate.now(), due)
    when {
        days < 0 -> Text(
            text = "Return closed",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.outline,
        )
        days <= 7 -> StatusPill(text = "Return ${Dates.countdown(due)}", tone = PillTone.Warning)
        else -> Text(
            text = "Return ${Dates.countdown(due)}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
