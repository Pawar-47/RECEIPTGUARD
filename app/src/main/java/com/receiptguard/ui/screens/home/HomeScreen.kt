package com.receiptguard.ui.screens.home

import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.receiptguard.core.util.Dates
import com.receiptguard.core.util.Money
import com.receiptguard.data.db.entity.PurchaseEntity
import com.receiptguard.domain.model.DeadlineType
import com.receiptguard.ui.components.EmptyState
import com.receiptguard.ui.components.RoundIconButton
import com.receiptguard.ui.components.StatusPill
import com.receiptguard.ui.components.deadlineTone
import com.receiptguard.ui.components.initialsOf
import com.receiptguard.ui.icons.AppIcons
import com.receiptguard.ui.theme.Dimens
import com.receiptguard.ui.theme.extended

@Composable
fun HomeScreen(
    onAddPurchase: () -> Unit,
    onOpenPurchase: (Long) -> Unit,
    onOpenPurchases: () -> Unit,
    onOpenDeadlines: (String?) -> Unit,
    onOpenClaims: () -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val latest = state.recent.firstOrNull()?.purchase

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        HomeHeader(onOpenSettings = onOpenSettings)

        if (state.isEmpty && !state.loading) {
            EmptyState(
                icon = AppIcons.shield,
                title = "Your vault is ready",
                message = "Scan your first receipt or import a PDF to track return deadlines and warranties offline.",
                actionLabel = "Scan first receipt",
                onAction = onAddPurchase,
            )
        } else {
            Column(
                modifier = Modifier.padding(
                    start = Dimens.pageMargin,
                    end = Dimens.pageMargin,
                    top = Dimens.gutterSm,
                    bottom = Dimens.section,
                ),
                verticalArrangement = Arrangement.spacedBy(Dimens.gutterXl),
            ) {
                // Every part of the summary is its own way in: the value opens the vault and
                // each count opens the screen that holds those records.
                ProtectedValueCard(
                    state = state,
                    latest = latest,
                    onOpenLatest = { latest?.let { onOpenPurchase(it.id) } },
                    onOpenValue = onOpenPurchases,
                    onOpenDeadlines = onOpenDeadlines,
                    onOpenClaims = onOpenClaims,
                )

                NeedsAttention(
                    items = state.attention,
                    count = state.attentionCount,
                    onOpenPurchase = onOpenPurchase,
                    onOpenAll = { onOpenDeadlines(null) },
                )

                RecentPurchases(
                    purchases = state.recent,
                    count = state.purchaseCount,
                    onOpenPurchase = onOpenPurchase,
                    onOpenAll = onOpenPurchases,
                )
            }
        }
    }
}

@Composable
private fun HomeHeader(onOpenSettings: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.pageMargin, vertical = Dimens.gutterLg),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.gutterSm),
        ) {
            Surface(
                shape = CircleShape,
                // Graphite and silver: the shield marks the vault, it is not a status.
                color = MaterialTheme.colorScheme.inverseSurface,
                contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                modifier = Modifier.size(32.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(AppIcons.shield, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
            Text(
                text = "Protection",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.gutterSm),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.border(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant,
                    CircleShape,
                ),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = Dimens.gutterMd, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        AppIcons.verified,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "On this device",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            RoundIconButton(
                icon = AppIcons.settings,
                label = "Settings",
                onClick = onOpenSettings,
            )
        }
    }
}

@Composable
private fun ProtectedValueCard(
    state: HomeViewModel.UiState,
    latest: PurchaseEntity?,
    onOpenLatest: () -> Unit,
    onOpenValue: () -> Unit,
    onOpenDeadlines: (String?) -> Unit,
    onOpenClaims: () -> Unit,
) {
    CardShell(onClick = onOpenValue) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Protected value",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = Money.format(state.protectedMinor, state.currency),
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            if (latest != null) {
                Surface(
                    onClick = onOpenLatest,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(AppIcons.purchases, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("Latest receipt", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(Dimens.gutterSm)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.gutterSm)) {
                MetricTile(
                    value = "${state.purchaseCount}",
                    label = "Purchases",
                    icon = AppIcons.purchases,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenValue,
                )
                MetricTile(
                    value = "${state.warrantyCount}",
                    label = "Warranties",
                    icon = AppIcons.verified,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    onClick = { onOpenDeadlines("WARRANTIES") },
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.gutterSm)) {
                MetricTile(
                    value = "${state.returnCount}",
                    label = "Return windows",
                    icon = AppIcons.deadlines,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    onClick = { onOpenDeadlines("RETURNS") },
                )
                MetricTile(
                    value = "${state.openClaimCount}",
                    label = "Open claims",
                    icon = AppIcons.claims,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenClaims,
                )
            }
        }
    }
}

/** One metric of the summary: its icon, count and label on a quiet tonal tile. */
@Composable
private fun MetricTile(
    value: String,
    label: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val body: @Composable () -> Unit = {
        Column(
            modifier = Modifier.padding(horizontal = Dimens.gutterMd, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(Dimens.gutterXs),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = tint)
                Text(value, style = MaterialTheme.typography.titleLarge)
            }
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) { body() }
    } else {
        Surface(
            modifier = modifier,
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) { body() }
    }
}

@Composable
private fun NeedsAttention(
    items: List<HomeViewModel.AttentionItem>,
    count: Int,
    onOpenPurchase: (Long) -> Unit,
    onOpenAll: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.gutterSm)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Needs attention",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            // A count is information, not a status: only "All clear" carries a colour.
            Surface(
                onClick = onOpenAll,
                shape = CircleShape,
                color = if (items.isEmpty()) {
                    MaterialTheme.extended.successContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainer
                },
                contentColor = if (items.isEmpty()) {
                    MaterialTheme.extended.onSuccessContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            ) {
                Text(
                    text = if (items.isEmpty()) {
                        "All clear"
                    } else if (count == 1) {
                        "1 purchase"
                    } else {
                        "$count purchases"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
                )
            }
        }

        if (items.isEmpty()) {
            CardShell {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Dimens.gutterMd),
                ) {
                    RoundIconTile(icon = AppIcons.checkCircle, tint = MaterialTheme.extended.success)
                    Column {
                        Text("Nothing urgent", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "No deadlines are closing in the next 45 days.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else {
            items.forEach { item ->
                AttentionCard(item = item, onClick = { onOpenPurchase(item.purchaseId) })
            }
        }
    }
}

@Composable
private fun AttentionCard(item: HomeViewModel.AttentionItem, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(Dimens.gutterLg),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(Dimens.gutterLg)),
    ) {
        Column(
            modifier = Modifier.padding(Dimens.gutterLg),
            verticalArrangement = Arrangement.spacedBy(Dimens.gutterMd),
        ) {
            // The store is the title, because this card is one receipt: its products are
            // listed underneath and the dates below belong to the receipt they were read from.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Dimens.gutterMd),
                verticalAlignment = Alignment.Top,
            ) {
                InitialsTile(
                    initials = initialsOf(item.merchant.ifBlank { item.title }),
                    seed = item.merchant.ifBlank { item.title },
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = item.merchant.ifBlank { item.title },
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = listOf(
                            Dates.format(item.purchaseDate),
                            item.reference.takeIf { it.isNotBlank() }?.let { "#$it" }.orEmpty(),
                        ).filter { it.isNotBlank() }.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // One receipt, one transaction: its products are named here without their prices
            // and without the total, because this section is about what closes, not what it cost.
            if (item.products.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(Dimens.gutterXs)) {
                    Text(
                        text = if (item.products.size == 1) {
                            "On this receipt"
                        } else {
                            "${item.products.size} products on this receipt"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    item.products.take(4).forEach { product ->
                        Text(
                            text = if (product.quantity > 1.0) {
                                "${quantityText(product.quantity)} × ${product.name}"
                            } else {
                                product.name
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (item.products.size > 4) {
                        Text(
                            text = "+${item.products.size - 4} more on this receipt",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Return and warranty are counted apart: each row carries its own date and colour.
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                contentColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(Dimens.gutterMd),
                    verticalArrangement = Arrangement.spacedBy(Dimens.gutterSm),
                ) {
                    item.alerts.forEachIndexed { index, alert ->
                        if (index > 0) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp),
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.outlineVariant,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {}
                            }
                        }
                        DeadlineRow(alert = alert)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (item.alerts.size == 1) {
                        "1 deadline on this receipt"
                    } else {
                        "${item.alerts.size} deadlines on this receipt"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Dimens.gutterXs),
                ) {
                    Icon(
                        AppIcons.purchases,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "View receipt",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun DeadlineRow(alert: HomeViewModel.AttentionAlert) {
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
                deadlineIcon(alert.type),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = deadlineLabel(alert),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(Dimens.gutterSm))
        StatusPill(
            text = Dates.countdownShort(alert.dueDate),
            tone = deadlineTone(alert.daysLeft),
        )
    }
}

@Composable
private fun RecentPurchases(
    purchases: List<HomeViewModel.RecentPurchase>,
    count: Int,
    onOpenPurchase: (Long) -> Unit,
    onOpenAll: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.gutterSm)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Recent purchases",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Surface(
                onClick = onOpenAll,
                color = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.primary,
                shape = CircleShape,
            ) {
                Text(
                    text = "See all ($count)",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(horizontal = Dimens.gutterSm, vertical = Dimens.gutterXs),
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(Dimens.gutterLg),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            contentColor = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(Dimens.gutterLg)),
        ) {
            Column {
                purchases.forEachIndexed { index, purchase ->
                    if (index > 0) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant,
                            modifier = Modifier.padding(horizontal = Dimens.gutterMd),
                        )
                    }
                    RecentPurchaseRow(
                        purchase = purchase.purchase,
                        products = purchase.products,
                        onClick = { onOpenPurchase(purchase.purchase.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun RecentPurchaseRow(
    purchase: PurchaseEntity,
    products: List<HomeViewModel.ProductLine>,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        color = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimens.gutterMd),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(Dimens.gutterMd),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RoundIconTile(icon = AppIcons.purchases, tint = MaterialTheme.colorScheme.primary)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = purchase.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        // A receipt of three products reads as one purchase with three.
                        text = listOf(
                            if (products.size > 1) "${products.size} products" else "",
                            purchase.merchantName,
                            Dates.format(purchase.purchaseDate),
                        ).filter { it.isNotBlank() }.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.gutterXs),
            ) {
                Text(
                    text = Money.format(purchase.totalAmountMinor, purchase.currencyCode),
                    style = MaterialTheme.typography.titleMedium,
                )
                Icon(
                    AppIcons.chevronRight,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.outline,
                )
            }
        }
    }
}

/** The white, outlined card that carries the home sections. */
@Composable
private fun CardShell(
    onClick: (() -> Unit)? = null,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    val modifier = Modifier
        .fillMaxWidth()
        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
    val body: @Composable () -> Unit = {
        Column(
            modifier = Modifier.padding(Dimens.gutterLg),
            verticalArrangement = Arrangement.spacedBy(Dimens.gutterMd),
            content = content,
        )
    }
    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = shape,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            contentColor = MaterialTheme.colorScheme.onSurface,
            modifier = modifier,
        ) { body() }
    } else {
        Surface(
            shape = shape,
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            contentColor = MaterialTheme.colorScheme.onSurface,
            modifier = modifier,
        ) { body() }
    }
}

@Composable
private fun InitialsTile(initials: String, seed: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(40.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(text = initials, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun RoundIconTile(icon: ImageVector, tint: Color) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        contentColor = tint,
        modifier = Modifier.size(40.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
        }
    }
}

/** "Return by Dec 18" and "Warranty to Nov 18, 2028" say what the date is for. */
private fun deadlineLabel(alert: HomeViewModel.AttentionAlert): String = when (alert.type) {
    DeadlineType.RETURN -> "Return by ${Dates.formatShort(alert.dueDate)}"
    DeadlineType.WARRANTY, DeadlineType.EXTENDED_WARRANTY ->
        "Warranty to ${Dates.formatShort(alert.dueDate)}"
    else -> "${alert.type.label} · ${Dates.formatShort(alert.dueDate)}"
}

private fun deadlineIcon(type: DeadlineType): ImageVector = when (type) {
    DeadlineType.RETURN -> AppIcons.schedule
    DeadlineType.WARRANTY, DeadlineType.EXTENDED_WARRANTY -> AppIcons.verified
    DeadlineType.REPAIR -> AppIcons.claims
    DeadlineType.REPLACEMENT -> AppIcons.restore
    DeadlineType.SUBSCRIPTION_RENEWAL -> AppIcons.notifications
    DeadlineType.MAINTENANCE -> AppIcons.tune
    DeadlineType.CUSTOM -> AppIcons.calendar
}

/** "1", "2", "1.5": a whole quantity carries no decimal point. */
private fun quantityText(quantity: Double): String =
    if (quantity % 1.0 == 0.0) quantity.toLong().toString() else quantity.toString()
