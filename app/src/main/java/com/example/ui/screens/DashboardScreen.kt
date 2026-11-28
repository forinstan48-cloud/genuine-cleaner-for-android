package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AppTab
import com.example.model.DeviceInfoSnapshot
import com.example.model.OptimizationSummary
import com.example.model.ShellLogEntry
import com.example.model.ShizukuState
import com.example.ui.components.CommandDetailDialog
import com.example.ui.components.ShizukuStatusBanner
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.CoralDanger
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.IndigoContainer
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.TerminalBg
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun DashboardScreen(
    deviceInfo: DeviceInfoSnapshot,
    shizukuState: ShizukuState,
    summary: OptimizationSummary,
    lastFiveCommands: List<ShellLogEntry>,
    onRequestPermission: () -> Unit,
    onOpenShizuku: () -> Unit,
    onRefreshConnection: () -> Unit,
    onNavigateTab: (AppTab) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedLogEntry by remember { mutableStateOf<ShellLogEntry?>(null) }

    selectedLogEntry?.let { entry ->
        CommandDetailDialog(
            entry = entry,
            onDismiss = { selectedLogEntry = null }
        )
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                ShizukuStatusBanner(
                    shizukuState = shizukuState,
                    onRequestPermission = onRequestPermission,
                    onOpenShizuku = onOpenShizuku,
                    onRefresh = onRefreshConnection
                )
            }

            // Material 3 Device Status Overview Card
            item {
                DeviceStatusOverviewCard(
                    deviceInfo = deviceInfo,
                    shizukuState = shizukuState,
                    summary = summary
                )
            }

            // Recent Optimizations Summary Card
            item {
                RecentOptimizationsSummaryCard(
                    summary = summary,
                    onNavigateTab = onNavigateTab
                )
            }

            // Last 5 Executed Commands Card from Shizuku Log
            item {
                LastCommandsLogCard(
                    commands = lastFiveCommands,
                    totalCommandsCount = summary.totalCommandsExecuted,
                    onSelectCommand = { selectedLogEntry = it }
                )
            }

            item { Spacer(modifier = Modifier.height(8.dp)) }
        }
    }
}

@Composable
private fun DeviceStatusOverviewCard(
    deviceInfo: DeviceInfoSnapshot,
    shizukuState: ShizukuState,
    summary: OptimizationSummary
) {
    val privilegeText = when (shizukuState) {
        is ShizukuState.Connected -> shizukuState.privilegeLabel
        ShizukuState.PermissionRequired -> "Permission Pending"
        ShizukuState.Disconnected -> "Binder Offline"
        ShizukuState.NotInstalled -> "Shizuku Missing"
    }
    val privilegeColor = when (shizukuState) {
        is ShizukuState.Connected -> if (shizukuState.isRoot) EmeraldOk else ElectricCyan
        ShizukuState.PermissionRequired -> AmberWarn
        else -> CoralDanger
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_device_overview_card"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = SlateSurface),
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            CyanContainer.copy(alpha = 0.28f),
                            SlateSurface,
                            IndigoContainer.copy(alpha = 0.22f)
                        )
                    )
                )
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(MaterialTheme.shapes.medium)
                            .background(CyanContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeveloperBoard,
                            contentDescription = "Device Hardware Overview",
                            tint = ElectricCyan,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "DEVICE STATUS",
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricCyan
                        )
                        Text(
                            text = "${deviceInfo.manufacturer} ${deviceInfo.model}",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Android ${deviceInfo.androidRelease} (API ${deviceInfo.sdkInt}) • ${deviceInfo.primaryAbi}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DeviceMetricTile(
                    label = "Privilege",
                    value = privilegeText,
                    accent = privilegeColor,
                    modifier = Modifier.weight(1f)
                )
                DeviceMetricTile(
                    label = "Freezer",
                    value = when (summary.freezerEnabled) {
                        true -> "Active"
                        false -> "Off"
                        null -> "Unprobed"
                    },
                    accent = when (summary.freezerEnabled) {
                        true -> EmeraldOk
                        false -> AmberWarn
                        null -> TextMuted
                    },
                    modifier = Modifier.weight(1f)
                )
                DeviceMetricTile(
                    label = "Anim Scale",
                    value = summary.animationScaleLabel,
                    accent = if (summary.animationScaleLabel == "0.5x") ElectricCyan else TextPrimary,
                    modifier = Modifier.weight(1f)
                )
            }

            Text(
                text = "Security Patch: ${deviceInfo.securityPatch}",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
        }
    }
}

@Composable
private fun DeviceMetricTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = TerminalBg.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                color = accent,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RecentOptimizationsSummaryCard(
    summary: OptimizationSummary,
    onNavigateTab: (AppTab) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_optimizations_summary_card"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = SlateSurface),
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "RECENT OPTIMIZATIONS",
                        style = MaterialTheme.typography.labelMedium,
                        color = IndigoAccent
                    )
                    Text(
                        text = "System Health & Tuning Summary",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                }
                StatusPill(
                    label = "${summary.successfulCommandsCount}/${summary.totalCommandsExecuted} OK",
                    containerColor = IndigoContainer,
                    contentColor = IndigoAccent
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SummaryRowItem(
                    icon = Icons.Rounded.Bolt,
                    title = "ART Speed-Profile Compiler",
                    status = summary.artStatus,
                    accent = ElectricCyan
                )
                SummaryRowItem(
                    icon = Icons.Rounded.Storage,
                    title = "NAND Flash Storage TRIM",
                    status = summary.trimStatus,
                    accent = EmeraldOk
                )
                SummaryRowItem(
                    icon = Icons.Rounded.AcUnit,
                    title = "Cached App CPU Freezer",
                    status = when (summary.freezerEnabled) {
                        true -> "Enabled (activity_manager.use_freezer=true)"
                        false -> "Disabled"
                        null -> "Connect Shizuku to probe"
                    },
                    accent = IndigoAccent
                )
                SummaryRowItem(
                    icon = Icons.Rounded.Animation,
                    title = "Window & Animator Scales",
                    status = summary.animationScaleLabel,
                    accent = ElectricCyan
                )
                SummaryRowItem(
                    icon = Icons.Rounded.Security,
                    title = "Background & Wake-Lock Guard",
                    status = "${summary.restrictedAppsCount} user apps restricted",
                    accent = AmberWarn
                )
                SummaryRowItem(
                    icon = Icons.Rounded.CleaningServices,
                    title = "Safe OEM Debloater",
                    status = "${summary.frozenSystemAppsCount} system packages frozen",
                    accent = CoralDanger
                )
            }

            HorizontalDivider(color = BorderSubtle)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickNavButton(
                    icon = Icons.Rounded.Tune,
                    label = "Tune-Up",
                    onClick = { onNavigateTab(AppTab.TUNE_UP) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_nav_tune_up")
                )
                QuickNavButton(
                    icon = Icons.Rounded.Memory,
                    label = "Guard",
                    onClick = { onNavigateTab(AppTab.APP_GUARD) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_nav_app_guard")
                )
                QuickNavButton(
                    icon = Icons.Rounded.Speed,
                    label = "Debloat",
                    onClick = { onNavigateTab(AppTab.DEBLOAT) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_nav_debloat")
                )
            }
        }
    }
}

@Composable
private fun SummaryRowItem(
    icon: ImageVector,
    title: String,
    status: String,
    accent: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .background(SlateElevated.copy(alpha = 0.6f))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = accent,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = status,
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun QuickNavButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier.minimumInteractiveComponentSize(),
        shape = MaterialTheme.shapes.small,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1
        )
    }
}

@Composable
private fun LastCommandsLogCard(
    commands: List<ShellLogEntry>,
    totalCommandsCount: Int,
    onSelectCommand: (ShellLogEntry) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dashboard_last_commands_card"),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = SlateSurface),
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = "Command history",
                        tint = ElectricCyan,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "SHIZUKU COMMAND LOG",
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricCyan
                        )
                        Text(
                            text = "Last 5 Executed Commands",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                    }
                }
                StatusPill(
                    label = "${commands.size} / $totalCommandsCount",
                    containerColor = SlateElevated,
                    contentColor = TextSecondary
                )
            }

            if (commands.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .background(TerminalBg)
                        .padding(vertical = 24.dp, horizontal = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Terminal,
                        contentDescription = "Empty command log",
                        tint = TextMuted,
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        text = "No Shizuku commands executed yet",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextSecondary
                    )
                    Text(
                        text = "Run a Tune-Up action, App Guard toggle, or Debloat action to see live command records here.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    commands.forEach { entry ->
                        CommandLogItemRow(
                            entry = entry,
                            onClick = { onSelectCommand(entry) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CommandLogItemRow(
    entry: ShellLogEntry,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(MaterialTheme.shapes.small)
            .clickable(onClick = onClick)
            .testTag("dashboard_log_item_${entry.id}"),
        shape = MaterialTheme.shapes.small,
        color = TerminalBg,
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "$ ${entry.command}",
                    fontFamily = JetBrainsMonoFamily,
                    style = MaterialTheme.typography.labelMedium,
                    color = ElectricCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = entry.outputPreview,
                    fontFamily = JetBrainsMonoFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = entry.timestampLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                    Text(
                        text = "• ${entry.durationMs}ms",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            StatusPill(
                label = if (entry.isSuccess) "EXIT 0" else "ERR ${entry.exitCode ?: -1}",
                containerColor = if (entry.isSuccess) EmeraldContainer else CoralContainer,
                contentColor = if (entry.isSuccess) EmeraldOk else CoralDanger
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "Inspect command output",
                tint = TextMuted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
