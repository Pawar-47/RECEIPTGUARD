package com.receiptguard.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.receiptguard.core.util.Money
import com.receiptguard.ui.theme.CardShape
import com.receiptguard.ui.theme.Dimens
import com.receiptguard.ui.theme.PillShape
import com.receiptguard.ui.theme.extended
import com.receiptguard.ui.theme.DollarAmountStyle

enum class PillTone { Success, Warning, Attention, Urgent, Expired, Neutral, Accent }

/**
 * How much time a deadline has left, in five steps: plenty is soft green, moderate soft
 * amber, limited soft orange, very little a soft red, and a deadline that has passed a
 * restrained solid red. Return and warranty deadlines are read independently, so a product
 * can have a week left to return it and a year of warranty either way.
 */
fun deadlineTone(daysLeft: Long): PillTone = when {
    daysLeft < 0 -> PillTone.Expired
    daysLeft <= 7 -> PillTone.Urgent
    daysLeft <= 14 -> PillTone.Attention
    daysLeft <= 60 -> PillTone.Warning
    else -> PillTone.Success
}

/**
 * A status chip. Every tone carries an icon and a word, so urgency never depends on
 * colour alone. The label sits on one line, centred, in a chip that is never shorter
 * than a chip with an icon, and it wraps to two lines only when the caller asks for it.
 */
@Composable
fun StatusPill(
    text: String,
    tone: PillTone = PillTone.Neutral,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
) {
    val scheme = MaterialTheme.colorScheme
    val extended = MaterialTheme.extended
    val container: Color
    val content: Color
    when (tone) {
        PillTone.Success -> {
            container = extended.successContainer
            content = extended.onSuccessContainer
        }
        PillTone.Warning -> {
            container = extended.warningContainer
            content = extended.onWarningContainer
        }
        PillTone.Attention -> {
            container = extended.attentionContainer
            content = extended.onAttentionContainer
        }
        PillTone.Urgent -> {
            container = extended.urgentContainer
            content = extended.onUrgentContainer
        }
        // Passed: the only filled red, so a closed deadline is unmistakable and still quiet.
        PillTone.Expired -> {
            container = scheme.error
            content = scheme.onError
        }
        PillTone.Accent -> {
            container = scheme.primary
            content = scheme.onPrimary
        }
        PillTone.Neutral -> {
            container = scheme.surfaceContainer
            content = scheme.onSurfaceVariant
        }
    }
    Surface(color = container, contentColor = content, shape = PillShape, modifier = modifier) {
        Row(
            modifier = Modifier
                .heightIn(min = 24.dp)
                .padding(horizontal = Dimens.gutterSm, vertical = Dimens.gutterXs),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.gutterXs, Alignment.CenterHorizontally),
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                maxLines = maxLines,
                softWrap = maxLines > 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * A chip that can be selected. Every chip in a group carries the same height and the
 * same centred single line, so a long label shortens with an ellipsis rather than
 * distorting the chip or moving the label inside it.
 */
@Composable
fun SelectablePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = PillShape,
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
        contentColor = if (selected) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier
                .heightIn(min = 36.dp)
                .widthIn(min = 36.dp)
                .padding(horizontal = Dimens.gutterMd, vertical = Dimens.gutterSm),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/** The canonical card: raised off the grouped background with a soft ambient shadow. */
@Composable
fun ElevatedCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    color: Color = MaterialTheme.colorScheme.surfaceContainerLowest,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    contentPadding: androidx.compose.foundation.layout.PaddingValues =
        androidx.compose.foundation.layout.PaddingValues(Dimens.gutterLg),
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = CardShape
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            color = color,
            contentColor = contentColor,
            shadowElevation = 1.dp,
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    } else {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            color = color,
            contentColor = contentColor,
            shadowElevation = 1.dp,
        ) {
            Column(modifier = Modifier.padding(contentPadding), content = content)
        }
    }
}

/** iOS-style inset grouped container: one card, hairline dividers between rows. */
@Composable
fun InsetGroup(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = CardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shadowElevation = 1.dp,
    ) {
        Column { content() }
    }
}

@Composable
fun GroupDivider(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = Dimens.gutterLg)
            .height(0.5.dp),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
            modifier = Modifier
                .fillMaxWidth()
                .height(0.5.dp),
        ) {}
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: String? = null,
    onTrailingClick: (() -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (trailing != null) {
            if (onTrailingClick != null) {
                Surface(
                    onClick = onTrailingClick,
                    shape = PillShape,
                    color = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.primary,
                ) {
                    Text(
                        text = trailing,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = Dimens.gutterSm, vertical = Dimens.gutterSm),
                    )
                }
            } else {
                Text(
                    text = trailing,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** Screen header used by destinations that are not inside the tab shell. */
@Composable
fun ScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.pageMargin, vertical = Dimens.gutterSm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.weight(1f, fill = false),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                RoundIconButton(icon = com.receiptguard.ui.icons.AppIcons.back, label = "Back", onClick = onBack)
                Spacer(modifier = Modifier.size(Dimens.gutterSm))
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.gutterSm),
            content = actions,
        )
    }
}

/**
 * A round action in a header. The size and the icon are set by the caller where an action
 * has to be unmistakable — a destructive one, say — and default to the quiet 40dp control.
 */
@Composable
fun RoundIconButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
    container: Color = MaterialTheme.colorScheme.surfaceContainerLowest,
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.size(size),
        shape = CircleShape,
        color = container,
        contentColor = tint,
        shadowElevation = 1.dp,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = label, modifier = Modifier.size(iconSize))
        }
    }
}

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.gutterXl, vertical = Dimens.section),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Dimens.gutterLg),
    ) {
        Surface(
            shape = CardShape,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
            contentColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(80.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(40.dp))
            }
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Dimens.gutterSm),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (actionLabel != null && onAction != null) {
            PrimaryButton(label = actionLabel, onClick = onAction, icon = null)
        }
    }
}

@Composable
fun PrimaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(Dimens.minTouchTarget),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Dimens.gutterXl),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.gutterSm),
        ) {
            if (icon != null) Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
        }
    }
}

@Composable
fun SecondaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(Dimens.minTouchTarget),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.primary,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Dimens.gutterXl),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.gutterSm),
        ) {
            if (icon != null) Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
        }
    }
}

/** Amounts are always monospaced so columns line up when scanning a list. */
@Composable
fun AmountText(
    amountMinor: Long,
    currencyCode: String,
    modifier: Modifier = Modifier,
    style: TextStyle = DollarAmountStyle,
    color: Color = Color.Unspecified,
) {
    Text(
        text = Money.format(amountMinor, currencyCode),
        style = style,
        color = color,
        modifier = modifier,
    )
}

@Composable
fun IconBubble(
    icon: ImageVector,
    container: Color,
    content: Color,
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 40.dp,
) {
    Surface(modifier = modifier.size(size), shape = CardShape, color = container, contentColor = content) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(size / 2))
        }
    }
}

@Composable
fun Avatar(initials: String, seed: String, modifier: Modifier = Modifier) {
    val palette = listOf(
        Color(0xFF0A84FF), Color(0xFF30B0C7), Color(0xFFFF9500),
        Color(0xFFAF52DE), Color(0xFF34C759), Color(0xFF5856D6),
    )
    val color = palette[(seed.hashCode() and 0x7FFFFFFF) % palette.size]
    Box(
        modifier = modifier
            .size(Dimens.thumbSize)
            .clip(CardShape)
            .let { it },
    ) {
        Surface(color = color.copy(alpha = 0.16f), contentColor = color, shape = CardShape) {
            Box(contentAlignment = Alignment.Center) {
                Text(text = initials, style = MaterialTheme.typography.titleSmall)
            }
        }
    }
}

fun initialsOf(text: String): String {
    val words = text.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    return when {
        words.isEmpty() -> "?"
        words.size == 1 -> words[0].take(2).uppercase()
        else -> (words[0].take(1) + words[1].take(1)).uppercase()
    }
}

@Composable
fun IconLabelRow(
    icon: ImageVector,
    text: String,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Dimens.gutterSm),
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = tint)
        Text(text = text, style = MaterialTheme.typography.bodySmall, color = tint)
    }
}

@Composable
fun ToneIconButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    IconButton(onClick = onClick) {
        Icon(icon, contentDescription = label)
    }
}
