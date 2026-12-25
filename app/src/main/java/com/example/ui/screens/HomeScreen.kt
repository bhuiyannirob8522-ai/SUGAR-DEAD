package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.MapUiState
import com.example.ui.components.HowToPlayDialog
import com.example.ui.components.ResetConfirmDialog
import com.example.ui.components.SettingsDialog
import com.example.ui.components.SugarCircleIconButton
import com.example.ui.components.SugarMintButton
import com.example.ui.components.SugarPillButton
import com.example.ui.theme.BerryPrimary
import com.example.ui.theme.CaramelContainer
import com.example.ui.theme.CaramelGold
import com.example.ui.theme.CocoaText
import com.example.ui.theme.MintDark
import com.example.ui.theme.MintTertiary
import com.example.ui.theme.OnCaramelContainer
import kotlinx.coroutines.delay

import android.content.Intent
import android.net.Uri
import androidx.compose.ui.platform.LocalContext
import com.example.ui.components.UpdateAvailableDialog
import com.example.update.LiveContentValidator

@Composable
fun HomeScreen(
    uiState: MapUiState,
    onPlayHighest: (Int) -> Unit,
    onOpenMap: () -> Unit,
    onClaimDaily: () -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onSaveRepoAndSync: (String) -> Unit,
    onCheckUpdatesNow: () -> Unit,
    onDismissUpdate: (remindLaterOnly: Boolean) -> Unit,
    onResetProgress: () -> Unit,
    onDismissMessage: () -> Unit,
) {
    val context = LocalContext.current
    var showSettings by remember { mutableStateOf(false) }
    var showHowToPlay by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.messageBanner) {
        if (uiState.messageBanner != null) {
            delay(2800)
            onDismissMessage()
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "home_pulse")
    val playScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(tween(950), RepeatMode.Reverse),
        label = "play_scale",
    )

    val bgPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_candy_kingdom_bg) else null
    val heroPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_home_hero) else null

    Box(modifier = Modifier.fillMaxSize()) {
        // Full-bleed Candy Kingdom background
        AsyncImage(
            model = R.drawable.img_candy_kingdom_bg,
            contentDescription = stringResource(R.string.desc_bg_kingdom),
            placeholder = bgPreview,
            error = bgPreview,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        // Subtle soft scrim for crisp foreground legibility
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0x55FFFFFF),
                            Color(0x28FFF4FA),
                            Color(0x78FFE6F3),
                        )
                    )
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .widthIn(max = 520.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top bar: Star counter + quick audio/help/settings
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.94f),
                    shadowElevation = 6.dp,
                    modifier = Modifier.border(2.dp, CaramelGold.copy(alpha = 0.7f), RoundedCornerShape(50)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = stringResource(R.string.desc_star_filled),
                            tint = CaramelGold,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "${uiState.totalStars} / ${uiState.maxStars}",
                            style = MaterialTheme.typography.titleMedium,
                            color = CocoaText,
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SugarCircleIconButton(
                        icon = if (uiState.settings.soundEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                        contentDescription = stringResource(
                            if (uiState.settings.soundEnabled) R.string.desc_sound_on else R.string.desc_sound_off
                        ),
                        onClick = { onToggleSound(!uiState.settings.soundEnabled) },
                        tint = if (uiState.settings.soundEnabled) BerryPrimary else Color(0xFF9E8795),
                        tag = "home_sound_button",
                    )
                    SugarCircleIconButton(
                        icon = Icons.Rounded.HelpOutline,
                        contentDescription = stringResource(R.string.desc_help),
                        onClick = { showHowToPlay = true },
                        tint = MintDark,
                        tag = "home_help_button",
                    )
                    SugarCircleIconButton(
                        icon = Icons.Rounded.Settings,
                        contentDescription = stringResource(R.string.desc_settings),
                        onClick = { showSettings = true },
                        tint = CocoaText,
                        tag = "home_settings_button",
                    )
                }
            }

            Spacer(Modifier.weight(0.5f))

            // Glossy Title
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.displayLarge.copy(
                    shadow = Shadow(
                        color = BerryPrimary.copy(alpha = 0.45f),
                        offset = Offset(0f, 8f),
                        blurRadius = 12f,
                    ),
                ),
                color = BerryPrimary,
            )
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.White.copy(alpha = 0.9f),
                modifier = Modifier.padding(top = 6.dp),
            ) {
                Text(
                    text = uiState.liveAnnouncement ?: stringResource(R.string.tagline),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (uiState.liveAnnouncement != null) BerryPrimary else CocoaText,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp),
                )
            }

            Spacer(Modifier.height(18.dp))

            // Framed Hero Candy Illustration
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(16.dp, RoundedCornerShape(30.dp))
                    .clip(RoundedCornerShape(30.dp))
                    .border(4.dp, Color.White, RoundedCornerShape(30.dp)),
            ) {
                AsyncImage(
                    model = R.drawable.img_home_hero,
                    contentDescription = stringResource(R.string.desc_home_hero),
                    placeholder = heroPreview,
                    error = heroPreview,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f),
                )
            }

            Spacer(Modifier.height(18.dp))

            // Daily Gift Banner Pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(6.dp, RoundedCornerShape(22.dp))
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        if (uiState.dailyRewardAvailable) CaramelContainer else Color.White.copy(alpha = 0.9f)
                    )
                    .border(
                        2.dp,
                        if (uiState.dailyRewardAvailable) CaramelGold else Color.White,
                        RoundedCornerShape(22.dp),
                    )
                    .testTag("home_daily_gift_card")
                    .clickable(enabled = uiState.dailyRewardAvailable) { onClaimDaily() }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            if (uiState.dailyRewardAvailable) CaramelGold else MintTertiary.copy(alpha = 0.16f)
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (uiState.dailyRewardAvailable) Icons.Rounded.CardGiftcard else Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = if (uiState.dailyRewardAvailable) Color.White else MintTertiary,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (uiState.dailyRewardAvailable) {
                            stringResource(R.string.label_daily_reward)
                        } else {
                            "Daily Gift Claimed"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = if (uiState.dailyRewardAvailable) OnCaramelContainer else CocoaText,
                    )
                    Text(
                        text = if (uiState.dailyRewardAvailable) {
                            stringResource(R.string.label_daily_desc)
                        } else {
                            "Come back tomorrow for more free boosters!"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (uiState.dailyRewardAvailable) OnCaramelContainer.copy(alpha = 0.8f) else CocoaText.copy(alpha = 0.65f),
                    )
                }
                if (uiState.dailyRewardAvailable) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = BerryPrimary,
                    ) {
                        Text(
                            text = stringResource(R.string.action_claim),
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.weight(0.6f))

            // Primary CTAs
            SugarPillButton(
                text = stringResource(R.string.action_play_level, uiState.highestUnlockedLevel),
                icon = Icons.Rounded.PlayArrow,
                onClick = { onPlayHighest(uiState.highestUnlockedLevel) },
                modifier = Modifier
                    .fillMaxWidth()
                    .scale(playScale),
                height = 60.dp,
                tag = "home_play_button",
            )
            Spacer(Modifier.height(12.dp))
            SugarMintButton(
                text = stringResource(R.string.action_level_map),
                icon = Icons.Rounded.Map,
                onClick = onOpenMap,
                modifier = Modifier.fillMaxWidth(),
                height = 54.dp,
                tag = "home_map_button",
            )

            Spacer(Modifier.height(12.dp))
        }

        // Floating toast message banner
        AnimatedVisibility(
            visible = uiState.messageBanner != null,
            enter = slideInVertically { -it } + fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(top = 74.dp, start = 24.dp, end = 24.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = BerryPrimary,
                shadowElevation = 10.dp,
                modifier = Modifier.border(2.dp, Color.White, RoundedCornerShape(50)),
            ) {
                Text(
                    text = uiState.messageBanner.orEmpty(),
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                )
            }
        }
    }

    if (showSettings) {
        SettingsDialog(
            soundEnabled = uiState.settings.soundEnabled,
            hapticsEnabled = uiState.settings.hapticsEnabled,
            currentVersion = uiState.currentVersionName,
            githubRepo = uiState.settings.githubRepo,
            liveLevelsVersion = uiState.settings.liveLevelsVersion,
            isSyncing = uiState.isSyncing,
            syncStatusText = uiState.syncStatusText,
            onSaveRepoAndSync = onSaveRepoAndSync,
            onCheckNow = onCheckUpdatesNow,
            onToggleSound = onToggleSound,
            onToggleHaptics = onToggleHaptics,
            onHowToPlay = {
                showSettings = false
                showHowToPlay = true
            },
            onResetRequest = {
                showSettings = false
                showResetConfirm = true
            },
            onDismiss = { showSettings = false },
        )
    }

    val updateInfo = uiState.availableUpdate
    if (updateInfo != null) {
        UpdateAvailableDialog(
            updateInfo = updateInfo,
            onUpdateNow = { url ->
                onDismissUpdate(true)
                if (LiveContentValidator.isSafeDownloadUrl(url)) {
                    runCatching {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                        context.startActivity(intent)
                    }
                }
            },
            onLater = { onDismissUpdate(true) },
            onSkipVersion = { onDismissUpdate(false) },
        )
    }

    if (showHowToPlay) {
        HowToPlayDialog(onDismiss = { showHowToPlay = false })
    }

    if (showResetConfirm) {
        ResetConfirmDialog(
            onConfirm = {
                showResetConfirm = false
                onResetProgress()
            },
            onDismiss = { showResetConfirm = false },
        )
    }
}
