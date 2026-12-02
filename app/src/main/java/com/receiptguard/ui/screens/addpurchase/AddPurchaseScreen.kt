package com.receiptguard.ui.screens.addpurchase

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.receiptguard.ui.components.IconBubble
import com.receiptguard.ui.components.InsetGroup
import com.receiptguard.ui.components.ScreenHeader
import com.receiptguard.ui.icons.AppIcons
import com.receiptguard.ui.theme.CardShape
import com.receiptguard.ui.theme.Dimens
import com.receiptguard.ui.theme.extended

@Composable
fun AddPurchaseScreen(
    onBack: () -> Unit,
    onScanReceipt: () -> Unit,
    onImportGallery: () -> Unit,
    onImportPdf: () -> Unit,
    onManualEntry: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        ScreenHeader(title = "Add purchase", onBack = onBack)

        Column(
            modifier = Modifier.padding(horizontal = Dimens.pageMargin),
            verticalArrangement = Arrangement.spacedBy(Dimens.section),
        ) {
            Surface(
                onClick = onScanReceipt,
                shape = CardShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(Dimens.gutterXl),
                    verticalArrangement = Arrangement.spacedBy(Dimens.gutterLg),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconBubble(
                            icon = AppIcons.camera,
                            container = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.15f),
                            content = MaterialTheme.colorScheme.onPrimaryContainer,
                            size = 56.dp,
                        )
                        Surface(
                            shape = CardShape,
                            color = MaterialTheme.extended.successContainer,
                            contentColor = MaterialTheme.extended.onSuccessContainer,
                        ) {
                            Text(
                                text = "Recommended",
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = Dimens.gutterMd, vertical = Dimens.gutterXs),
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(Dimens.gutterXs)) {
                        Text("Scan receipt with camera", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            text = "Detects edges, reads thermal print, and extracts store, date and total on your phone.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.2f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Open receipt scanner", style = MaterialTheme.typography.labelLarge)
                        Icon(AppIcons.chevronRight, contentDescription = null, modifier = Modifier.size(20.dp))
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(Dimens.gutterSm)) {
                Text(
                    text = "Other ways to add",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = Dimens.gutterSm),
                )
                InsetGroup {
                    OptionRow(
                        icon = AppIcons.gallery,
                        container = MaterialTheme.colorScheme.primary,
                        content = MaterialTheme.colorScheme.onPrimary,
                        title = "Import from gallery",
                        subtitle = "Select a screenshot or saved photo",
                        onClick = onImportGallery,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                    OptionRow(
                        icon = AppIcons.pdf,
                        container = MaterialTheme.colorScheme.tertiary,
                        content = MaterialTheme.colorScheme.onTertiary,
                        title = "Import PDF receipt",
                        subtitle = "Email confirmations or digital invoices",
                        onClick = onImportPdf,
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                    OptionRow(
                        icon = AppIcons.edit,
                        container = MaterialTheme.extended.success,
                        content = MaterialTheme.extended.onSuccess,
                        title = "Enter details manually",
                        subtitle = "Type store, date, and warranty terms",
                        onClick = onManualEntry,
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = Dimens.section),
                horizontalArrangement = Arrangement.spacedBy(Dimens.gutterMd),
            ) {
                Icon(
                    AppIcons.offline,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.secondary,
                )
                Text(
                    text = "All text extraction runs on your device. Receipts are never uploaded to an external server.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(Dimens.gutterXl))
    }
}

@Composable
private fun OptionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    container: androidx.compose.ui.graphics.Color,
    content: androidx.compose.ui.graphics.Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Box {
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
                    IconBubble(icon = icon, container = container, content = content)
                    Column(verticalArrangement = Arrangement.spacedBy(Dimens.gutterXs)) {
                        Text(title, style = MaterialTheme.typography.titleSmall)
                        Text(
                            subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Icon(
                    AppIcons.chevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
