package com.receiptguard.ui.screens.deadlines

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.receiptguard.domain.model.DeadlineType
import com.receiptguard.ui.components.DateField
import com.receiptguard.ui.components.EmptyState
import com.receiptguard.ui.components.PillTone
import com.receiptguard.ui.components.PrimaryButton
import com.receiptguard.ui.components.StatusPill
import com.receiptguard.ui.icons.AppIcons
import com.receiptguard.ui.theme.Dimens
import com.receiptguard.ui.theme.PillShape
import com.receiptguard.ui.theme.extended
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeadlinesScreen(
    onOpenPurchase: (Long) -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: DeadlinesViewModel = hiltViewModel(),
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
                    text = if (state.activeCount == 1) "1 active deadline" else "${state.activeCount} active deadlines",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text("Deadlines", style = MaterialTheme.typography.headlineMedium)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.gutterSm)) {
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
                        Text("New", style = MaterialTheme.typography.labelMedium)
                    }
                }
                com.receiptguard.ui.components.RoundIconButton(
                    icon = AppIcons.settings,
                    label = "Settings",
                    onClick = onOpenSettings,
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = Dimens.pageMargin, vertical = Dimens.gutterSm),
            horizontalArrangement = Arrangement.spacedBy(Dimens.gutterSm),
        ) {
            DeadlinesViewModel.Filter.entries.forEach { option ->
                val selected = state.filter == option
                Surface(
                    onClick = { viewModel.setFilter(option) },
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
                        Text(option.label, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        if (state.groups.isEmpty() && !state.loading) {
            EmptyState(
                icon = AppIcons.deadlines,
                title = "No deadlines to watch",
                message = "Add a purchase with a return window or warranty and it will show up here.",
                actionLabel = "Add a deadline",
                onAction = viewModel::openSheet,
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
                verticalArrangement = Arrangement.spacedBy(Dimens.gutterLg),
            ) {
                state.groups.forEach { group ->
                    item(key = "header-${group.label}") {
                        Text(
                            text = group.label,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (group.overdue) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                        )
                    }
                    items(group.items, key = { it.deadline.id }) { item ->
                        DeadlineRow(
                            item = item,
                            onClick = { onOpenPurchase(item.purchaseId) },
                            onHandled = { viewModel.markHandled(item.deadline.id) },
                        )
                    }
                }
            }
        }
    }

    if (state.sheetOpen) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        NewDeadlineSheet(
            purchases = state.purchases,
            onDismiss = viewModel::closeSheet,
            onCreate = viewModel::createDeadline,
            sheetState = sheetState,
        )
    }
}

@Composable
private fun DeadlineRow(
    item: DeadlinesViewModel.Item,
    onClick: () -> Unit,
    onHandled: () -> Unit,
) {
    val tone = when {
        item.days < 0 -> PillTone.Urgent
        item.days <= 3 -> PillTone.Warning
        item.days <= 7 -> PillTone.Warning
        else -> PillTone.Neutral
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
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
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = listOf(
                        item.deadline.type.label,
                        Dates.format(item.deadline.dueDate),
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(Dimens.gutterSm))
            StatusPill(text = Dates.countdown(item.deadline.dueDate), tone = tone)
            IconButton(onClick = onHandled) {
                Icon(
                    AppIcons.check,
                    contentDescription = "Mark handled",
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.extended.success,
                )
            }
        }
    }
}

@Composable
private fun NewDeadlineSheet(
    purchases: List<PurchaseEntity>,
    onDismiss: () -> Unit,
    onCreate: (Long, DeadlineType, LocalDate, String) -> Unit,
    sheetState: androidx.compose.material3.SheetState,
) {
    var selectedPurchase by remember { mutableStateOf(purchases.firstOrNull()) }
    var type by remember { mutableStateOf(DeadlineType.CUSTOM) }
    var dueDate by remember { mutableStateOf<LocalDate?>(LocalDate.now().plusDays(14)) }
    var notes by remember { mutableStateOf("") }
    var purchaseMenu by remember { mutableStateOf(false) }
    var typeMenu by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier.padding(Dimens.gutterXl),
            verticalArrangement = Arrangement.spacedBy(Dimens.gutterMd),
        ) {
            Text("New deadline", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Deadlines belong to a purchase so reminders can name it.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            PickerRow(
                label = "Purchase",
                value = selectedPurchase?.title ?: "Choose a purchase",
                expanded = purchaseMenu,
                onExpand = { purchaseMenu = true },
                onDismiss = { purchaseMenu = false },
                options = purchases.map { it.id to it.title },
                onSelect = { id -> selectedPurchase = purchases.firstOrNull { it.id == id } },
            )

            PickerRow(
                label = "Type",
                value = type.label,
                expanded = typeMenu,
                onExpand = { typeMenu = true },
                onDismiss = { typeMenu = false },
                options = DeadlineType.entries.map { it.name to it.label },
                onSelect = { name -> type = DeadlineType.entries.first { it.name == name } },
            )

            DateField(
                label = "Due date",
                date = dueDate,
                onDateChange = { dueDate = it },
                clearable = false,
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes") },
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
            )

            PrimaryButton(
                label = "Save deadline",
                onClick = {
                    val purchase = selectedPurchase ?: return@PrimaryButton
                    val date = dueDate ?: return@PrimaryButton
                    onCreate(purchase.id, type, date, notes)
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = selectedPurchase != null && dueDate != null,
            )
            Spacer(Modifier.height(Dimens.gutterLg))
        }
    }
}

@Composable
private fun PickerRow(
    label: String,
    value: String,
    expanded: Boolean,
    onExpand: () -> Unit,
    onDismiss: () -> Unit,
    options: List<Pair<Any, String>>,
    onSelect: (Any) -> Unit,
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
                options.forEach { (key, text) ->
                    DropdownMenuItem(
                        text = { Text(text) },
                        onClick = {
                            onSelect(key)
                            onDismiss()
                        },
                    )
                }
            }
        }
    }
}
