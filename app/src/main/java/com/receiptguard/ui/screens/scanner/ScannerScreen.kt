package com.receiptguard.ui.screens.scanner

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import com.receiptguard.ui.components.ScreenHeader
import com.receiptguard.ui.icons.AppIcons
import com.receiptguard.ui.theme.CardShape
import com.receiptguard.ui.theme.Dimens
import com.receiptguard.ui.theme.extended

@Composable
fun ScannerScreen(
    onBack: () -> Unit,
    onReady: () -> Unit,
    onManualEntry: () -> Unit,
    viewModel: ScannerViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.ready) {
        if (state.ready) onReady()
    }

    val launcher = rememberDocumentScanner(
        onPages = { pages -> viewModel.process(pages) },
        onUnavailable = { /* surfaced through the gallery path instead */ },
    )

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(5),
    ) { uris -> viewModel.process(uris) }

    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) viewModel.process(listOf(uri)) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        ScreenHeader(title = "Scan receipt", onBack = onBack)

        Column(
            modifier = Modifier.padding(horizontal = Dimens.pageMargin),
            verticalArrangement = Arrangement.spacedBy(Dimens.gutterLg),
        ) {
            Surface(
                onClick = launcher,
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
                        Text(
                            "Camera",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = Dimens.gutterMd, vertical = Dimens.gutterXs),
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(Dimens.gutterXs)) {
                        Text("Capture the receipt", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            "Edges are detected and the page is straightened before anything is read.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }

            InsetGroup {
                OptionRow(
                    icon = AppIcons.gallery,
                    title = "Import from gallery",
                    subtitle = "Choose one or more saved photos",
                    onClick = {
                        galleryLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    },
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                OptionRow(
                    icon = AppIcons.pdf,
                    title = "Import a PDF",
                    subtitle = "Digital invoices and email confirmations",
                    onClick = { pdfLauncher.launch(arrayOf("application/pdf")) },
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                OptionRow(
                    icon = AppIcons.edit,
                    title = "Type it instead",
                    subtitle = "Skipping the scan never blocks saving",
                    onClick = onManualEntry,
                )
            }

            ElevatedCard {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Dimens.gutterMd),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        AppIcons.offline,
                        contentDescription = null,
                        tint = MaterialTheme.extended.success,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        "Reading runs on this device. The original image is kept untouched so you can " +
                            "always check what the receipt actually said.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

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

            if (state.message != null) {
                Surface(
                    onClick = viewModel::dismissMessage,
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        state.message ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(Dimens.gutterLg),
                    )
                }
            }

            Spacer(Modifier.height(Dimens.section))
        }
    }
}

@Composable
private fun OptionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        color = androidx.compose.ui.graphics.Color.Transparent,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimens.gutterLg),
            horizontalArrangement = Arrangement.spacedBy(Dimens.gutterMd),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconBubble(
                icon = icon,
                container = MaterialTheme.colorScheme.surfaceContainer,
                content = MaterialTheme.colorScheme.onSurface,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(
                    subtitle,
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
