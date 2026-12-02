package com.receiptguard.ui.screens.settings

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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.receiptguard.core.util.Dates
import com.receiptguard.domain.model.ThemeMode
import com.receiptguard.ui.components.CURRENCY_CHOICES
import com.receiptguard.ui.components.IconBubble
import com.receiptguard.ui.components.InsetGroup
import com.receiptguard.ui.components.PillTone
import com.receiptguard.ui.components.ScreenHeader
import com.receiptguard.ui.components.StatusPill
import com.receiptguard.ui.icons.AppIcons
import com.receiptguard.ui.theme.Dimens
import com.receiptguard.ui.theme.PillShape
import com.receiptguard.ui.theme.extended

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenPro: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    var nameDraft by remember(settings.userName) { mutableStateOf(settings.userName) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        ScreenHeader(title = "Settings", onBack = onBack)

        Column(
            modifier = Modifier.padding(horizontal = Dimens.pageMargin),
            verticalArrangement = Arrangement.spacedBy(Dimens.gutterLg),
        ) {
            InsetGroup {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Dimens.gutterLg),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Dimens.gutterMd),
                ) {
                    IconBubble(
                        icon = AppIcons.person,
                        container = MaterialTheme.colorScheme.primary,
                        content = MaterialTheme.colorScheme.onPrimary,
                    )
                    OutlinedTextField(
                        value = nameDraft,
                        onValueChange = {
                            nameDraft = it
                            viewModel.setUserName(it)
                        },
                        label = { Text("Your name") },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                    )
                }
            }

            SectionLabel("Appearance")
            InsetGroup {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Dimens.gutterLg),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.gutterSm),
                ) {
                    ThemeMode.entries.forEach { mode ->
                        val selected = settings.themeMode == mode
                        Surface(
                            onClick = { viewModel.setThemeMode(mode) },
                            shape = PillShape,
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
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
                                Text(
                                    when (mode) {
                                        ThemeMode.SYSTEM -> "System"
                                        ThemeMode.LIGHT -> "Light"
                                        ThemeMode.DARK -> "Dark"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                        }
                    }
                }
            }

            SectionLabel("Reminders")
            InsetGroup {
                SwitchRow(
                    icon = AppIcons.notifications,
                    title = "Deadline reminders",
                    subtitle = "Notify me before a return window or warranty closes",
                    checked = settings.notificationsEnabled,
                    onCheckedChange = viewModel::setNotificationsEnabled,
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                Column(modifier = Modifier.padding(Dimens.gutterLg)) {
                    Text("Remind me before", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(Dimens.gutterSm))
                    // Six options wrap onto a second line on a narrow phone instead of
                    // squeezing "On the day" out of its pill.
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(Dimens.gutterSm),
                        verticalArrangement = Arrangement.spacedBy(Dimens.gutterSm),
                    ) {
                        listOf(30, 14, 7, 3, 1, 0).forEach { offset ->
                            val selected = settings.reminderOffsets.contains(offset)
                            Surface(
                                onClick = {
                                    val next = if (selected) {
                                        settings.reminderOffsets - offset
                                    } else {
                                        settings.reminderOffsets + offset
                                    }
                                    viewModel.setReminderOffsets(next.ifEmpty { listOf(0) })
                                },
                                shape = PillShape,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainer
                                },
                                contentColor = if (selected) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.height(34.dp),
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = Dimens.gutterMd),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        if (offset == 0) "On the day" else "$offset d",
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(Dimens.gutterMd))
                    Text(
                        text = "Reminders arrive at ${settings.reminderHour}:00 local time.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(Dimens.gutterSm))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(Dimens.gutterSm),
                        verticalArrangement = Arrangement.spacedBy(Dimens.gutterSm),
                    ) {
                        listOf(8, 9, 12, 18, 20).forEach { hour ->
                            val selected = settings.reminderHour == hour
                            Surface(
                                onClick = { viewModel.setReminderHour(hour) },
                                shape = PillShape,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainer
                                },
                                contentColor = if (selected) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.height(34.dp),
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = Dimens.gutterMd),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text("$hour:00", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Dimens.gutterLg),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Exact alarm access", style = MaterialTheme.typography.titleSmall)
                        Text(
                            if (viewModel.canScheduleExactAlarms()) {
                                "Granted — reminders arrive at the exact minute."
                            } else {
                                "Not granted — Android may deliver reminders a little late."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    StatusPill(
                        text = if (viewModel.canScheduleExactAlarms()) "Granted" else "Limited",
                        tone = if (viewModel.canScheduleExactAlarms()) PillTone.Success else PillTone.Warning,
                    )
                }
            }

            SectionLabel("Data")
            InsetGroup {
                RowItem(
                    icon = AppIcons.store,
                    title = "Default currency",
                    subtitle = settings.defaultCurrency,
                    trailing = {
                        Row(horizontalArrangement = Arrangement.spacedBy(Dimens.gutterXs)) {
                            CURRENCY_CHOICES.take(4).forEach { code ->
                                Surface(
                                    onClick = { viewModel.setCurrency(code) },
                                    shape = PillShape,
                                    color = if (settings.defaultCurrency == code) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainer
                                    },
                                    contentColor = if (settings.defaultCurrency == code) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.height(32.dp),
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = Dimens.gutterSm),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(code, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    },
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                RowItem(
                    icon = AppIcons.upload,
                    title = "Backup & restore",
                    subtitle = settings.lastBackupAtEpochMilli?.let {
                        "Last backup ${Dates.format(Dates.toLocalDate(java.time.Instant.ofEpochMilli(it)))}"
                    } ?: "No backup taken yet",
                    onClick = onOpenBackup,
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                RowItem(
                    icon = AppIcons.restore,
                    title = "Rebuild reminders",
                    subtitle = "Recalculate every alarm from your deadlines",
                    onClick = viewModel::rescheduleEverything,
                )
            }

            SectionLabel("Privacy")
            InsetGroup {
                SwitchRow(
                    icon = AppIcons.lock,
                    title = "App lock",
                    subtitle = "Require biometrics each time ReceiptGuard opens",
                    checked = settings.appLockEnabled,
                    onCheckedChange = viewModel::setAppLock,
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(Dimens.gutterLg),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.gutterMd),
                ) {
                    Icon(
                        AppIcons.offline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.extended.success,
                    )
                    Text(
                        "Receipts, notes and deadlines are stored only on this device. Nothing is uploaded, " +
                            "and no account is required. Android may include app data in a device backup if " +
                            "you have backup turned on in system settings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            SectionLabel("ReceiptGuard Pro")
            Surface(
                onClick = onOpenPro,
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(Dimens.gutterLg),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.gutterMd),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(AppIcons.pro, contentDescription = null)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (settings.proEntitled) "Pro is active" else "Go unlimited",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            if (settings.proEntitled) {
                                "Thank you for supporting local-first purchase protection."
                            } else {
                                "Unlimited purchases, claim-ready PDFs and full backups."
                            },
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    Icon(AppIcons.chevronRight, contentDescription = null)
                }
            }

            Text(
                text = "ReceiptGuard · version 1.0.0 · local-first by design",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.outline,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = Dimens.gutterLg),
            )
            Spacer(Modifier.height(Dimens.section))
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = Dimens.gutterSm, top = Dimens.gutterSm),
    )
}

@Composable
private fun SwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(Dimens.gutterLg),
        horizontalArrangement = Arrangement.spacedBy(Dimens.gutterMd),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun RowItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null,
) {
    val content: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimens.gutterLg),
            horizontalArrangement = Arrangement.spacedBy(Dimens.gutterMd),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (trailing != null) {
                trailing()
            } else if (onClick != null) {
                Icon(
                    AppIcons.chevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.outline,
                )
            }
        }
    }
    if (onClick != null) {
        Surface(
            onClick = onClick,
            color = Color.Transparent,
            modifier = Modifier.fillMaxWidth(),
        ) { content() }
    } else {
        content()
    }
}
