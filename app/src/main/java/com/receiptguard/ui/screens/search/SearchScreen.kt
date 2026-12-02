package com.receiptguard.ui.screens.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
            )
            Text(
                text = "Every receipt, note and serial number stays searchable offline.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        OutlinedTextField(
            value = query,
            onValueChange = { value ->
                query = value
                viewModel.setQuery(value.text)
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.pageMargin),
            placeholder = { Text("Search product, store, serial or note") },
            leadingIcon = { Icon(AppIcons.search, contentDescription = null, modifier = Modifier.size(20.dp)) },
            trailingIcon = {
                if (query.text.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            query = TextFieldValue("")
                            viewModel.setQuery("")
                        },
                    ) {
                        Icon(AppIcons.close, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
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

@Composable
private fun SearchResultRow(purchase: PurchaseEntity, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = androidx.compose.ui.graphics.Color.Transparent,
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
}
