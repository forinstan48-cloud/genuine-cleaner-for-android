package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AppGuardFilter
import com.example.model.AppGuardItem
import com.example.model.AppOpsMode
import com.example.model.ShizukuState
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.CoralDanger
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun AppGuardScreen(
    shizukuState: ShizukuState,
    apps: List<AppGuardItem>,
    searchQuery: String,
    selectedFilter: AppGuardFilter,
    isLoading: Boolean,
    onSearchChange: (String) -> Unit,
    onFilterChange: (AppGuardFilter) -> Unit,
    onRefreshOps: () -> Unit,
    onToggleRunInBackground: (String, Boolean) -> Unit,
    onToggleWakeLock: (String, Boolean) -> Unit,
    onForceStop: (String) -> Unit,
    onInspectApp: (String) -> Unit,
    onBackToDashboard: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBackToDashboard)

    val isConnected = shizukuState is ShizukuState.Connected

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("app_guard_search"),
                        placeholder = { Text("Search user apps or package ID...") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Search apps",
                                tint = TextSecondary
                            )
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Clear search",
                                        tint = TextSecondary
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ElectricCyan,
                            unfocusedBorderColor = BorderSubtle,
                            focusedContainerColor = SlateSurface,
                            unfocusedContainerColor = SlateSurface
                        )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = onRefreshOps,
                        enabled = isConnected,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("app_guard_refresh")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh appops states",
                            tint = if (isConnected) ElectricCyan else TextMuted
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppGuardFilter.entries.forEach { filter ->
                        val label = when (filter) {
                            AppGuardFilter.ALL -> "All"
                            AppGuardFilter.RESTRICTED -> "Restricted"
                            AppGuardFilter.UNRESTRICTED -> "Unrestricted"
                        }
                        FilterChip(
                            selected = selectedFilter == filter,
                            onClick = { onFilterChange(filter) },
                            label = { Text(label) },
                            modifier = Modifier.testTag("app_guard_filter_${filter.name.lowercase()}"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyanContainer,
                                selectedLabelColor = ElectricCyan,
                                containerColor = SlateSurface,
                                labelColor = TextSecondary
                            )
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = "${apps.size} apps",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextMuted
                    )
                }
            }

            if (isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = ElectricCyan)
                }
            } else if (apps.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Apps,
                            contentDescription = "No matching apps",
                            tint = TextMuted,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "No matching user apps found",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextSecondary
                        )
                        Text(
                            text = "Adjust your search query or filter chip to view installed apps.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(apps, key = { it.packageName }) { item ->
                        AppGuardCard(
                            item = item,
                            isConnected = isConnected,
                            onToggleRunInBackground = { allow ->
                                onToggleRunInBackground(item.packageName, allow)
                            },
                            onToggleWakeLock = { allow ->
                                onToggleWakeLock(item.packageName, allow)
                            },
                            onForceStop = { onForceStop(item.packageName) },
                            onInspect = { onInspectApp(item.packageName) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppGuardCard(
    item: AppGuardItem,
    isConnected: Boolean,
    onToggleRunInBackground: (Boolean) -> Unit,
    onToggleWakeLock: (Boolean) -> Unit,
    onForceStop: () -> Unit,
    onInspect: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = SlateSurface),
        border = BorderStroke(
            1.dp,
            if (item.isRestricted) AmberWarn.copy(alpha = 0.4f) else BorderSubtle
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.appName,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${item.packageName} • v${item.versionName}",
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                if (item.isRestricted) {
                    StatusPill(
                        label = "GUARDED",
                        containerColor = AmberContainer,
                        contentColor = AmberWarn
                    )
                }
                IconButton(
                    onClick = onInspect,
                    enabled = isConnected && !item.isUpdating,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Sync,
                        contentDescription = "Probe appops for ${item.appName}",
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            HorizontalDivider(color = BorderSubtle)

            // RUN_ANY_IN_BACKGROUND toggle (switch ON = Restricted/Ignore)
            AppOpToggleRow(
                title = "Block RUN_ANY_IN_BACKGROUND",
                subtitle = when (item.runAnyInBackground) {
                    AppOpsMode.IGNORE -> "ignore (strict background restriction)"
                    AppOpsMode.ALLOW -> "allow (standard background access)"
                    AppOpsMode.UNKNOWN -> "not probed yet"
                },
                isIgnored = item.runAnyInBackground == AppOpsMode.IGNORE,
                enabled = isConnected && !item.isUpdating,
                testTag = "bg_switch_${item.packageName}",
                onCheckedChange = { shouldBlock ->
                    onToggleRunInBackground(!shouldBlock)
                }
            )

            // WAKE_LOCK toggle (switch ON = Restricted/Ignore)
            AppOpToggleRow(
                title = "Block WAKE_LOCK",
                subtitle = when (item.wakeLock) {
                    AppOpsMode.IGNORE -> "ignore (wakelocks suppressed)"
                    AppOpsMode.ALLOW -> "allow (wakelocks permitted)"
                    AppOpsMode.UNKNOWN -> "not probed yet"
                },
                isIgnored = item.wakeLock == AppOpsMode.IGNORE,
                enabled = isConnected && !item.isUpdating,
                testTag = "wakelock_switch_${item.packageName}",
                onCheckedChange = { shouldBlock ->
                    onToggleWakeLock(!shouldBlock)
                }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                FilledTonalButton(
                    onClick = onForceStop,
                    enabled = isConnected && !item.isUpdating,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("force_stop_${item.packageName}"),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = CoralContainer,
                        contentColor = CoralDanger
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PowerSettingsNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Force Stop", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun AppOpToggleRow(
    title: String,
    subtitle: String,
    isIgnored: Boolean,
    enabled: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary
            )
            Text(
                text = subtitle,
                fontFamily = JetBrainsMonoFamily,
                style = MaterialTheme.typography.labelSmall,
                color = if (isIgnored) AmberWarn else TextMuted
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = isIgnored,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianBg,
                checkedTrackColor = AmberWarn,
                uncheckedTrackColor = SlateElevated
            )
        )
    }
}
