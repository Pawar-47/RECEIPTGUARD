package com.receiptguard.ui.screens.home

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
import com.receiptguard.data.db.entity.ClaimEntity
import com.receiptguard.data.db.entity.PurchaseEntity
import com.receiptguard.domain.model.DeadlineType
import com.receiptguard.ui.components.AmountText
import com.receiptguard.ui.components.Avatar
import com.receiptguard.ui.components.EmptyState
import com.receiptguard.ui.components.ElevatedCard
import com.receiptguard.ui.components.IconBubble
import com.receiptguard.ui.components.IconLabelRow
import com.receiptguard.ui.components.InsetGroup
import com.receiptguard.ui.components.PillTone
import com.receiptguard.ui.components.RoundIconButton
import com.receiptguard.ui.components.SectionHeader
import com.receiptguard.ui.components.StatusPill
import com.receiptguard.ui.components.initialsOf
import com.receiptguard.ui.icons.AppIcons
import com.receiptguard.ui.theme.Dimens
import com.receiptguard.ui.theme.DollarAmountSmallStyle
import com.receiptguard.ui.theme.extended

@Composable
fun HomeScreen(
    onAddPurchase: () -> Unit,
    onOpenPurchase: (Long) -> Unit,
    onOpenDeadlines: () -> Unit,
    onOpenClaims: () -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        HomeHeader(
            state = state,
            onOpenSettings = onOpenSettings,
        )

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
                    top = Dimens.gutterMd,
                    bottom = Dimens.section,
                ),
                verticalArrangement = Arrangement.spacedBy(Dimens.section),
            ) {
                ProtectionOverview(state = state)
                NeedsAttention(
                    items = state.attention,
                    count = state.attentionCount,
                    onOpenPurchase = onOpenPurchase,
                    onOpenAll = onOpenDeadlines,
                )
                if (state.activeClaims.isNotEmpty()) {
                    ActiveClaims(
                        claims = state.activeClaims,
                        count = state.openClaimCount,
                        onOpenAll = onOpenClaims,
                    )
                }
                RecentPurchases(
                    purchases = state.recent,
                    count = state.purchaseCount,
                    onOpenPurchase = onOpenPurchase,
                )
            }
        }
    }
}

@Composable
private fun HomeHeader(state: HomeViewModel.UiState, onOpenSettings: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.pageMargin, vertical = Dimens.gutterSm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.gutterXs),
            ) {
                Icon(
                    AppIcons.lock,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.secondary,
                )
                Text(
                    text = "Local vault · ${state.purchaseCount} items",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
            Text(
                text = if (state.userName.isBlank()) "Hi there" else "Hi, ${state.userName}",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.gutterSm)) {
            RoundIconButton(
                icon = AppIcons.settings,
                label = "Settings",
                onClick = onOpenSettings,
            )
        }
    }
}

/**
 * The purchase summary, in the same card the rest of the app uses: an elevated surface,
 * a tinted icon, the amount in the foreground and one plain line of counts. No gradient and
 * no saturated block, so it reads as a summary rather than as an announcement.
 */
@Composable
private fun ProtectionOverview(state: HomeViewModel.UiState) {
    ElevatedCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(Dimens.gutterLg)) {
        Column(verticalArrangement = Arrangement.spacedBy(Dimens.gutterMd)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Dimens.gutterMd),
                ) {
                    IconBubble(
                        icon = AppIcons.shield,
                        container = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                        content = MaterialTheme.colorScheme.primary,
                        size = 44.dp,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(Dimens.gutterXs)) {
                        Text(
                            text = "Protected value",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = Money.format(state.protectedMinor, state.currency),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (state.mixedCurrencies) {
                            Text(
                                text = "Includes other currencies",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                IconLabelRow(
                    icon = AppIcons.verified,
                    text = "On this device",
                    tint = MaterialTheme.extended.success,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(Dimens.gutterSm)) {
                Row(horizontalArrangement = Arrangement.spacedBy(Dimens.gutterSm)) {
                    SummaryTile(
                        value = "${state.purchaseCount}",
                        label = "Purchases",
                        icon = AppIcons.purchases,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                    )
                    SummaryTile(
                        value = "${state.warrantyCount}",
                        label = "Warranties",
                        icon = AppIcons.verified,
                        tint = MaterialTheme.extended.success,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(Dimens.gutterSm)) {
                    SummaryTile(
                        value = "${state.returnCount}",
                        label = "Return windows",
                        icon = AppIcons.deadlines,
                        tint = MaterialTheme.extended.warning,
                        modifier = Modifier.weight(1f),
                    )
                    SummaryTile(
                        value = "${state.openClaimCount}",
                        label = "Open claims",
                        icon = AppIcons.claims,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

/** One count of the summary: its own softly tinted tile, icon, value and label. */
@Composable
private fun SummaryTile(
    value: String,
    label: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = tint.copy(alpha = 0.10f),
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            modifier = Modifier.padding(Dimens.gutterMd),
            verticalArrangement = Arrangement.spacedBy(Dimens.gutterXs),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Dimens.gutterXs),
            ) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp), tint = tint)
                Text(value, style = MaterialTheme.typography.titleMedium)
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun NeedsAttention(
    items: List<HomeViewModel.AttentionItem>,
    count: Int,
    onOpenPurchase: (Long) -> Unit,
    onOpenAll: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.gutterMd)) {
        SectionHeader(
            title = "Needs attention",
            trailing = when {
                items.isEmpty() -> "All clear"
                count == 1 -> "1 purchase"
                else -> "$count purchases"
            },
            onTrailingClick = if (items.isEmpty()) null else onOpenAll,
        )
        if (items.isEmpty()) {
            ElevatedCard {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Dimens.gutterMd),
                ) {
                    IconBubble(
                        icon = AppIcons.checkCircle,
                        container = MaterialTheme.extended.successContainer,
                        content = MaterialTheme.extended.onSuccessContainer,
                    )
                    Column {
                        Text("Nothing urgent", style = MaterialTheme.typography.titleSmall)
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

/**
 * One purchase, every alert it carries. A return window and a warranty for the same product
 * used to arrive as two identical-looking cards; they now share the card of their purchase
 * and each keeps its own countdown.
 */
@Composable
private fun AttentionCard(item: HomeViewModel.AttentionItem, onClick: () -> Unit) {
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
                Avatar(initials = initialsOf(item.title), seed = item.title)
                Column(verticalArrangement = Arrangement.spacedBy(Dimens.gutterXs)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = listOf(item.merchant, Money.format(item.amountMinor, item.currencyCode))
                            .filter { it.isNotBlank() }
                            .joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(Dimens.gutterSm))
            StatusPill(
                text = Dates.countdown(item.dueDate),
                tone = deadlineTone(item.daysLeft),
                icon = AppIcons.schedule,
            )
        }
        Spacer(Modifier.height(Dimens.gutterMd))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
        Spacer(Modifier.height(Dimens.gutterSm))
        Column(verticalArrangement = Arrangement.spacedBy(Dimens.gutterSm)) {
            item.alerts.forEach { alert -> AttentionAlertRow(alert) }
        }
        Spacer(Modifier.height(Dimens.gutterMd))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            Text(
                text = "View receipt",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun AttentionAlertRow(alert: HomeViewModel.AttentionAlert) {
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
                modifier = Modifier.size(16.dp),
                tint = deadlineTint(alert.type),
            )
            Text(
                text = deadlineLabel(alert),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        StatusPill(
            text = Dates.countdownShort(alert.dueDate),
            tone = deadlineTone(alert.daysLeft),
        )
    }
}

/** "Return by Dec 18" and "Warranty to Nov 18, 2028" say what the date is for. */
private fun deadlineLabel(alert: HomeViewModel.AttentionAlert): String = when (alert.type) {
    DeadlineType.RETURN -> "Return by ${Dates.formatShort(alert.dueDate)}"
    DeadlineType.WARRANTY, DeadlineType.EXTENDED_WARRANTY ->
        "Warranty to ${Dates.formatShort(alert.dueDate)}"
    else -> "${alert.type.label} · ${Dates.formatShort(alert.dueDate)}"
}

/** Amber for a return window, the accent for coverage: two kinds, always with their label. */
@Composable
private fun deadlineTint(type: DeadlineType) = when (type) {
    DeadlineType.RETURN -> MaterialTheme.extended.warning
    DeadlineType.WARRANTY, DeadlineType.EXTENDED_WARRANTY -> MaterialTheme.colorScheme.primary
    else -> MaterialTheme.colorScheme.onSurfaceVariant
}

/** Soft green while there is time, amber when it is close, red once it has passed. */
private fun deadlineTone(daysLeft: Long): PillTone = when {
    daysLeft < 0 -> PillTone.Urgent
    daysLeft <= 14 -> PillTone.Warning
    else -> PillTone.Success
}

private fun deadlineIcon(type: DeadlineType): ImageVector = when (type) {
    DeadlineType.RETURN -> AppIcons.schedule
    DeadlineType.WARRANTY, DeadlineType.EXTENDED_WARRANTY -> AppIcons.shield
    DeadlineType.REPAIR -> AppIcons.claims
    DeadlineType.REPLACEMENT -> AppIcons.restore
    DeadlineType.SUBSCRIPTION_RENEWAL -> AppIcons.notifications
    DeadlineType.MAINTENANCE -> AppIcons.tune
    DeadlineType.CUSTOM -> AppIcons.calendar
}

@Composable
private fun ActiveClaims(claims: List<ClaimEntity>, count: Int, onOpenAll: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.gutterMd)) {
        SectionHeader(
            title = "Active claims",
            trailing = if (count == 1) "1 open" else "$count open",
            onTrailingClick = onOpenAll,
        )
        InsetGroup {
            claims.forEach { claim ->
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
                            icon = AppIcons.claims,
                            container = MaterialTheme.colorScheme.surfaceContainer,
                            content = MaterialTheme.colorScheme.onSurface,
                            size = 44.dp,
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(Dimens.gutterXs)) {
                            Text(
                                text = claim.type.label,
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = if (claim.referenceNumber.isBlank()) {
                                    "Opened ${Dates.formatShort(claim.openedDate)}"
                                } else {
                                    "Ref ${claim.referenceNumber}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    StatusPill(text = claim.status.label, tone = PillTone.Neutral)
                }
            }
        }
    }
}

@Composable
private fun RecentPurchases(
    purchases: List<PurchaseEntity>,
    count: Int,
    onOpenPurchase: (Long) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Dimens.gutterMd)) {
        SectionHeader(title = "Recent purchases", trailing = "See all $count")
        InsetGroup {
            purchases.forEachIndexed { index, purchase ->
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
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(Dimens.gutterMd),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        Avatar(initials = initialsOf(purchase.title), seed = purchase.title)
                        Column(verticalArrangement = Arrangement.spacedBy(Dimens.gutterXs)) {
                            Text(
                                text = purchase.title,
                                style = MaterialTheme.typography.titleSmall,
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
                        }
                    }
                    Spacer(Modifier.width(Dimens.gutterSm))
                    AmountText(
                        amountMinor = purchase.totalAmountMinor,
                        currencyCode = purchase.currencyCode,
                        style = DollarAmountSmallStyle,
                    )
                }
            }
            if (purchases.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Dimens.gutterLg),
                ) {
                    Surface(
                        onClick = { onOpenPurchase(purchases.first().id) },
                        color = androidx.compose.ui.graphics.Color.Transparent,
                        contentColor = MaterialTheme.colorScheme.primary,
                    ) {
                        Text("Open latest receipt", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}
