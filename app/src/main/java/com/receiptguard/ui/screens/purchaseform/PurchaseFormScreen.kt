package com.receiptguard.ui.screens.purchaseform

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.receiptguard.ui.components.CURRENCY_CHOICES
import com.receiptguard.ui.components.DateField
import com.receiptguard.ui.components.ElevatedCard
import com.receiptguard.ui.components.FormField
import com.receiptguard.ui.components.IconBubble
import com.receiptguard.ui.components.PillTone
import com.receiptguard.ui.components.PrimaryButton
import com.receiptguard.ui.components.ScreenHeader
import com.receiptguard.ui.components.SecondaryButton
import com.receiptguard.ui.components.StatusPill
import com.receiptguard.ui.icons.AppIcons
import com.receiptguard.ui.theme.Dimens
import com.receiptguard.ui.theme.PillShape
import com.receiptguard.ui.theme.extended

@Composable
fun PurchaseFormScreen(
    onBack: () -> Unit,
    onSaved: (Long) -> Unit,
    onOpenPurchase: (Long) -> Unit,
    viewModel: PurchaseFormViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.savedId) {
        state.savedId?.let(onSaved)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = if (state.isEditing) "Edit purchase" else "New purchase",
            onBack = onBack,
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.pageMargin),
            verticalArrangement = Arrangement.spacedBy(Dimens.gutterLg),
        ) {
            if (state.error != null) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(Dimens.gutterLg),
                        horizontalArrangement = Arrangement.spacedBy(Dimens.gutterSm),
                    ) {
                        Icon(AppIcons.warning, contentDescription = null, modifier = Modifier.size(20.dp))
                        Text(state.error ?: "", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            ElevatedCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(Dimens.gutterLg)) {
                Column(verticalArrangement = Arrangement.spacedBy(Dimens.gutterMd)) {
                    Text("What you bought", style = MaterialTheme.typography.titleMedium)
                    FormField(
                        label = "Products name",
                        value = state.title,
                        onValueChange = viewModel::setTitle,
                        placeholder = "Sony WH-1000XM5",
                        modifier = Modifier.fillMaxWidth(),
                    )
                    FormField(
                        label = "Store",
                        value = state.merchant,
                        onValueChange = viewModel::setMerchant,
                        placeholder = "Best Buy",
                        modifier = Modifier.fillMaxWidth(),
                    )
                    DateField(
                        label = "Purchase date",
                        date = state.purchaseDate,
                        onDateChange = { it?.let(viewModel::setPurchaseDate) },
                        clearable = false,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(Dimens.gutterSm),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        FormField(
                            label = "Amount",
                            value = state.amountText,
                            onValueChange = viewModel::setAmount,
                            placeholder = "349.99",
                            keyboardType = KeyboardType.Decimal,
                            modifier = Modifier.weight(1f),
                        )
                        // The currency is a labelled field of the same height, so "USD" is
                        // centred on the amount's line instead of sitting below it.
                        CurrencyPicker(
                            currency = state.currency,
                            onCurrency = viewModel::setCurrency,
                        )
                    }
                    CategoryPicker(
                        categories = state.categories,
                        selectedId = state.categoryId,
                        onSelect = viewModel::setCategory,
                    )
                }
            }

            ElevatedCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(Dimens.gutterLg)) {
                Column(verticalArrangement = Arrangement.spacedBy(Dimens.gutterMd)) {
                    Text("Protection", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Set these and ReceiptGuard will remind you before each one closes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    DateField(
                        label = "Return window ends",
                        date = state.returnDate,
                        onDateChange = viewModel::setReturnDate,
                        clearable = true,
                    )
                    DateField(
                        label = "Warranty ends",
                        date = state.warrantyEndDate,
                        onDateChange = viewModel::setWarrantyEnd,
                        clearable = true,
                    )
                }
            }

            ElevatedCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(Dimens.gutterLg)) {
                Column(verticalArrangement = Arrangement.spacedBy(Dimens.gutterMd)) {
                    Text("Item details", style = MaterialTheme.typography.titleMedium)
                    FormField(
                        label = "Serial number",
                        value = state.serialNumber,
                        onValueChange = viewModel::setSerial,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    FormField(
                        label = "Order number",
                        value = state.orderNumber,
                        onValueChange = viewModel::setOrderNumber,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    FormField(
                        label = "Notes",
                        value = state.notes,
                        onValueChange = viewModel::setNotes,
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 4,
                    )
                }
            }

            ElevatedCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(Dimens.gutterLg)) {
                Column(verticalArrangement = Arrangement.spacedBy(Dimens.gutterMd)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Items", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Add each line if you want to track them",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    state.items.forEach { item ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(Dimens.gutterSm),
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            FormField(
                                label = "Item",
                                value = item.name,
                                onValueChange = { viewModel.updateItem(item.key, it, item.amountText) },
                                modifier = Modifier.weight(1f),
                            )
                            FormField(
                                label = "Price",
                                value = item.amountText,
                                onValueChange = { viewModel.updateItem(item.key, item.name, it) },
                                keyboardType = KeyboardType.Decimal,
                                modifier = Modifier.width(104.dp),
                            )
                            IconButton(onClick = { viewModel.removeItem(item.key) }) {
                                Icon(AppIcons.delete, contentDescription = "Remove item")
                            }
                        }
                    }
                    Surface(
                        onClick = viewModel::addItem,
                        shape = PillShape,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        contentColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.height(40.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = Dimens.gutterLg),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Dimens.gutterXs),
                        ) {
                            Icon(AppIcons.add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text("Add item", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            // Nothing has been saved yet: the same receipt may already be in the vault, and the
            // three answers are the user's — open it, keep this one too, or change this one.
            if (state.duplicateOfId != null) {
                ElevatedCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(Dimens.gutterLg)) {
                    Column(verticalArrangement = Arrangement.spacedBy(Dimens.gutterMd)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(Dimens.gutterMd),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconBubble(
                                icon = AppIcons.verified,
                                container = MaterialTheme.extended.warningContainer,
                                content = MaterialTheme.extended.onWarningContainer,
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(Dimens.gutterXs)) {
                                Text("Already in your vault", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "This looks like \"${state.duplicateTitle.orEmpty()}\". " +
                                        "Nothing new has been saved yet.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        PrimaryButton(
                            label = "Open the saved receipt",
                            onClick = { state.duplicateOfId?.let(onOpenPurchase) },
                            icon = AppIcons.chevronRight,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.gutterSm)) {
                            SecondaryButton(
                                label = "Save it anyway",
                                onClick = viewModel::saveDuplicateAnyway,
                                modifier = Modifier.weight(1f),
                            )
                            SecondaryButton(
                                label = "Don't add it",
                                onClick = viewModel::dismissDuplicate,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            PrimaryButton(
                label = if (state.isEditing) "Save changes" else "Save purchase",
                onClick = viewModel::requestSave,
                modifier = Modifier.fillMaxWidth(),
                icon = AppIcons.save,
                enabled = !state.saving,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
            ) {
                StatusPill(text = "Saved on this device only", tone = PillTone.Success, icon = AppIcons.lock)
            }

            Spacer(Modifier.height(Dimens.section))
        }
    }
}

@Composable
private fun CurrencyPicker(currency: String, onCurrency: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier.width(92.dp),
        verticalArrangement = Arrangement.spacedBy(Dimens.gutterXs),
    ) {
        Text(
            text = "Currency",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
        Box {
            Surface(
                onClick = { expanded = true },
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                contentColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 40.dp)
                        .padding(horizontal = Dimens.gutterMd),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(currency, style = MaterialTheme.typography.bodyMedium)
                    Icon(
                        AppIcons.chevronRight,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = MaterialTheme.colorScheme.outline,
                    )
                }
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                CURRENCY_CHOICES.forEach { code ->
                    DropdownMenuItem(
                        text = { Text(code) },
                        onClick = {
                            onCurrency(code)
                            expanded = false
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryPicker(
    categories: List<com.receiptguard.data.db.entity.CategoryEntity>,
    selectedId: Long?,
    onSelect: (Long?) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val selected = categories.firstOrNull { it.id == selectedId }
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.gutterXs)) {
        Text(
            "Category",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Box {
            Surface(
                onClick = { expanded = true },
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceContainer,
                contentColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(Dimens.gutterLg),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        selected?.name ?: "No category",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Icon(AppIcons.chevronRight, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                DropdownMenuItem(
                    text = { Text("No category") },
                    onClick = {
                        onSelect(null)
                        expanded = false
                    },
                )
                HorizontalDivider()
                categories.forEach { category ->
                    DropdownMenuItem(
                        text = { Text(category.name) },
                        onClick = {
                            onSelect(category.id)
                            expanded = false
                        },
                    )
                }
            }
        }
    }
}
