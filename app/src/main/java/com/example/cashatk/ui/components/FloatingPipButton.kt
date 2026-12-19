package com.example.cashatk.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.cashatk.ui.theme.ExpenseRed
import kotlinx.coroutines.delay

@Composable
fun FloatingPipButton(
    tabIndex: Int,
    mood: Int,
    hasPendingAlert: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "pipFloat")
    val bobY by infinite.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bobY"
    )

    var nudgeTarget by remember { mutableFloatStateOf(0f) }
    var lastTab by remember { mutableFloatStateOf(tabIndex.toFloat()) }
    LaunchedEffect(tabIndex) {
        val dir = if (tabIndex >= lastTab) -14f else 14f
        lastTab = tabIndex.toFloat()
        nudgeTarget = dir
        delay(170)
        nudgeTarget = 0f
    }

    val nudgeX by animateFloatAsState(
        targetValue = nudgeTarget,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "nudgeX"
    )
    val tilt by animateFloatAsState(
        targetValue = if (nudgeTarget == 0f) 0f else if (nudgeTarget < 0f) -8f else 8f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "tilt"
    )

    Box(
        modifier = modifier
            .offset(x = nudgeX.dp, y = bobY.dp)
            .size(62.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        PipMascot(
            mood = mood,
            size = 56,
            modifier = Modifier.rotate(tilt)
        )
        if (hasPendingAlert) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-2).dp)
                    .size(12.dp)
                    .background(ExpenseRed, CircleShape)
                    .border(2.dp, Color.White, CircleShape)
            )
        }
    }
}
