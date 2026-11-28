package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.LiveTerminalLine
import com.example.model.ShizukuState
import com.example.model.TuneUpState
import com.example.ui.components.LiveShellConsoleCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CyanContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldOk
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateElevated
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun TuneUpScreen(
    shizukuState: ShizukuState,
    tuneUpState: TuneUpState,
    artLiveProgressLine: String?,
    terminalLines: List<LiveTerminalLine>,
    onRunArtCompile: () -> Unit,
    onRunFstrim: () -> Unit,
    onToggleFreezer: (Boolean) -> Unit,
    onProbeSystemState: () -> Unit,
    onSetAnimationScale: (Float) -> Unit,
    onClearTerminal: () -> Unit,
    onBackToDashboard: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBackToDashboard)

    val isConnected = shizukuState is ShizukuState.Connected
    val anyBusy = tuneUpState.isArtCompiling ||
        tuneUpState.isTrimming ||
        tuneUpState.isCheckingFreezer ||
        tuneUpState.isUpdatingAnimation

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
            // 1. ART App Compiler Card
            item {
                TuneActionCard(
                    icon = Icons.Rounded.Bolt,
                    iconTint = ElectricCyan,
                    title = "ART App Compiler",
                    command = "cmd package compile -m speed-profile -a",
                    description = "Pre-compile installed APKs using runtime JIT profiles for faster cold app launches after OS or Play updates.",
                    statusLabel = tuneUpState.artStatusText
                ) {
                    AnimatedVisibility(visible = tuneUpState.isArtCompiling) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth(),
                                color = ElectricCyan,
                                trackColor = SlateElevated
                            )
                            Text(
                                text = artLiveProgressLine ?: "Compiling ART profiles...",
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Button(
                        onClick = onRunArtCompile,
                        enabled = isConnected && !tuneUpState.isArtCompiling,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("art_compile_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricCyan,
                            contentColor = ObsidianBg
                        )
                    ) {
                        if (tuneUpState.isArtCompiling) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = ObsidianBg
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Compiling Packages...")
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Run ART Speed-Profile Compile")
                        }
                    }
                }
            }

            // 2. Flash Storage TRIM Card
            item {
                TuneActionCard(
                    icon = Icons.Rounded.Storage,
                    iconTint = EmeraldOk,
                    title = "Flash Storage TRIM",
                    command = "sm fstrim",
                    description = "Trigger Storage Manager fstrim to discard unused NAND flash blocks and restore sustained write speeds.",
                    statusLabel = tuneUpState.trimStatusText
                ) {
                    FilledTonalButton(
                        onClick = onRunFstrim,
                        enabled = isConnected && !tuneUpState.isTrimming,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("fstrim_button"),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = EmeraldContainer,
                            contentColor = EmeraldOk
                        )
                    ) {
                        if (tuneUpState.isTrimming) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = EmeraldOk
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Trimming NAND Flash...")
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Storage,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Run Storage TRIM (sm fstrim)")
                        }
                    }
                }
            }

            // 3. Cached App Freezer Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = SlateSurface),
                    border = BorderStroke(1.dp, BorderSubtle)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AcUnit,
                                contentDescription = "Cached App Freezer",
                                tint = IndigoAccent,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Cached App Freezer",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "device_config activity_manager use_freezer",
                                    fontFamily = JetBrainsMonoFamily,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                            IconButton(
                                onClick = onProbeSystemState,
                                enabled = isConnected && !tuneUpState.isCheckingFreezer,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("probe_freezer_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Refresh freezer status",
                                    tint = TextSecondary
                                )
                            }
                            Switch(
                                checked = tuneUpState.freezerEnabled == true,
                                onCheckedChange = onToggleFreezer,
                                enabled = isConnected && !tuneUpState.isCheckingFreezer,
                                modifier = Modifier.testTag("freezer_switch"),
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = ObsidianBg,
                                    checkedTrackColor = EmeraldOk
                                )
                            )
                        }

                        Text(
                            text = "Freezes cached background app processes via cgroup v2 freezer so they consume zero CPU cycles while staying warm in memory.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val badgeLabel = when (tuneUpState.freezerEnabled) {
                                true -> "STATE: ENABLED (true)"
                                false -> "STATE: DISABLED (false)"
                                null -> "STATE: NOT PROBED"
                            }
                            StatusPill(
                                label = badgeLabel,
                                containerColor = when (tuneUpState.freezerEnabled) {
                                    true -> EmeraldContainer
                                    false -> AmberContainer
                                    null -> SlateElevated
                                },
                                contentColor = when (tuneUpState.freezerEnabled) {
                                    true -> EmeraldOk
                                    false -> AmberWarn
                                    null -> TextSecondary
                                }
                            )
                        }
                    }
                }
            }

            // 4. UI Animation Scale Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = SlateSurface),
                    border = BorderStroke(1.dp, BorderSubtle)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Animation,
                                    contentDescription = "UI Animation Scale",
                                    tint = ElectricCyan,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "UI Animation Scale",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "window / transition / animator scale",
                                        fontFamily = JetBrainsMonoFamily,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted
                                    )
                                }
                            }
                            StatusPill(
                                label = tuneUpState.currentScaleLabel,
                                containerColor = CyanContainer,
                                contentColor = ElectricCyan
                            )
                        }

                        Text(
                            text = "Switches global window, transition, and animator duration scales between 1.0x (default) and 0.5x (snappier navigation).",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val is1x = tuneUpState.windowAnimationScale == 1.0f
                            val is05x = tuneUpState.isFastScaleActive

                            OutlinedButton(
                                onClick = { onSetAnimationScale(1.0f) },
                                enabled = isConnected && !tuneUpState.isUpdatingAnimation,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("anim_scale_1x"),
                                border = BorderStroke(
                                    1.dp,
                                    if (is1x) ElectricCyan else BorderSubtle
                                ),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (is1x) CyanContainer.copy(alpha = 0.5f) else SlateElevated,
                                    contentColor = if (is1x) ElectricCyan else TextPrimary
                                )
                            ) {
                                Text("1.0x Standard")
                            }

                            OutlinedButton(
                                onClick = { onSetAnimationScale(0.5f) },
                                enabled = isConnected && !tuneUpState.isUpdatingAnimation,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("anim_scale_0_5x"),
                                border = BorderStroke(
                                    1.dp,
                                    if (is05x) ElectricCyan else BorderSubtle
                                ),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (is05x) CyanContainer.copy(alpha = 0.5f) else SlateElevated,
                                    contentColor = if (is05x) ElectricCyan else TextPrimary
                                )
                            ) {
                                Text("0.5x Snappy")
                            }
                        }
                    }
                }
            }

            // 5. Real-Time Shell Output Console
            item {
                LiveShellConsoleCard(
                    lines = terminalLines,
                    isBusy = anyBusy,
                    onClear = onClearTerminal
                )
            }

            item { Spacer(modifier = Modifier.height(8.dp)) }
        }
    }
}

@Composable
private fun TuneActionCard(
    icon: ImageVector,
    iconTint: androidx.compose.ui.graphics.Color,
    title: String,
    command: String,
    description: String,
    statusLabel: String,
    actionContent: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = SlateSurface),
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = iconTint,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = command,
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricCyan
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                StatusPill(
                    label = statusLabel,
                    containerColor = SlateElevated,
                    contentColor = TextSecondary
                )
            }

            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            actionContent()
        }
    }
}
