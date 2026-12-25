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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Star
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.LevelProgressEntity
import com.example.game.LevelCatalog
import com.example.game.LevelDefinition
import com.example.ui.MapUiState
import com.example.ui.components.PreLevelDialog
import com.example.ui.components.StarRow
import com.example.ui.components.SugarCircleIconButton
import com.example.ui.theme.BerryPrimary
import com.example.ui.theme.BerryPrimaryDark
import com.example.ui.theme.CaramelContainer
import com.example.ui.theme.CaramelGold
import com.example.ui.theme.CaramelGoldDark
import com.example.ui.theme.CocoaMuted
import com.example.ui.theme.CocoaText
import com.example.ui.theme.MintDark
import com.example.ui.theme.MintTertiary
import com.example.ui.theme.OnCaramelContainer
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun LevelMapScreen(
    uiState: MapUiState,
    onBack: () -> Unit,
    onPlayLevel: (Int) -> Unit,
    onClaimChest: (Int) -> Unit,
    onDismissMessage: () -> Unit,
) {
    var selectedLevel by remember { mutableStateOf<LevelDefinition?>(null) }
    val scrollState = rememberScrollState()
    val levels = remember(uiState.totalLevelCount, uiState.settings.liveLevelsVersion) {
        LevelCatalog.allLevels
    }
    val progressMap = remember(uiState.levels) { uiState.levels.associateBy { it.levelNumber } }

    LaunchedEffect(uiState.messageBanner) {
        if (uiState.messageBanner != null) {
            delay(2800)
            onDismissMessage()
        }
    }

    // Auto-scroll toward bottom (where Level 1 starts) once rendered
    LaunchedEffect(uiState.highestUnlockedLevel) {
        delay(80)
        val fraction = 1f - ((uiState.highestUnlockedLevel - 1f) / levels.size.coerceAtLeast(1))
        val target = (scrollState.maxValue * fraction.coerceIn(0f, 1f)).toInt()
        scrollState.animateScrollTo(target)
    }

    val pulse = rememberInfiniteTransition(label = "map_pulse")
    val currentNodeScale by pulse.animateFloat(
        initialValue = 1f,
        targetValue = 1.1f,
        animationSpec = infiniteRepeatable(tween(800), RepeatMode.Reverse),
        label = "current_node_scale",
    )

    val bgPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_candy_kingdom_bg) else null
    val rowStepDp = 104.dp
    val totalHeightDp = rowStepDp * levels.size + 140.dp
    val density = LocalDensity.current

    Box(modifier = Modifier.fillMaxSize()) {
        AsyncImage(
            model = R.drawable.img_candy_kingdom_bg,
            contentDescription = stringResource(R.string.desc_bg_kingdom),
            placeholder = bgPreview,
            error = bgPreview,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0x45FFFFFF), Color(0x28FFF4FA), Color(0x55FFE6F3))
                    )
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            // Sticky top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                SugarCircleIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.desc_back),
                    onClick = onBack,
                    tag = "map_back_button",
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.94f),
                    shadowElevation = 6.dp,
                    modifier = Modifier.border(2.dp, Color.White, RoundedCornerShape(50)),
                ) {
                    Text(
                        text = stringResource(R.string.action_level_map),
                        style = MaterialTheme.typography.titleLarge,
                        color = BerryPrimary,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.94f),
                    shadowElevation = 6.dp,
                    modifier = Modifier.border(2.dp, CaramelGold.copy(alpha = 0.65f), RoundedCornerShape(50)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(Icons.Rounded.Star, null, tint = CaramelGold, modifier = Modifier.size(18.dp))
                        Text(
                            text = "${uiState.totalStars}",
                            style = MaterialTheme.typography.titleMedium,
                            color = CocoaText,
                        )
                    }
                }
            }

            // Scrollable winding path
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scrollState),
            ) {
                val canvasWidthPx = with(density) { maxWidth.toPx() }
                val stepPx = with(density) { rowStepDp.toPx() }
                val topPadPx = with(density) { 80.dp.toPx() }
                val ampPx = (canvasWidthPx * 0.27f).coerceAtMost(with(density) { 120.dp.toPx() })
                val centerX = canvasWidthPx / 2f

                // Compute level centers from bottom (Level 1) to top (Level 20)
                val centers = remember(canvasWidthPx, stepPx, topPadPx) {
                    levels.associate { def ->
                        val idxFromTop = levels.size - def.number
                        val x = centerX + (sin((def.number - 1) * 0.95) * ampPx).toFloat()
                        val y = topPadPx + idxFromTop * stepPx
                        def.number to Offset(x, y)
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(totalHeightDp),
                ) {
                    // Dotted winding candy trail
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val path = Path()
                        levels.sortedBy { it.number }.forEachIndexed { idx, def ->
                            val pt = centers[def.number] ?: return@forEachIndexed
                            if (idx == 0) {
                                path.moveTo(pt.x, pt.y)
                            } else {
                                val prev = centers[def.number - 1]!!
                                val midY = (prev.y + pt.y) / 2f
                                path.cubicTo(prev.x, midY, pt.x, midY, pt.x, pt.y)
                            }
                        }
                        // Soft cream road base
                        drawPath(
                            path = path,
                            color = Color.White.copy(alpha = 0.85f),
                            style = Stroke(width = 34f, cap = StrokeCap.Round),
                        )
                        // Berry dashed trail
                        drawPath(
                            path = path,
                            color = BerryPrimary.copy(alpha = 0.45f),
                            style = Stroke(
                                width = 10f,
                                cap = StrokeCap.Round,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(22f, 20f)),
                            ),
                        )
                    }

                    // Level Nodes & Milestone Chests
                    levels.forEach { def ->
                        val pt = centers[def.number] ?: return@forEach
                        val prog = progressMap[def.number]
                        val unlocked = prog?.unlocked ?: (def.number == 1)
                        val cleared = prog?.cleared ?: false
                        val stars = prog?.stars ?: 0
                        val isCurrent = unlocked && def.number == uiState.highestUnlockedLevel
                        val nodeSizePx = with(density) { 74.dp.toPx() }

                        Column(
                            modifier = Modifier
                                .offset {
                                    IntOffset(
                                        (pt.x - nodeSizePx / 2f).roundToInt(),
                                        (pt.y - nodeSizePx / 2f).roundToInt(),
                                    )
                                }
                                .width(74.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            LevelNodeBubble(
                                number = def.number,
                                unlocked = unlocked,
                                cleared = cleared,
                                isCurrent = isCurrent,
                                scale = if (isCurrent) currentNodeScale else 1f,
                                onClick = {
                                    if (unlocked) {
                                        selectedLevel = def
                                    }
                                },
                            )
                            Spacer(Modifier.height(2.dp))
                            if (cleared) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color.White.copy(alpha = 0.9f),
                                ) {
                                    StarRow(
                                        earned = stars,
                                        starSize = 14.dp,
                                        spacing = 1.dp,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                    )
                                }
                            } else if (def.hasMilestoneChest) {
                                val chestClaimed = def.number in uiState.claimedChests
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (chestClaimed) Color.White.copy(alpha = 0.8f) else CaramelContainer,
                                    modifier = Modifier.border(1.5.dp, CaramelGold, RoundedCornerShape(50)),
                                ) {
                                    Text(
                                        text = if (chestClaimed) "OPENED" else "CHEST",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = OnCaramelContainer,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }

                        // Side Milestone Chest button
                        if (def.hasMilestoneChest) {
                            val chestClaimed = def.number in uiState.claimedChests
                            val chestOffsetX = if (pt.x > centerX) -with(density) { 86.dp.toPx() } else with(density) { 86.dp.toPx() }
                            val chestSizePx = with(density) { 48.dp.toPx() }
                            Box(
                                modifier = Modifier
                                    .offset {
                                        IntOffset(
                                            (pt.x + chestOffsetX - chestSizePx / 2f).roundToInt(),
                                            (pt.y - chestSizePx / 2f).roundToInt(),
                                        )
                                    }
                                    .size(50.dp)
                                    .shadow(if (cleared && !chestClaimed) 10.dp else 4.dp, RoundedCornerShape(16.dp))
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        when {
                                            chestClaimed -> Color.White.copy(alpha = 0.85f)
                                            cleared -> CaramelGold
                                            else -> Color(0xFFE7DCE2)
                                        }
                                    )
                                    .border(2.dp, Color.White, RoundedCornerShape(16.dp))
                                    .testTag("chest_level_${def.number}")
                                    .clickable(enabled = cleared && !chestClaimed) {
                                        onClaimChest(def.number)
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (chestClaimed) Icons.Rounded.CheckCircle else Icons.Rounded.CardGiftcard,
                                    contentDescription = stringResource(R.string.label_milestone_chest),
                                    tint = when {
                                        chestClaimed -> MintTertiary
                                        cleared -> Color.White
                                        else -> CocoaMuted
                                    },
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Toast pill
        AnimatedVisibility(
            visible = uiState.messageBanner != null,
            enter = slideInVertically { -it } + fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(top = 72.dp, start = 20.dp, end = 20.dp),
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

    val previewLevel = selectedLevel
    if (previewLevel != null) {
        PreLevelDialog(
            level = previewLevel,
            progress = progressMap[previewLevel.number],
            onPlay = {
                selectedLevel = null
                onPlayLevel(previewLevel.number)
            },
            onDismiss = { selectedLevel = null },
        )
    }
}

@Composable
private fun LevelNodeBubble(
    number: Int,
    unlocked: Boolean,
    cleared: Boolean,
    isCurrent: Boolean,
    scale: Float,
    onClick: () -> Unit,
) {
    val topColor = when {
        isCurrent -> Color(0xFFFFDE57)
        cleared -> Color(0xFF39E8C8)
        unlocked -> Color(0xFFFF5CA5)
        else -> Color(0xFFDCD1D7)
    }
    val bottomColor = when {
        isCurrent -> CaramelGold
        cleared -> MintTertiary
        unlocked -> BerryPrimary
        else -> Color(0xFFC0B1B9)
    }
    val rimColor = when {
        isCurrent -> CaramelGoldDark
        cleared -> MintDark
        unlocked -> BerryPrimaryDark
        else -> Color(0xFF9E8E97)
    }

    Box(
        modifier = Modifier
            .size(62.dp)
            .scale(scale)
            .testTag("level_node_$number")
            .clickable(enabled = unlocked, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        // 3D base rim
        Box(
            modifier = Modifier
                .size(58.dp)
                .offset(y = 3.dp)
                .shadow(if (unlocked) 8.dp else 2.dp, CircleShape)
                .clip(CircleShape)
                .background(rimColor),
        )
        // Glossy face
        Box(
            modifier = Modifier
                .size(58.dp)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(topColor, bottomColor)))
                .border(3.dp, Color.White, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            // Top shine
            Box(
                modifier = Modifier
                    .width(26.dp)
                    .height(9.dp)
                    .align(Alignment.TopCenter)
                    .padding(top = 5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.4f)),
            )
            if (unlocked) {
                Text(
                    text = number.toString(),
                    style = MaterialTheme.typography.headlineMedium,
                    color = if (isCurrent) Color(0xFF4A2C00) else Color.White,
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = stringResource(R.string.desc_locked),
                    tint = Color.White,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}
