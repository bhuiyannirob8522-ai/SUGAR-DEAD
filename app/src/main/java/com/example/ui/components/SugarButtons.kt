package com.example.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.BerryPrimary
import com.example.ui.theme.BerryPrimaryDark
import com.example.ui.theme.CaramelGold
import com.example.ui.theme.CaramelGoldDark
import com.example.ui.theme.CocoaMuted
import com.example.ui.theme.CocoaText
import com.example.ui.theme.MintDark
import com.example.ui.theme.MintTertiary

@Composable
fun SugarPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    topColor: Color = Color(0xFFFF4D9E),
    bottomColor: Color = BerryPrimary,
    rimColor: Color = BerryPrimaryDark,
    contentColor: Color = Color.White,
    enabled: Boolean = true,
    height: Dp = 56.dp,
    tag: String = "sugar_button",
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressOffset by animateDpAsState(
        targetValue = if (pressed && enabled) 3.dp else 0.dp,
        animationSpec = spring(stiffness = 700f),
        label = "btn_press",
    )

    val actualRim = if (enabled) rimColor else Color(0xFFB5A7AF)
    val actualTop = if (enabled) topColor else Color(0xFFE1D5DC)
    val actualBottom = if (enabled) bottomColor else Color(0xFFCBBBC4)
    val shape = RoundedCornerShape(28.dp)

    Box(
        modifier = modifier
            .height(height + 5.dp)
            .testTag(tag)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            ),
    ) {
        // 3D rim base
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .align(Alignment.BottomCenter)
                .shadow(elevation = if (enabled) 8.dp else 1.dp, shape = shape)
                .clip(shape)
                .background(actualRim),
        )
        // Glossy face
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .offset(y = pressOffset)
                .clip(shape)
                .background(Brush.verticalGradient(listOf(actualTop, actualBottom)))
                .border(2.dp, Color.White.copy(alpha = 0.55f), shape)
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            // Subtle top shine pill
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.76f)
                    .height(10.dp)
                    .align(Alignment.TopCenter)
                    .padding(top = 4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.28f)),
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.titleLarge,
                    color = contentColor,
                )
            }
        }
    }
}

@Composable
fun SugarMintButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    height: Dp = 52.dp,
    tag: String = "mint_button",
) {
    SugarPillButton(
        text = text,
        onClick = onClick,
        modifier = modifier,
        icon = icon,
        topColor = Color(0xFF39E8C8),
        bottomColor = MintTertiary,
        rimColor = MintDark,
        height = height,
        tag = tag,
    )
}

@Composable
fun SugarCreamButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    height: Dp = 52.dp,
    tag: String = "cream_button",
) {
    SugarPillButton(
        text = text,
        onClick = onClick,
        modifier = modifier,
        icon = icon,
        topColor = Color.White,
        bottomColor = Color(0xFFFFEDF6),
        rimColor = Color(0xFFE7B3CD),
        contentColor = CocoaText,
        height = height,
        tag = tag,
    )
}

@Composable
fun SugarGoldButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    height: Dp = 50.dp,
    tag: String = "gold_button",
) {
    SugarPillButton(
        text = text,
        onClick = onClick,
        modifier = modifier,
        icon = icon,
        topColor = Color(0xFFFFDE57),
        bottomColor = CaramelGold,
        rimColor = CaramelGoldDark,
        contentColor = Color(0xFF472900),
        height = height,
        tag = tag,
    )
}

@Composable
fun SugarCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = Color.White.copy(alpha = 0.94f),
    tint: Color = CocoaText,
    tag: String = "icon_button",
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .shadow(5.dp, CircleShape)
            .clip(CircleShape)
            .background(containerColor)
            .border(2.dp, Color.White, CircleShape)
            .testTag(tag)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(22.dp),
        )
    }
}

@Composable
fun StarRow(
    earned: Int,
    starSize: Dp = 20.dp,
    spacing: Dp = 2.dp,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(spacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (i in 1..3) {
            val isFilled = i <= earned
            Icon(
                imageVector = Icons.Rounded.Star,
                contentDescription = stringResource(
                    if (isFilled) R.string.desc_star_filled else R.string.desc_star_empty
                ),
                tint = if (isFilled) CaramelGold else CocoaMuted.copy(alpha = 0.28f),
                modifier = Modifier.size(starSize),
            )
        }
    }
}
