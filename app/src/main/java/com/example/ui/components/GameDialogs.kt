package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.LevelProgressEntity
import com.example.game.CandyColor
import com.example.game.GoalProgress
import com.example.game.GoalSpec
import com.example.game.LevelDefinition
import com.example.game.SpecialType
import com.example.update.AppUpdateInfo
import com.example.ui.theme.BerryContainer
import com.example.ui.theme.BerryPrimary
import com.example.ui.theme.CaramelContainer
import com.example.ui.theme.CaramelGold
import com.example.ui.theme.CocoaMuted
import com.example.ui.theme.CocoaText
import com.example.ui.theme.CoralWarning
import com.example.ui.theme.CreamSurfaceHigh
import com.example.ui.theme.JellyLightRim
import com.example.ui.theme.JellyLightTint
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MintTertiary
import com.example.ui.theme.OnCaramelContainer
import com.example.ui.theme.OnMintContainer

@Composable
private fun SugarDialogCard(
    title: String,
    subtitle: String? = null,
    onDismiss: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Dialog(
        onDismissRequest = { onDismiss?.invoke() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 420.dp)
                .shadow(16.dp, RoundedCornerShape(30.dp))
                .border(3.dp, Color.White, RoundedCornerShape(30.dp)),
            shape = RoundedCornerShape(30.dp),
            color = CreamSurfaceHigh,
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Glossy berry header ribbon
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(listOf(Color(0xFFFF4D9E), BerryPrimary))
                        )
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                ) {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                        )
                        if (subtitle != null) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.9f),
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                    if (onDismiss != null) {
                        SugarCircleIconButton(
                            icon = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.action_close),
                            onClick = onDismiss,
                            containerColor = Color.White.copy(alpha = 0.25f),
                            tint = Color.White,
                            tag = "dialog_close_button",
                            modifier = Modifier.align(Alignment.CenterEnd),
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    content()
                }
            }
        }
    }
}

@Composable
fun PreLevelDialog(
    level: LevelDefinition,
    progress: LevelProgressEntity?,
    onPlay: () -> Unit,
    onDismiss: () -> Unit,
) {
    SugarDialogCard(
        title = stringResource(R.string.label_level_title, level.number),
        subtitle = level.title,
        onDismiss = onDismiss,
    ) {
        StarRow(
            earned = progress?.stars ?: 0,
            starSize = 34.dp,
            spacing = 8.dp,
        )
        if ((progress?.bestScore ?: 0) > 0) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.label_best, progress?.bestScore ?: 0),
                style = MaterialTheme.typography.labelMedium,
                color = CocoaMuted,
            )
        }
        Spacer(Modifier.height(14.dp))

        // Info chips row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            InfoBadge(
                label = stringResource(R.string.label_moves),
                value = level.moves.toString(),
                containerColor = BerryContainer,
                textColor = BerryPrimary,
            )
            InfoBadge(
                label = "BOARD",
                value = "${level.size}×${level.size}",
                containerColor = MintContainer,
                textColor = OnMintContainer,
            )
            if (level.hasMilestoneChest) {
                InfoBadge(
                    label = "CHEST",
                    value = "BONUS",
                    containerColor = CaramelContainer,
                    textColor = OnCaramelContainer,
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.label_goals),
            style = MaterialTheme.typography.labelMedium,
            color = CocoaMuted,
        )
        Spacer(Modifier.height(8.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            level.goals.forEach { goal ->
                GoalPreviewChip(goal = goal)
            }
        }

        Spacer(Modifier.height(22.dp))
        SugarPillButton(
            text = stringResource(R.string.action_play),
            icon = Icons.Rounded.PlayArrow,
            onClick = onPlay,
            modifier = Modifier.fillMaxWidth(),
            tag = "prelevel_play_button",
        )
    }
}

@Composable
private fun InfoBadge(
    label: String,
    value: String,
    containerColor: Color,
    textColor: Color,
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(containerColor)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = textColor.copy(alpha = 0.8f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            color = textColor,
        )
    }
}

@Composable
private fun GoalPreviewChip(goal: GoalSpec) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFFFFF2F8))
            .border(1.5.dp, Color(0xFFF6C2DC), RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        when (goal) {
            is GoalSpec.Score -> {
                Icon(Icons.Rounded.Star, contentDescription = null, tint = CaramelGold, modifier = Modifier.size(22.dp))
                Text("${goal.target}", style = MaterialTheme.typography.titleMedium, color = CocoaText)
            }
            is GoalSpec.CollectCandy -> {
                CandyBadgeIcon(color = goal.color, size = 22.dp)
                Text("${goal.target}", style = MaterialTheme.typography.titleMedium, color = CocoaText)
            }
            is GoalSpec.ClearJelly -> {
                JellySquareIcon(size = 22.dp)
                Text("${goal.target}", style = MaterialTheme.typography.titleMedium, color = CocoaText)
            }
        }
    }
}

@Composable
fun JellySquareIcon(size: androidx.compose.ui.unit.Dp = 22.dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(6.dp))
            .background(JellyLightTint)
            .border(2.dp, JellyLightRim, RoundedCornerShape(6.dp)),
    ) {
        Icon(
            imageVector = Icons.Rounded.GridOn,
            contentDescription = "Frosted jelly",
            tint = Color.White.copy(alpha = 0.8f),
            modifier = Modifier.size(size * 0.72f).align(Alignment.Center),
        )
    }
}

@Composable
fun VictoryDialog(
    level: LevelDefinition,
    score: Int,
    stars: Int,
    bestScore: Int,
    awardedBonusBooster: Boolean,
    hasNextLevel: Boolean,
    onNext: () -> Unit,
    onReplay: () -> Unit,
    onMap: () -> Unit,
) {
    var popped by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { popped = true }
    val scale by animateFloatAsState(
        targetValue = if (popped) 1f else 0.75f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 400f),
        label = "victory_scale",
    )

    SugarDialogCard(
        title = stringResource(R.string.label_victory),
        subtitle = stringResource(R.string.label_level_title, level.number),
    ) {
        Column(
            modifier = Modifier.scale(scale),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            StarRow(earned = stars, starSize = 46.dp, spacing = 8.dp)
            Spacer(Modifier.height(14.dp))
            Text(
                text = score.toString(),
                style = MaterialTheme.typography.displayMedium,
                color = BerryPrimary,
            )
            Text(
                text = stringResource(R.string.label_best, bestScore),
                style = MaterialTheme.typography.bodyMedium,
                color = CocoaMuted,
            )

            if (awardedBonusBooster) {
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(CaramelContainer)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Rounded.CardGiftcard, contentDescription = null, tint = OnCaramelContainer, modifier = Modifier.size(18.dp))
                    Text(
                        text = "3-Star Bonus: +1 Hammer!",
                        style = MaterialTheme.typography.labelLarge,
                        color = OnCaramelContainer,
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
            if (hasNextLevel) {
                SugarPillButton(
                    text = stringResource(R.string.action_next_level),
                    icon = Icons.Rounded.PlayArrow,
                    onClick = onNext,
                    modifier = Modifier.fillMaxWidth(),
                    tag = "victory_next_button",
                )
                Spacer(Modifier.height(10.dp))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SugarCreamButton(
                    text = stringResource(R.string.action_replay),
                    icon = Icons.Rounded.Refresh,
                    onClick = onReplay,
                    modifier = Modifier.weight(1f),
                    height = 48.dp,
                    tag = "victory_replay_button",
                )
                SugarMintButton(
                    text = "Map",
                    icon = Icons.Rounded.Map,
                    onClick = onMap,
                    modifier = Modifier.weight(1f),
                    height = 48.dp,
                    tag = "victory_map_button",
                )
            }
        }
    }
}

@Composable
fun OutOfMovesDialog(
    goals: List<GoalProgress>,
    onRetry: () -> Unit,
    onMap: () -> Unit,
) {
    SugarDialogCard(
        title = stringResource(R.string.label_out_of_moves),
        subtitle = stringResource(R.string.label_out_of_moves_desc),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            goals.forEach { gp ->
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (gp.completed) MintContainer else Color(0xFFFFEDF1))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    when (val spec = gp.spec) {
                        is GoalSpec.Score -> Icon(Icons.Rounded.Star, null, tint = CaramelGold, modifier = Modifier.size(20.dp))
                        is GoalSpec.CollectCandy -> CandyBadgeIcon(spec.color, size = 20.dp)
                        is GoalSpec.ClearJelly -> JellySquareIcon(size = 20.dp)
                    }
                    Text(
                        text = if (gp.completed) "Done" else "${gp.remaining} left",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (gp.completed) OnMintContainer else CoralWarning,
                    )
                }
            }
        }
        Spacer(Modifier.height(22.dp))
        SugarPillButton(
            text = stringResource(R.string.action_retry),
            icon = Icons.Rounded.Refresh,
            onClick = onRetry,
            modifier = Modifier.fillMaxWidth(),
            tag = "lose_retry_button",
        )
        Spacer(Modifier.height(10.dp))
        SugarCreamButton(
            text = stringResource(R.string.action_map),
            icon = Icons.Rounded.Map,
            onClick = onMap,
            modifier = Modifier.fillMaxWidth(),
            height = 48.dp,
            tag = "lose_map_button",
        )
    }
}

@Composable
fun PauseDialog(
    soundEnabled: Boolean,
    hapticsEnabled: Boolean,
    onToggleSound: () -> Unit,
    onToggleHaptics: () -> Unit,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onHowToPlay: () -> Unit,
    onMap: () -> Unit,
) {
    SugarDialogCard(
        title = stringResource(R.string.label_paused),
        onDismiss = onResume,
    ) {
        ToggleRow(
            icon = Icons.Rounded.VolumeUp,
            label = stringResource(R.string.label_sound_fx),
            checked = soundEnabled,
            onToggle = { onToggleSound() },
            tag = "pause_sound_switch",
        )
        Spacer(Modifier.height(8.dp))
        ToggleRow(
            icon = Icons.Rounded.Vibration,
            label = stringResource(R.string.label_haptics),
            checked = hapticsEnabled,
            onToggle = { onToggleHaptics() },
            tag = "pause_haptics_switch",
        )
        Spacer(Modifier.height(18.dp))
        SugarPillButton(
            text = stringResource(R.string.action_resume),
            icon = Icons.Rounded.PlayArrow,
            onClick = onResume,
            modifier = Modifier.fillMaxWidth(),
            tag = "pause_resume_button",
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SugarCreamButton(
                text = "Restart",
                icon = Icons.Rounded.Refresh,
                onClick = onRestart,
                modifier = Modifier.weight(1f),
                height = 48.dp,
                tag = "pause_restart_button",
            )
            SugarMintButton(
                text = "Map",
                icon = Icons.Rounded.Home,
                onClick = onMap,
                modifier = Modifier.weight(1f),
                height = 48.dp,
                tag = "pause_map_button",
            )
        }
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = onHowToPlay, modifier = Modifier.testTag("pause_help_button")) {
            Icon(Icons.Rounded.HelpOutline, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.label_how_to_play), style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
fun SettingsDialog(
    soundEnabled: Boolean,
    hapticsEnabled: Boolean,
    currentVersion: String,
    githubRepo: String,
    liveLevelsVersion: String,
    isSyncing: Boolean,
    syncStatusText: String?,
    onSaveRepoAndSync: (String) -> Unit,
    onCheckNow: () -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onHowToPlay: () -> Unit,
    onResetRequest: () -> Unit,
    onDismiss: () -> Unit,
) {
    var repoInput by remember(githubRepo) { mutableStateOf(githubRepo) }

    SugarDialogCard(
        title = stringResource(R.string.label_settings),
        subtitle = "Sugar Pop v$currentVersion" + if (liveLevelsVersion.isNotBlank()) "  •  Levels v$liveLevelsVersion" else "",
        onDismiss = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ToggleRow(
                icon = Icons.Rounded.VolumeUp,
                label = stringResource(R.string.label_sound_fx),
                checked = soundEnabled,
                onToggle = onToggleSound,
                tag = "settings_sound_switch",
            )
            Spacer(Modifier.height(8.dp))
            ToggleRow(
                icon = Icons.Rounded.Vibration,
                label = stringResource(R.string.label_haptics),
                checked = hapticsEnabled,
                onToggle = onToggleHaptics,
                tag = "settings_haptics_switch",
            )

            Spacer(Modifier.height(14.dp))

            // Auto-Update & Live Levels Config Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFFFFF2F8))
                    .border(1.5.dp, Color(0xFFF6C2DC), RoundedCornerShape(18.dp))
                    .padding(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SystemUpdate,
                        contentDescription = null,
                        tint = BerryPrimary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "Auto-Update & Live Levels",
                        style = MaterialTheme.typography.titleMedium,
                        color = CocoaText,
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Enter your public GitHub repo (username/repo) to check APK releases and sync live_levels.json.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CocoaMuted,
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = repoInput,
                    onValueChange = { repoInput = it },
                    singleLine = true,
                    placeholder = { Text("username/sugar-pop", style = MaterialTheme.typography.bodyMedium) },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BerryPrimary,
                        unfocusedBorderColor = Color(0xFFE7B3CD),
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_repo_input"),
                )
                if (!syncStatusText.isNullOrBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = syncStatusText,
                        style = MaterialTheme.typography.labelMedium,
                        color = BerryPrimary,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SugarPillButton(
                        text = if (isSyncing) "Syncing..." else "Save & Sync",
                        icon = Icons.Rounded.Sync,
                        onClick = { onSaveRepoAndSync(repoInput) },
                        enabled = !isSyncing,
                        height = 44.dp,
                        modifier = Modifier.weight(1.2f),
                        tag = "settings_save_sync_button",
                    )
                    SugarCreamButton(
                        text = "Check",
                        icon = Icons.Rounded.Refresh,
                        onClick = onCheckNow,
                        height = 44.dp,
                        modifier = Modifier.weight(0.8f),
                        tag = "settings_check_update_button",
                    )
                }
                if (isSyncing) {
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = BerryPrimary,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Contacting GitHub...", style = MaterialTheme.typography.labelSmall, color = CocoaMuted)
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            SugarMintButton(
                text = stringResource(R.string.label_how_to_play),
                icon = Icons.Rounded.HelpOutline,
                onClick = onHowToPlay,
                modifier = Modifier.fillMaxWidth(),
                height = 48.dp,
                tag = "settings_help_button",
            )
            Spacer(Modifier.height(6.dp))
            TextButton(
                onClick = onResetRequest,
                modifier = Modifier.testTag("settings_reset_button"),
            ) {
                Icon(
                    Icons.Rounded.DeleteForever,
                    contentDescription = null,
                    tint = CoralWarning,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    stringResource(R.string.action_reset_progress),
                    style = MaterialTheme.typography.labelLarge,
                    color = CoralWarning,
                )
            }
        }
    }
}

@Composable
fun UpdateAvailableDialog(
    updateInfo: AppUpdateInfo,
    onUpdateNow: (String) -> Unit,
    onLater: () -> Unit,
    onSkipVersion: () -> Unit,
) {
    SugarDialogCard(
        title = "Update Available!",
        subtitle = "${updateInfo.releaseTitle} (${updateInfo.latestVersion})",
        onDismiss = onLater,
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(CaramelContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.CloudDownload,
                contentDescription = "New version ready to download",
                tint = BerryPrimary,
                modifier = Modifier.size(34.dp),
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = updateInfo.releaseNotes,
            style = MaterialTheme.typography.bodyLarge,
            color = CocoaText,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (updateInfo.isDirectApk) {
                "Downloads the latest APK safely via your browser. Your saved progress stays intact!"
            } else {
                "Opens the official GitHub Release page so you can download the newest APK."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = CocoaMuted,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(18.dp))
        SugarPillButton(
            text = "Update Now",
            icon = Icons.Rounded.CloudDownload,
            onClick = { onUpdateNow(updateInfo.downloadUrl) },
            modifier = Modifier.fillMaxWidth(),
            tag = "update_now_button",
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SugarCreamButton(
                text = "Later",
                onClick = onLater,
                height = 46.dp,
                modifier = Modifier.weight(1f),
                tag = "update_later_button",
            )
            TextButton(
                onClick = onSkipVersion,
                modifier = Modifier.weight(1f).testTag("update_skip_button"),
            ) {
                Text("Skip Version", style = MaterialTheme.typography.labelLarge, color = CocoaMuted)
            }
        }
    }
}

@Composable
private fun ToggleRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    checked: Boolean,
    onToggle: (Boolean) -> Unit,
    tag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFFFFF2F8))
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(Color.White),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = BerryPrimary, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = CocoaText,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = checked,
            onCheckedChange = onToggle,
            modifier = Modifier.testTag(tag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = MintTertiary,
            ),
        )
    }
}

@Composable
fun HowToPlayDialog(onDismiss: () -> Unit) {
    SugarDialogCard(
        title = stringResource(R.string.label_how_to_play),
        subtitle = "Swipe or tap to match 3 or more",
        onDismiss = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SpecialRecipeRow(
                title = "Match 4 in a Row",
                desc = "Creates a Striped Candy that blasts an entire row or column.",
                icon = { CandyBadgeIcon(CandyColor.RED, SpecialType.STRIPED_H, size = 34.dp) },
            )
            SpecialRecipeRow(
                title = "Match L or T Shape",
                desc = "Creates a Wrapped Candy that explodes a 3×3 burst.",
                icon = { CandyBadgeIcon(CandyColor.BLUE, SpecialType.WRAPPED, size = 34.dp) },
            )
            SpecialRecipeRow(
                title = "Match 5 in a Line",
                desc = "Creates a Color Bomb! Swap with any color to clear all of it.",
                icon = { CandyBadgeIcon(CandyColor.PURPLE, SpecialType.COLOR_BOMB, size = 34.dp) },
            )
            SpecialRecipeRow(
                title = "Special + Special",
                desc = "Swap two special candies together for mega cross or full-board blasts!",
                icon = {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(CaramelContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = CaramelGold, modifier = Modifier.size(22.dp))
                    }
                },
            )
            SpecialRecipeRow(
                title = "Frosted Jelly Tiles",
                desc = "Match candies on top of icy blue squares to break them (1 or 2 layers).",
                icon = { JellySquareIcon(size = 32.dp) },
            )
        }
        Spacer(Modifier.height(16.dp))
        SugarPillButton(
            text = "Got It!",
            icon = Icons.Rounded.Bolt,
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth(),
            height = 48.dp,
            tag = "howtoplay_done_button",
        )
    }
}

@Composable
private fun SpecialRecipeRow(
    title: String,
    desc: String,
    icon: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFFFFF3F9))
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(modifier = Modifier.size(38.dp), contentAlignment = Alignment.Center) { icon() }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = CocoaText)
            Text(desc, style = MaterialTheme.typography.bodyMedium, color = CocoaMuted)
        }
    }
}

@Composable
fun ResetConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(R.string.label_reset_title),
                style = MaterialTheme.typography.titleLarge,
                color = CocoaText,
            )
        },
        text = {
            Text(
                stringResource(R.string.label_reset_body),
                style = MaterialTheme.typography.bodyLarge,
                color = CocoaMuted,
            )
        },
        confirmButton = {
            TextButton(onClick = onConfirm, modifier = Modifier.testTag("reset_confirm_button")) {
                Text(stringResource(R.string.action_reset_confirm), color = CoralWarning, style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag("reset_cancel_button")) {
                Text(stringResource(R.string.action_cancel), color = CocoaText, style = MaterialTheme.typography.labelLarge)
            }
        },
        containerColor = CreamSurfaceHigh,
        shape = RoundedCornerShape(24.dp),
    )
}
