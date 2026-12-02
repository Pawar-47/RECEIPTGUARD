package com.receiptguard.ui.screens.settings

import android.content.Intent
import android.provider.Settings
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.receiptguard.core.util.Dates
import com.receiptguard.domain.model.ThemeMode
import com.receiptguard.ui.components.CURRENCY_CHOICES
import com.receiptguard.ui.components.InsetGroup
import com.receiptguard.ui.components.PillTone
import com.receiptguard.ui.components.ScreenHeader
import com.receiptguard.ui.components.SelectablePill
import com.receiptguard.ui.components.StatusPill
import com.receiptguard.ui.icons.AppIcons
import com.receiptguard.ui.theme.Dimens
import com.receiptguard.ui.theme.extended

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenPro: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val appLock by viewModel.appLock.collectAsStateWithLifecycle()
    var nameDraft by remember(settings.userName) { mutableStateOf(settings.userName) }
    var showCustomDays by remember { mutableStateOf(false) }
    var showTime by remember { mutableStateOf(false) }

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
                NameField(
                    value = nameDraft,
                    onValueChange = {
                        nameDraft = it
                        viewModel.setUserName(it)
                    },
                )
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
                        SelectablePill(
                            label = when (mode) {
                                ThemeMode.SYSTEM -> "System"
                                ThemeMode.LIGHT -> "Light"
                                ThemeMode.DARK -> "Dark"
                            },
                            selected = settings.themeMode == mode,
                            onClick = { viewModel.setThemeMode(mode) },
                        )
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
                Column(
                    modifier = Modifier.padding(Dimens.gutterLg),
                    verticalArrangement = Arrangement.spacedBy(Dimens.gutterMd),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(Dimens.gutterXs)) {
                        Text("Remind me before", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "Choose any number of moments; each one gets its own reminder.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(Dimens.gutterSm),
                        verticalArrangement = Arrangement.spacedBy(Dimens.gutterSm),
                    ) {
                        val offsets = (listOf(30, 14, 7, 3, 1, 0) + settings.reminderOffsets)
                            .distinct()
                            .sortedDescending()
                        offsets.forEach { offset ->
                            val selected = settings.reminderOffsets.contains(offset)
                            SelectablePill(
                                label = when (offset) {
                                    0 -> "On the day"
                                    1 -> "1 day before"
                                    else -> "$offset days before"
                                },
                                selected = selected,
                                onClick = {
                                    val next = if (selected) {
                                        settings.reminderOffsets - offset
                                    } else {
                                        settings.reminderOffsets + offset
                                    }
                                    viewModel.setReminderOffsets(next.ifEmpty { listOf(0) })
                                },
                            )
                        }
                        SelectablePill(
                            label = "Custom…",
                            selected = false,
                            onClick = { showCustomDays = true },
                        )
                    }

                    Surface(
                        onClick = { showTime = true },
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(Dimens.gutterLg),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(Dimens.gutterXs),
                            ) {
                                Text("Delivery time", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${formatTime(settings.reminderHour, settings.reminderMinute)} · your device's local time",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                text = "Change",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    Text(
                        text = "Reminders are scheduled in your device's own time zone, so they " +
                            "stay at the same local time after a flight or a clock change.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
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
                // The currency is chosen from a menu, so its label keeps the width it needs:
                // a row of pills beside the label squeezed it into one word per line.
                Box {
                    var currencyMenu by remember { mutableStateOf(false) }
                    RowItem(
                        icon = AppIcons.store,
                        title = "Default currency",
                        subtitle = "Totals and prices are read in ${settings.defaultCurrency}",
                        onClick = { currencyMenu = true },
                    )
                    DropdownMenu(
                        expanded = currencyMenu,
                        onDismissRequest = { currencyMenu = false },
                    ) {
                        CURRENCY_CHOICES.forEach { code ->
                            DropdownMenuItem(
                                text = { Text(code) },
                                onClick = {
                                    viewModel.setCurrency(code)
                                    currencyMenu = false
                                },
                            )
                        }
                    }
                }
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
                    subtitle = if (appLock.deviceSecure) {
                        "Ask for your device screen lock when ReceiptGuard opens"
                    } else {
                        "Needs a screen lock on this device"
                    },
                    checked = settings.appLockEnabled,
                    onCheckedChange = viewModel::setAppLock,
                )
                if (!appLock.deviceSecure) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f))
                    RowItem(
                        icon = AppIcons.settings,
                        title = "Set a screen lock",
                        subtitle = "Open Android's screen lock settings, then come back here",
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS))
                            }
                        },
                    )
                }
                if (appLock.error != null) {
                    Surface(
                        onClick = viewModel::dismissAppLockMessage,
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.extended.warningContainer,
                        contentColor = MaterialTheme.extended.onWarningContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(Dimens.gutterLg),
                    ) {
                        Row(
                            modifier = Modifier.padding(Dimens.gutterMd),
                            horizontalArrangement = Arrangement.spacedBy(Dimens.gutterMd),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(AppIcons.warning, contentDescription = null, modifier = Modifier.size(20.dp))
                            Text(appLock.error ?: "", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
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

    if (showCustomDays) {
        var days by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCustomDays = false },
            title = { Text("Remind me before") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(Dimens.gutterMd)) {
                    Text(
                        "How many days before the deadline? 0 reminds on the day itself.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = days,
                        onValueChange = { days = it.filter(Char::isDigit).take(3) },
                        label = { Text("Days") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = MaterialTheme.shapes.medium,
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        days.toIntOrNull()?.let(viewModel::addReminderOffset)
                        showCustomDays = false
                    },
                ) { Text("Add") }
            },
            dismissButton = {
                TextButton(onClick = { showCustomDays = false }) { Text("Cancel") }
            },
        )
    }

    if (showTime) {
        val timeState = rememberTimePickerState(
            initialHour = settings.reminderHour,
            initialMinute = settings.reminderMinute,
            is24Hour = false,
        )
        Dialog(onDismissRequest = { showTime = false }) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ) {
                Column(
                    modifier = Modifier.padding(Dimens.gutterXl),
                    verticalArrangement = Arrangement.spacedBy(Dimens.gutterLg),
                ) {
                    Text("Remind me at", style = MaterialTheme.typography.titleMedium)
                    TimePicker(state = timeState)
                    Text(
                        "Reminders are delivered at this time on your device's own clock.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        TextButton(onClick = { showTime = false }) { Text("Cancel") }
                        TextButton(
                            onClick = {
                                viewModel.setReminderTime(timeState.hour, timeState.minute)
                                showTime = false
                            },
                        ) { Text("Set") }
                    }
                }
            }
        }
    }
}

/** "9:00 AM": the time a person reads, not an hour number. */
private fun formatTime(hour: Int, minute: Int): String {
    val displayHour = when {
        hour == 0 -> 12
        hour > 12 -> hour - 12
        else -> hour
    }
    val suffix = if (hour >= 12) "PM" else "AM"
    return "%d:%02d %s".format(displayHour, minute, suffix)
}

/**
 * The name is one line of text in an inset row, like the rest of the settings: a label above a
 * single line, rather than a tall outlined box that doubles the height of the card.
 */
@Composable
private fun NameField(value: String, onValueChange: (String) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.gutterLg, vertical = Dimens.gutterMd),
        horizontalArrangement = Arrangement.spacedBy(Dimens.gutterMd),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            AppIcons.person,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = "Your name",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                textStyle = MaterialTheme.typography.titleSmall.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                decorationBox = { innerTextField ->
                    Box {
                        if (value.isEmpty()) {
                            Text(
                                text = "Add your name",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        innerTextField()
                    }
                },
            )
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
