package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.game.BoosterType
import com.example.game.GamePhase
import com.example.game.GoalProgress
import com.example.game.GoalSpec
import com.example.game.GridPos
import com.example.game.LevelCatalog
import com.example.ui.GameUiState
import com.example.ui.components.CandyBadgeIcon
import com.example.ui.components.HowToPlayDialog
import com.example.ui.components.JellySquareIcon
import com.example.ui.components.OutOfMovesDialog
import com.example.ui.components.PauseDialog
import com.example.ui.components.SugarCircleIconButton
import com.example.ui.components.VictoryDialog
import com.example.ui.components.drawCandyPiece
import com.example.ui.components.palette
import com.example.ui.theme.BerryContainer
import com.example.ui.theme.BerryPrimary
import com.example.ui.theme.BoardFramePink
import com.example.ui.theme.BoardTileAlt
import com.example.ui.theme.BoardTileLight
import com.example.ui.theme.CaramelContainer
import com.example.ui.theme.CaramelGold
import com.example.ui.theme.CocoaMuted
import com.example.ui.theme.CocoaText
import com.example.ui.theme.CoralWarning
import com.example.ui.theme.JellyDoubleRim
import com.example.ui.theme.JellyDoubleTint
import com.example.ui.theme.JellyLightRim
import com.example.ui.theme.JellyLightTint
import com.example.ui.theme.MintContainer
import com.example.ui.theme.MintDark
import com.example.ui.theme.MintTertiary
import com.example.ui.theme.OnMintContainer
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun GameScreen(
    uiState: GameUiState,
    onCellTapped: (GridPos) -> Unit,
    onSwipe: (GridPos, GridPos) -> Unit,
    onBoosterClick: (BoosterType) -> Unit,
    onCancelBooster: () -> Unit,
    onRestartLevel: () -> Unit,
    onNextLevel: (Int) -> Unit,
    onBackToMap: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleHaptics: () -> Unit,
) {
    var showPause by remember { mutableStateOf(false) }
    var showHowToPlay by remember { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current

    // System back button opens Pause instead of abruptly dropping the player's board
    BackHandler {
        when {
            showHowToPlay -> showHowToPlay = false
            uiState.armedBooster != null -> onCancelBooster()
            uiState.phase == GamePhase.VICTORY || uiState.phase == GamePhase.OUT_OF_MOVES -> onBackToMap()
            else -> showPause = !showPause
        }
    }

    LaunchedEffect(uiState.hapticCount) {
        if (uiState.hapticCount > 0 && uiState.hapticsEnabled) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    // Subtle board shake on big blasts / combos
    val shakeOffset = remember { Animatable(0f) }
    LaunchedEffect(uiState.shakeCount) {
        if (uiState.shakeCount > 0) {
            shakeOffset.snapTo(9f)
            shakeOffset.animateTo(-7f, tween(45))
            shakeOffset.animateTo(5f, tween(45))
            shakeOffset.animateTo(-3f, tween(40))
            shakeOffset.animateTo(0f, tween(40))
        }
    }

    val shimmerTransition = rememberInfiniteTransition(label = "board_shimmer")
    val shimmerPhase by shimmerTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400), RepeatMode.Restart),
        label = "shimmer_phase",
    )
    val pulsePhase by shimmerTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(720, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse_phase",
    )

    val fxProgress = remember { Animatable(0f) }
    LaunchedEffect(uiState.particles, uiState.lasers, uiState.shockwaves, uiState.arcs) {
        if (uiState.particles.isNotEmpty() || uiState.lasers.isNotEmpty() ||
            uiState.shockwaves.isNotEmpty() || uiState.arcs.isNotEmpty()
        ) {
            fxProgress.snapTo(0f)
            fxProgress.animateTo(1f, tween(260, easing = FastOutSlowInEasing))
        }
    }

    val bgPreview = if (LocalInspectionMode.current) painterResource(R.drawable.img_game_board_bg) else null

    Box(modifier = Modifier.fillMaxSize()) {
        AsyncImage(
            model = R.drawable.img_game_board_bg,
            contentDescription = stringResource(R.string.desc_bg_board),
            placeholder = bgPreview,
            error = bgPreview,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .widthIn(max = 560.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top Frosted HUD Card
            GameHudHeader(
                uiState = uiState,
                lowMovesPulse = if (uiState.movesLeft <= 5) pulsePhase else 0f,
                onPause = { showPause = true },
            )

            Spacer(Modifier.height(10.dp))

            // Compact Goal + Star Progress strip
            StarProgressBar(
                score = uiState.score,
                starScores = uiState.level.starScores,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            )

            Spacer(Modifier.weight(1f))

            // Center Interactive Candy Board
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset { IntOffset(shakeOffset.value.roundToInt(), 0) },
                contentAlignment = Alignment.Center,
            ) {
                CandyBoardView(
                    uiState = uiState,
                    shimmerPhase = shimmerPhase,
                    pulsePhase = pulsePhase,
                    fxProgress = fxProgress.value,
                    onCellTapped = onCellTapped,
                    onSwipe = onSwipe,
                )

                // Floating Combo Celebration Banner
                androidx.compose.animation.AnimatedVisibility(
                    visible = uiState.comboBanner != null,
                    enter = scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy)) + fadeIn(),
                    exit = scaleOut() + fadeOut(),
                    modifier = Modifier.align(Alignment.Center),
                ) {
                    Text(
                        text = uiState.comboBanner.orEmpty(),
                        style = MaterialTheme.typography.displayMedium.copy(
                            shadow = Shadow(
                                color = BerryPrimary.copy(alpha = 0.7f),
                                offset = Offset(0f, 6f),
                                blurRadius = 14f,
                            ),
                        ),
                        color = CaramelGold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.88f))
                            .border(3.dp, BerryPrimary, RoundedCornerShape(50))
                            .padding(horizontal = 24.dp, vertical = 8.dp),
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // Status / Armed Booster Banner
            Box(
                modifier = Modifier.height(36.dp),
                contentAlignment = Alignment.Center,
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = uiState.statusBanner != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (uiState.armedBooster != null) BerryPrimary else Color.White.copy(alpha = 0.94f),
                        shadowElevation = 6.dp,
                        modifier = Modifier.border(2.dp, Color.White, RoundedCornerShape(50)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = uiState.statusBanner.orEmpty(),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (uiState.armedBooster != null) Color.White else BerryPrimary,
                            )
                            if (uiState.armedBooster != null) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.action_cancel),
                                    tint = Color.White,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(18.dp)
                                        .clickable { onCancelBooster() },
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.weight(1f))

            // Bottom Booster Dock
            BoosterDock(
                boosters = uiState.boosters,
                armed = uiState.armedBooster,
                onClick = onBoosterClick,
            )

            Spacer(Modifier.height(6.dp))
        }
    }

    if (showPause) {
        PauseDialog(
            soundEnabled = uiState.soundEnabled,
            hapticsEnabled = uiState.hapticsEnabled,
            onToggleSound = onToggleSound,
            onToggleHaptics = onToggleHaptics,
            onResume = { showPause = false },
            onRestart = {
                showPause = false
                onRestartLevel()
            },
            onHowToPlay = {
                showPause = false
                showHowToPlay = true
            },
            onMap = {
                showPause = false
                onBackToMap()
            },
        )
    }

    if (showHowToPlay) {
        HowToPlayDialog(onDismiss = { showHowToPlay = false })
    }

    if (uiState.phase == GamePhase.VICTORY) {
        val nextNum = uiState.level.number + 1
        VictoryDialog(
            level = uiState.level,
            score = uiState.score,
            stars = uiState.earnedStars,
            bestScore = uiState.bestScore,
            awardedBonusBooster = uiState.awardedBonusBooster,
            hasNextLevel = nextNum <= LevelCatalog.allLevels.size,
            onNext = { onNextLevel(nextNum) },
            onReplay = onRestartLevel,
            onMap = onBackToMap,
        )
    }

    if (uiState.phase == GamePhase.OUT_OF_MOVES) {
        OutOfMovesDialog(
            goals = uiState.goals,
            onRetry = onRestartLevel,
            onMap = onBackToMap,
        )
    }
}

@Composable
private fun GameHudHeader(
    uiState: GameUiState,
    lowMovesPulse: Float,
    onPause: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(2.5.dp, Color.White, RoundedCornerShape(26.dp)),
        shape = RoundedCornerShape(26.dp),
        color = Color.White.copy(alpha = 0.88f),
        shadowElevation = 8.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Moves Bubble
            val isLow = uiState.movesLeft <= 5
            Column(
                modifier = Modifier
                    .scale(1f + lowMovesPulse * 0.08f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (isLow) Color(0xFFFFE1E7) else BerryContainer)
                    .border(2.dp, if (isLow) CoralWarning else BerryPrimary.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(R.string.label_moves),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isLow) CoralWarning else BerryPrimary,
                )
                Text(
                    text = uiState.movesLeft.toString(),
                    style = MaterialTheme.typography.headlineMedium,
                    color = if (isLow) CoralWarning else BerryPrimary,
                    modifier = Modifier.testTag("moves_counter"),
                )
            }

            Spacer(Modifier.width(10.dp))

            // Level & Goals
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "LEVEL ${uiState.level.number}  •  ${uiState.score}",
                    style = MaterialTheme.typography.labelMedium,
                    color = CocoaMuted,
                    modifier = Modifier.testTag("score_counter"),
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    uiState.goals.forEach { gp ->
                        GoalPill(gp)
                    }
                }
            }

            Spacer(Modifier.width(8.dp))

            SugarCircleIconButton(
                icon = Icons.Rounded.Pause,
                contentDescription = stringResource(R.string.desc_pause),
                onClick = onPause,
                containerColor = BerryContainer.copy(alpha = 0.7f),
                tint = BerryPrimary,
                tag = "game_pause_button",
            )
        }
    }
}

@Composable
private fun GoalPill(goal: GoalProgress) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (goal.completed) MintContainer else Color(0xFFFFF2F8))
            .border(1.5.dp, if (goal.completed) MintTertiary else BoardFramePink, RoundedCornerShape(14.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        when (val spec = goal.spec) {
            is GoalSpec.Score -> Icon(Icons.Rounded.Star, null, tint = CaramelGold, modifier = Modifier.size(18.dp))
            is GoalSpec.CollectCandy -> CandyBadgeIcon(spec.color, size = 18.dp)
            is GoalSpec.ClearJelly -> JellySquareIcon(size = 18.dp)
        }
        if (goal.completed) {
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = "Goal completed",
                tint = MintDark,
                modifier = Modifier.size(16.dp),
            )
        } else {
            Text(
                text = goal.remaining.toString(),
                style = MaterialTheme.typography.titleMedium,
                color = CocoaText,
            )
        }
    }
}

@Composable
private fun StarProgressBar(
    score: Int,
    starScores: Triple<Int, Int, Int>,
    modifier: Modifier = Modifier,
) {
    val maxScore = starScores.third.coerceAtLeast(1)
    val fraction by animateFloatAsState(
        targetValue = (score.toFloat() / maxScore).coerceIn(0f, 1f),
        animationSpec = tween(280),
        label = "star_progress",
    )

    BoxWithConstraints(
        modifier = modifier.height(26.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        val barWidth = maxWidth
        // Track
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .clip(RoundedCornerShape(50))
                .background(Color.White.copy(alpha = 0.85f))
                .border(2.dp, Color.White, RoundedCornerShape(50)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(Brush.horizontalGradient(listOf(BerryPrimary, CaramelGold))),
            )
        }

        // 3 Star markers positioned along bar
        val thresholds = listOf(starScores.first, starScores.second, starScores.third)
        thresholds.forEach { threshold ->
            val pos = (threshold.toFloat() / maxScore).coerceIn(0.15f, 0.96f)
            val earned = score >= threshold
            Icon(
                imageVector = Icons.Rounded.Star,
                contentDescription = null,
                tint = if (earned) CaramelGold else Color(0xFFD2C3CC),
                modifier = Modifier
                    .offset(x = barWidth * pos - 12.dp)
                    .size(24.dp)
                    .shadow(if (earned) 4.dp else 0.dp, CircleShape),
            )
        }
    }
}

@Composable
private fun CandyBoardView(
    uiState: GameUiState,
    shimmerPhase: Float,
    pulsePhase: Float,
    fxProgress: Float,
    onCellTapped: (GridPos) -> Unit,
    onSwipe: (GridPos, GridPos) -> Unit,
) {
    val grid = uiState.grid
    if (grid.isEmpty()) return
    val size = uiState.level.size
    val density = LocalDensity.current

    val currentOnTap by rememberUpdatedState(onCellTapped)
    val currentOnSwipe by rememberUpdatedState(onSwipe)
    val currentGridSize by rememberUpdatedState(size)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .shadow(14.dp, RoundedCornerShape(26.dp))
            .border(4.dp, Color.White, RoundedCornerShape(26.dp)),
        shape = RoundedCornerShape(26.dp),
        color = Color(0xDDFCEAF3),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(6.dp)
                .clip(RoundedCornerShape(20.dp)),
        ) {
            val cellDp = maxWidth / size
            val cellPx = with(density) { cellDp.toPx() }

            // Unified tap + swipe gesture surface
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("candy_board")
                    .pointerInput(size, cellPx) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val startRow = (down.position.y / cellPx).toInt().coerceIn(0, currentGridSize - 1)
                            val startCol = (down.position.x / cellPx).toInt().coerceIn(0, currentGridSize - 1)
                            val startPos = GridPos(startRow, startCol)
                            var swiped = false
                            val threshold = cellPx * 0.28f

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull() ?: break
                                if (!change.pressed) {
                                    if (!swiped) {
                                        currentOnTap(startPos)
                                    }
                                    break
                                }
                                if (!swiped) {
                                    val dx = change.position.x - down.position.x
                                    val dy = change.position.y - down.position.y
                                    if (abs(dx) > threshold || abs(dy) > threshold) {
                                        val target = if (abs(dx) > abs(dy)) {
                                            GridPos(startRow, startCol + if (dx > 0) 1 else -1)
                                        } else {
                                            GridPos(startRow + if (dy > 0) 1 else -1, startCol)
                                        }
                                        swiped = true
                                        change.consume()
                                        if (target.row in 0 until currentGridSize && target.col in 0 until currentGridSize) {
                                            currentOnSwipe(startPos, target)
                                        }
                                    }
                                }
                            }
                        }
                    },
            ) {
                // Layer 1: Alternating frosted checkerboard tiles & jelly ice layers
                Canvas(modifier = Modifier.fillMaxSize()) {
                    for (r in 0 until size) {
                        for (c in 0 until size) {
                            val topLeft = Offset(c * cellPx, r * cellPx)
                            val pad = cellPx * 0.05f
                            val tileSize = Size(cellPx - pad * 2, cellPx - pad * 2)
                            val tileColor = if ((r + c) % 2 == 0) BoardTileLight else BoardTileAlt
                            drawRoundRect(
                                color = tileColor,
                                topLeft = Offset(topLeft.x + pad, topLeft.y + pad),
                                size = tileSize,
                                cornerRadius = CornerRadius(cellPx * 0.2f, cellPx * 0.2f),
                            )

                            val jelly = grid[r][c].jelly
                            if (jelly > 0) {
                                val tint = if (jelly >= 2) JellyDoubleTint else JellyLightTint
                                val rim = if (jelly >= 2) JellyDoubleRim else JellyLightRim
                                drawRoundRect(
                                    color = tint,
                                    topLeft = Offset(topLeft.x + pad, topLeft.y + pad),
                                    size = tileSize,
                                    cornerRadius = CornerRadius(cellPx * 0.22f, cellPx * 0.22f),
                                )
                                drawRoundRect(
                                    color = rim,
                                    topLeft = Offset(topLeft.x + pad, topLeft.y + pad),
                                    size = tileSize,
                                    cornerRadius = CornerRadius(cellPx * 0.22f, cellPx * 0.22f),
                                    style = Stroke(width = if (jelly >= 2) 5f else 3f),
                                )
                                if (jelly >= 2) {
                                    // Inner frost bevel for 2-layer jelly
                                    drawRoundRect(
                                        color = Color.White.copy(alpha = 0.72f),
                                        topLeft = Offset(topLeft.x + pad * 2.5f, topLeft.y + pad * 2.5f),
                                        size = Size(tileSize.width - pad * 3f, tileSize.height - pad * 3f),
                                        cornerRadius = CornerRadius(cellPx * 0.14f, cellPx * 0.14f),
                                        style = Stroke(width = 2.5f),
                                    )
                                }
                            }

                            val pos = GridPos(r, c)
                            if (pos == uiState.selectedCell) {
                                drawRoundRect(
                                    color = BerryPrimary,
                                    topLeft = Offset(topLeft.x + 2f, topLeft.y + 2f),
                                    size = Size(cellPx - 4f, cellPx - 4f),
                                    cornerRadius = CornerRadius(cellPx * 0.24f, cellPx * 0.24f),
                                    style = Stroke(width = 5f),
                                )
                            } else if (uiState.hintPair != null && (pos == uiState.hintPair.first || pos == uiState.hintPair.second)) {
                                drawRoundRect(
                                    color = CaramelGold.copy(alpha = 0.55f + 0.4f * pulsePhase),
                                    topLeft = Offset(topLeft.x + 2f, topLeft.y + 2f),
                                    size = Size(cellPx - 4f, cellPx - 4f),
                                    cornerRadius = CornerRadius(cellPx * 0.24f, cellPx * 0.24f),
                                    style = Stroke(width = 4f),
                                )
                            }
                        }
                    }
                }

                // Layer 2: Keyed spring-animated Candy Pieces
                for (r in 0 until size) {
                    for (c in 0 until size) {
                        val cell = grid[r][c]
                        val piece = cell.piece ?: continue
                        val pos = GridPos(r, c)
                        val isSelected = pos == uiState.selectedCell
                        val isClearing = pos in uiState.clearingCells
                        val isHint = uiState.hintPair != null && (pos == uiState.hintPair.first || pos == uiState.hintPair.second)

                        key(piece.id) {
                            val animX by animateDpAsState(
                                targetValue = cellDp * c,
                                animationSpec = spring(dampingRatio = 0.74f, stiffness = 460f),
                                label = "candy_x",
                            )
                            val animY by animateDpAsState(
                                targetValue = cellDp * r,
                                animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
                                label = "candy_y",
                            )
                            val targetScale = when {
                                isClearing -> 0.1f
                                isSelected -> 1.15f
                                isHint -> 1.0f + 0.09f * pulsePhase
                                else -> 1f
                            }
                            val animScale by animateFloatAsState(
                                targetValue = targetScale,
                                animationSpec = tween(if (isClearing) 200 else 140),
                                label = "candy_scale",
                            )
                            val animAlpha by animateFloatAsState(
                                targetValue = if (isClearing) 0f else 1f,
                                animationSpec = tween(190),
                                label = "candy_alpha",
                            )

                            Canvas(
                                modifier = Modifier
                                    .offset(x = animX, y = animY)
                                    .size(cellDp)
                                    .scale(animScale)
                                    .alpha(animAlpha),
                            ) {
                                drawCandyPiece(
                                    center = Offset(this.size.width / 2f, this.size.height / 2f),
                                    radius = this.size.minDimension * 0.40f,
                                    color = piece.color,
                                    special = piece.special,
                                    shimmerPhase = shimmerPhase,
                                )
                            }
                        }
                    }
                }

                // Layer 3: Laser Beams, Shockwaves, Rainbow Arcs & Sparkle Particles
                if (uiState.lasers.isNotEmpty() || uiState.shockwaves.isNotEmpty() ||
                    uiState.arcs.isNotEmpty() || uiState.particles.isNotEmpty()
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val fade = (1f - fxProgress).coerceIn(0f, 1f)

                        // Striped / Row Zap Lasers
                        uiState.lasers.forEach { beam ->
                            val col = beam.color.palette().base
                            if (beam.isHorizontal) {
                                val y = (beam.index + 0.5f) * cellPx
                                val thickness = cellPx * (0.48f * fade + 0.1f)
                                drawLine(
                                    color = col.copy(alpha = fade * 0.85f),
                                    start = Offset(0f, y),
                                    end = Offset(this.size.width, y),
                                    strokeWidth = thickness,
                                    cap = StrokeCap.Round,
                                )
                                drawLine(
                                    color = Color.White.copy(alpha = fade),
                                    start = Offset(0f, y),
                                    end = Offset(this.size.width, y),
                                    strokeWidth = thickness * 0.42f,
                                    cap = StrokeCap.Round,
                                )
                            } else {
                                val x = (beam.index + 0.5f) * cellPx
                                val thickness = cellPx * (0.48f * fade + 0.1f)
                                drawLine(
                                    color = col.copy(alpha = fade * 0.85f),
                                    start = Offset(x, 0f),
                                    end = Offset(x, this.size.height),
                                    strokeWidth = thickness,
                                    cap = StrokeCap.Round,
                                )
                                drawLine(
                                    color = Color.White.copy(alpha = fade),
                                    start = Offset(x, 0f),
                                    end = Offset(x, this.size.height),
                                    strokeWidth = thickness * 0.42f,
                                    cap = StrokeCap.Round,
                                )
                            }
                        }

                        // Shockwave rings
                        uiState.shockwaves.forEach { wave ->
                            val center = Offset((wave.center.col + 0.5f) * cellPx, (wave.center.row + 0.5f) * cellPx)
                            val radius = cellPx * wave.radiusCells * (0.2f + fxProgress * 0.9f)
                            drawCircle(
                                color = wave.color.palette().light.copy(alpha = fade),
                                radius = radius,
                                center = center,
                                style = Stroke(width = 12f * fade + 2f),
                            )
                        }

                        // Color Bomb electric arcs
                        uiState.arcs.forEach { arc ->
                            val from = Offset((arc.from.col + 0.5f) * cellPx, (arc.from.row + 0.5f) * cellPx)
                            val to = Offset((arc.to.col + 0.5f) * cellPx, (arc.to.row + 0.5f) * cellPx)
                            drawLine(
                                color = arc.color.palette().light.copy(alpha = fade),
                                start = from,
                                end = to,
                                strokeWidth = 8f * fade + 2f,
                                cap = StrokeCap.Round,
                            )
                        }

                        // Popping candy sparkle particles
                        uiState.particles.forEach { pt ->
                            val px = (pt.startCol + pt.vx * fxProgress * 1.4f) * cellPx
                            val py = (pt.startRow + pt.vy * fxProgress * 1.4f + fxProgress * fxProgress * 0.8f) * cellPx
                            val pr = cellPx * 0.14f * pt.sizeFactor * fade
                            if (pr > 1f) {
                                drawCircle(
                                    color = pt.color.palette().light.copy(alpha = fade),
                                    radius = pr,
                                    center = Offset(px, py),
                                )
                                drawCircle(
                                    color = Color.White.copy(alpha = fade),
                                    radius = pr * 0.45f,
                                    center = Offset(px, py),
                                )
                            }
                        }
                    }
                }

                // Layer 4: Floating score popups
                uiState.popups.forEach { pop ->
                    key(pop.id) {
                        Text(
                            text = pop.text,
                            style = MaterialTheme.typography.titleLarge.copy(
                                shadow = Shadow(
                                    color = Color.White,
                                    offset = Offset(0f, 2f),
                                    blurRadius = 6f,
                                ),
                            ),
                            color = pop.color?.palette()?.dark ?: BerryPrimary,
                            modifier = Modifier.offset(
                                x = cellDp * pop.pos.col,
                                y = cellDp * pop.pos.row - 10.dp,
                            ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BoosterDock(
    boosters: Map<BoosterType, Int>,
    armed: BoosterType?,
    onClick: (BoosterType) -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(2.5.dp, Color.White, RoundedCornerShape(28.dp)),
        shape = RoundedCornerShape(28.dp),
        color = Color.White.copy(alpha = 0.88f),
        shadowElevation = 8.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BoosterSlot(
                type = BoosterType.HAMMER,
                icon = Icons.Rounded.AutoFixHigh,
                count = boosters[BoosterType.HAMMER] ?: 0,
                isArmed = armed == BoosterType.HAMMER,
                accent = BerryPrimary,
                onClick = { onClick(BoosterType.HAMMER) },
            )
            BoosterSlot(
                type = BoosterType.ROW_BLAST,
                icon = Icons.Rounded.Bolt,
                count = boosters[BoosterType.ROW_BLAST] ?: 0,
                isArmed = armed == BoosterType.ROW_BLAST,
                accent = CaramelGold,
                onClick = { onClick(BoosterType.ROW_BLAST) },
            )
            BoosterSlot(
                type = BoosterType.SHUFFLE,
                icon = Icons.Rounded.Shuffle,
                count = boosters[BoosterType.SHUFFLE] ?: 0,
                isArmed = false,
                accent = MintTertiary,
                onClick = { onClick(BoosterType.SHUFFLE) },
            )
        }
    }
}

@Composable
private fun BoosterSlot(
    type: BoosterType,
    icon: ImageVector,
    count: Int,
    isArmed: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    val bg = when {
        isArmed -> accent
        count > 0 -> accent.copy(alpha = 0.14f)
        else -> Color(0xFFF0E8ED)
    }
    Column(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(20.dp))
            .background(bg)
            .border(
                width = if (isArmed) 3.dp else 1.5.dp,
                color = if (isArmed) Color.White else accent.copy(alpha = if (count > 0) 0.5f else 0.15f),
                shape = RoundedCornerShape(20.dp),
            )
            .testTag("booster_${type.name.lowercase()}")
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box {
            Icon(
                imageVector = icon,
                contentDescription = type.title,
                tint = when {
                    isArmed -> Color.White
                    count > 0 -> if (accent == CaramelGold) Color(0xFFB57700) else accent
                    else -> Color(0xFFB2A0AA)
                },
                modifier = Modifier.size(28.dp),
            )
            // Count badge
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 10.dp, y = (-6).dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(if (count > 0) BerryPrimary else Color(0xFF9F8E98))
                    .border(1.5.dp, Color.White, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                )
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = type.title,
            style = MaterialTheme.typography.labelSmall,
            color = if (isArmed) Color.White else CocoaText,
        )
    }
}
