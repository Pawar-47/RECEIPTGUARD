package com.receiptguard.ui.screens.addpurchase

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.receiptguard.scanner.rememberDocumentScanner
import com.receiptguard.ui.components.ElevatedCard
import com.receiptguard.ui.components.IconBubble
import com.receiptguard.ui.components.InsetGroup
import com.receiptguard.ui.components.PrimaryButton
import com.receiptguard.ui.components.ScreenHeader
import com.receiptguard.ui.components.SecondaryButton
import com.receiptguard.ui.icons.AppIcons
import com.receiptguard.ui.screens.scanner.ScannerViewModel
import com.receiptguard.ui.theme.CardShape
import com.receiptguard.ui.theme.Dimens
import com.receiptguard.ui.theme.PillShape
import com.receiptguard.ui.theme.extended

/**
 * The one place a purchase is added. Scanning, importing and typing all start here:
 * choosing to scan opens the camera straight away, with no second chooser in between.
 */
@Composable
fun AddPurchaseScreen(
    onBack: () -> Unit,
    onOpenPurchase: (Long) -> Unit,
    onReady: () -> Unit,
    onManualEntry: () -> Unit,
    viewModel: ScannerViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.ready) {
        if (state.ready) onReady()
    }

    val scanner = rememberDocumentScanner(
        onPages = viewModel::process,
        onUnavailable = viewModel::reportUnavailable,
    )

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(5),
    ) { uris -> viewModel.process(uris) }

    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri -> uri?.let { viewModel.process(listOf(it)) } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        ScreenHeader(
            title = "Add purchase",
            subtitle = "Scan it, import it or type it in",
            onBack = onBack,
        )

        Column(
            modifier = Modifier.padding(horizontal = Dimens.pageMargin),
            verticalArrangement = Arrangement.spacedBy(Dimens.gutterLg),
        ) {
            ScanReceiptCard(onClick = scanner)

            if (state.busy) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp))
                    Spacer(Modifier.size(Dimens.gutterSm))
                    Text("Reading the receipt…", style = MaterialTheme.typography.bodySmall)
                }
            }

            if (state.duplicateOfId != null) {
                AlreadySavedCard(
                    state = state,
                    onOpenPurchase = onOpenPurchase,
                    onSaveAnyway = viewModel::saveAnyway,
                    onCancel = viewModel::cancelDuplicate,
                )
            }

            if (state.message != null && state.duplicateOfId == null) {
                Surface(
                    onClick = viewModel::dismissMessage,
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
                        Text(state.message ?: "", style = MaterialTheme.typography.bodySmall)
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
                        container = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                        content = MaterialTheme.colorScheme.primary,
                        title = "Import from gallery",
                        subtitle = "Select a screenshot or saved photo",
                        onClick = {
                            galleryLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                            )
                        },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                    OptionRow(
                        icon = AppIcons.pdf,
                        container = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.12f),
                        content = MaterialTheme.colorScheme.tertiary,
                        title = "Import PDF receipt",
                        subtitle = "Email confirmations or digital invoices",
                        onClick = { pdfLauncher.launch(arrayOf("application/pdf")) },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                    OptionRow(
                        icon = AppIcons.edit,
                        container = MaterialTheme.extended.success.copy(alpha = 0.12f),
                        content = MaterialTheme.extended.success,
                        title = "Enter details manually",
                        subtitle = "Type the store, date and warranty terms",
                        onClick = onManualEntry,
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Dimens.gutterSm, bottom = Dimens.section),
                horizontalArrangement = Arrangement.spacedBy(Dimens.gutterMd),
            ) {
                Icon(
                    AppIcons.offline,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.secondary,
                )
                Text(
                    text = "Text is read on this phone. Receipts are never uploaded to a server.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.height(Dimens.gutterXl))
    }
}

/**
 * The one action most purchases start with: an icon, two lines of copy and a chevron,
 * on the same card as everything else rather than as a full-width banner.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ScanReceiptCard(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = CardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(Dimens.gutterLg),
            horizontalArrangement = Arrangement.spacedBy(Dimens.gutterMd),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconBubble(
                icon = AppIcons.camera,
                container = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                content = MaterialTheme.colorScheme.primary,
                size = 44.dp,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Dimens.gutterXs),
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Dimens.gutterSm),
                    verticalArrangement = Arrangement.spacedBy(Dimens.gutterXs),
                ) {
                    Text("Scan a receipt", style = MaterialTheme.typography.titleMedium)
                    RecommendedBadge()
                }
                Text(
                    text = "Camera scan — store, product and total are read here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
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

@Composable
private fun RecommendedBadge() {
    Surface(
        shape = PillShape,
        color = MaterialTheme.extended.successContainer,
        contentColor = MaterialTheme.extended.onSuccessContainer,
    ) {
        Text(
            text = "Recommended",
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = Dimens.gutterSm, vertical = 2.dp),
        )
    }
}

/**
 * The receipt is already in the vault. Three actions, each with one meaning: open the saved
 * receipt, save this one anyway, or don't add it and go back to the entry options.
 */
@Composable
private fun AlreadySavedCard(
    state: ScannerViewModel.UiState,
    onOpenPurchase: (Long) -> Unit,
    onSaveAnyway: () -> Unit,
    onCancel: () -> Unit,
) {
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
                        text = state.message ?: "This receipt has been saved before.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            PrimaryButton(
                label = "Open saved receipt",
                onClick = { state.duplicateOfId?.let(onOpenPurchase) },
                icon = AppIcons.chevronRight,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(Dimens.gutterSm)) {
                SecondaryButton(
                    label = "Save anyway",
                    onClick = onSaveAnyway,
                    modifier = Modifier.weight(1f),
                )
                SecondaryButton(
                    label = "Don't add",
                    onClick = onCancel,
                    modifier = Modifier.weight(1f),
                )
            }
        }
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
