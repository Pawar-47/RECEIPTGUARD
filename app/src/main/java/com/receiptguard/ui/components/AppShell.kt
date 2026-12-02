package com.receiptguard.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.receiptguard.ui.icons.AppIcons
import com.receiptguard.ui.theme.Dimens
import com.receiptguard.ui.theme.PillShape

data class TopLevelDestination(val route: String, val label: String, val icon: ImageVector)

val topLevelDestinations = listOf(
    TopLevelDestination(com.receiptguard.ui.navigation.Routes.HOME, "Home", AppIcons.home),
    TopLevelDestination(com.receiptguard.ui.navigation.Routes.PURCHASES, "Purchases", AppIcons.purchases),
    TopLevelDestination(com.receiptguard.ui.navigation.Routes.DEADLINES, "Deadlines", AppIcons.deadlines),
    TopLevelDestination(com.receiptguard.ui.navigation.Routes.CLAIMS, "Claims", AppIcons.claims),
    TopLevelDestination(com.receiptguard.ui.navigation.Routes.SEARCH, "Search", AppIcons.search),
)

/** The five-destination shell. Height and hairline border follow the design system. */
@Composable
fun AppBottomBar(
    currentRoute: String?,
    onNavigate: (String) -> Unit,
) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLowest) {
        Column {
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .height(Dimens.navHeight),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                topLevelDestinations.forEach { destination ->
                    val selected = currentRoute == destination.route
                    Surface(
                        onClick = { onNavigate(destination.route) },
                        color = Color.Transparent,
                        contentColor = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        shape = PillShape,
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = Dimens.gutterMd, vertical = Dimens.gutterSm),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(Dimens.gutterXs),
                        ) {
                            Icon(
                                destination.icon,
                                contentDescription = destination.label,
                                modifier = Modifier.size(22.dp),
                            )
                            Text(destination.label, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

/** The one-handed add action that follows you through the shell. */
@Composable
fun AddPurchasePill(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = PillShape,
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        shadowElevation = 6.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Dimens.gutterXl, vertical = Dimens.gutterMd),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.gutterSm),
        ) {
            Icon(AppIcons.addPhoto, contentDescription = null, modifier = Modifier.size(22.dp))
            Text("Add purchase", style = MaterialTheme.typography.labelLarge)
        }
    }
}
