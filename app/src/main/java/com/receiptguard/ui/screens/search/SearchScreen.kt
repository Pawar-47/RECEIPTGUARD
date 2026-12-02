package com.receiptguard.ui.screens.search

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.receiptguard.core.util.Dates
import com.receiptguard.data.db.entity.PurchaseEntity
import com.receiptguard.ui.components.AmountText
import com.receiptguard.ui.components.Avatar
import com.receiptguard.ui.components.EmptyState
import com.receiptguard.ui.components.InsetGroup
import com.receiptguard.ui.components.SectionHeader
import com.receiptguard.ui.components.initialsOf
import com.receiptguard.ui.icons.AppIcons
import com.receiptguard.ui.theme.Dimens
import com.receiptguard.ui.theme.DollarAmountSmallStyle

@Composable
fun SearchScreen(
    onOpenPurchase: (Long) -> Unit,
    viewModel: SearchViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    // The field owns its text and its cursor. Letting the flow that collects search
    // results drive the field made every keystroke wait for that flow, so a fast typist
    // could see characters arrive late or land before the cursor.
    var query by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(""))
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = Dimens.pageMargin, vertical = Dimens.gutterSm)) {
            Text(
                text = "Search",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "Every receipt, note and serial number stays searchable offline.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        SearchField(
            query = query,
            onValueChange = { value ->
                query = value
                viewModel.setQuery(value.text)
            },
            onClear = {
                query = TextFieldValue("")
                viewModel.setQuery("")
            },
        )

        when {
            query.text.isBlank() -> {
                EmptyState(
                    icon = AppIcons.search,
                    title = "Search your vault",
                    message = "Try a store, a product, a serial number, or a word from a receipt.",
                )
            }
            state.results.isEmpty() -> {
                EmptyState(
                    icon = AppIcons.search,
                    title = "Nothing found",
                    message = "No purchase matches \"${query.text}\". Check the spelling or try a shorter word.",
                )
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        start = Dimens.pageMargin,
                        end = Dimens.pageMargin,
                        top = Dimens.gutterMd,
                        bottom = 120.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(Dimens.gutterMd),
                ) {
                    item {
                        SectionHeader(
                            title = if (state.results.size == 1) "1 result" else "${state.results.size} results",
                        )
                    }
                    item {
                        InsetGroup {
                            state.results.forEachIndexed { index, purchase ->
                                if (index > 0) {
                                    HorizontalDivider(
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                                        modifier = Modifier.padding(start = Dimens.gutterLg),
                                    )
                                }
                                SearchResultRow(
                                    purchase = purchase,
                                    onClick = { onOpenPurchase(purchase.id) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * A compact field in the inset-group style of the rest of the app: a single line of body text on
 * a soft grey field. It is smaller than the heading above it and its placeholder is quiet, so the
 * screen reads as a search field rather than an oversized box.
 */
@Composable
private fun SearchField(
    query: TextFieldValue,
    onValueChange: (TextFieldValue) -> Unit,
    onClear: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.pageMargin)
            .border(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f),
                RoundedCornerShape(10.dp),
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 40.dp)
                .padding(horizontal = Dimens.gutterMd, vertical = Dimens.gutterSm),
            horizontalArrangement = Arrangement.spacedBy(Dimens.gutterSm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                AppIcons.search,
                contentDescription = null,
                modifier = Modifier.size(17.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            BasicTextField(
                value = query,
                onValueChange = onValueChange,
                modifier = Modifier.weight(1f),
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                decorationBox = { innerTextField ->
                    Box {
                        if (query.text.isEmpty()) {
                            Text(
                                text = "Search product, store or serial",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.outline,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        innerTextField()
                    }
                },
            )
            if (query.text.isNotEmpty()) {
                Surface(
                    onClick = onClear,
                    shape = CircleShape,
                    color = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(28.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            AppIcons.close,
                            contentDescription = "Clear search",
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchResultRow(purchase: PurchaseEntity, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = Color.Transparent,
        modifier = Modifier.fillMaxWidth(),
    ) {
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
                Avatar(
                    initials = initialsOf(purchase.merchantName.ifBlank { purchase.title }),
                    seed = purchase.merchantName.ifBlank { purchase.title },
                )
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
}
