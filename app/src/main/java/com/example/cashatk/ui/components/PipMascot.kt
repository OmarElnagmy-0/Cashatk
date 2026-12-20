package com.example.cashatk.ui.components

import android.graphics.BitmapFactory
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.cashatk.R
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.sin

/** All behavior here is cosmetic; no app or conversation state is changed. */
enum class PipActivity { Idle, Welcome, Listening, Thinking, Celebrate, Alert }
enum class PipScene { Welcome, Home, Transactions, Analytics, Planning, Chat }

private enum class PipClip(val drawable: Int, val columns: Int, val rows: Int, val row: Int) {
    Wave(R.drawable.pip_greetings, 3, 2, 0),
    Coin(R.drawable.pip_greetings, 3, 2, 1),
    Receipt(R.drawable.pip_adventures, 3, 3, 0),
    Inspect(R.drawable.pip_adventures, 3, 3, 1),
    Flag(R.drawable.pip_adventures, 3, 3, 2),
    Mood(R.drawable.pip, 2, 2, 0)
}

@Composable
fun PipMascot(
    mood: Int,
    size: Int,
    modifier: Modifier = Modifier,
    activity: PipActivity = PipActivity.Idle,
    reactionKey: Any? = Unit,
    interactive: Boolean = true,
    scene: PipScene = PipScene.Chat,
    isArabic: Boolean = false
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val effectiveScene = if (activity == PipActivity.Welcome) PipScene.Welcome else scene
    val baseClip = when {
        activity == PipActivity.Alert || mood >= 2 -> PipClip.Mood
        activity == PipActivity.Celebrate -> PipClip.Coin
        activity == PipActivity.Thinking -> PipClip.Inspect
        activity == PipActivity.Listening -> PipClip.Wave
        else -> when (effectiveScene) {
            PipScene.Welcome, PipScene.Chat -> PipClip.Wave
            PipScene.Home -> PipClip.Coin
            PipScene.Transactions -> PipClip.Receipt
            PipScene.Analytics -> PipClip.Inspect
            PipScene.Planning -> PipClip.Flag
        }
    }
    var pets by remember { mutableIntStateOf(0) }
    var clip by remember { mutableStateOf(baseClip) }
    var frame by remember { mutableIntStateOf(0) }
    var bubble by remember { mutableStateOf<String?>(null) }
    var bubbleText by remember { mutableStateOf("") }
    var performing by remember { mutableStateOf(false) }
    val hop = remember { Animatable(0f) }
    val infinite = rememberInfiniteTransition(label = "Pip breathing")
    val phase by infinite.animateFloat(
        0f, (2 * PI).toFloat(),
        infiniteRepeatable(androidx.compose.animation.core.tween(3600, easing = LinearEasing)),
        label = "Pip breath"
    )
    val sprite = remember(context, clip.drawable) {
        BitmapFactory.decodeResource(context.resources, clip.drawable).asImageBitmap()
    }

    LaunchedEffect(effectiveScene, activity, reactionKey, pets, mood, lifecycleOwner, isArabic) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            clip = baseClip
            frame = 0
            bubble = null
            performing = false
            // Frame playback also honors the system's disabled-animation setting.
            if (currentCoroutineContext()[MotionDurationScale]?.scaleFactor == 0f) return@repeatOnLifecycle
            var act = 0
            while (currentCoroutineContext().isActive) {
                val greeting = baseClip != PipClip.Mood && act > 0 && act % 3 == 0 && activity != PipActivity.Thinking
                clip = when {
                    pets > 0 && act == 0 -> PipClip.Coin
                    greeting -> PipClip.Wave
                    else -> baseClip
                }
                performing = true
                bubble = when {
                    pets > 0 && act == 0 -> if (isArabic) "يا سلام!" else "Hehe! ♥"
                    activity == PipActivity.Listening -> if (isArabic) "سامعك!" else "I'm listening!"
                    clip == PipClip.Wave -> if (isArabic) "أهلاً!" else if (act % 2 == 0) "Hi!" else "Hey, you!"
                    clip == PipClip.Coin -> if (isArabic) "هوب!" else "Catch!"
                    clip == PipClip.Receipt -> if (isArabic) "نشوف كده..." else "Let's see…"
                    clip == PipClip.Inspect -> if (isArabic) "هممم..." else "Hmm…"
                    clip == PipClip.Flag -> if (isArabic) "يلا نبدأ!" else "Let's do this!"
                    else -> if (isArabic) "أنا معاك" else "I'm here."
                }
                bubbleText = bubble.orEmpty()
                val frames = when (clip) {
                    PipClip.Wave -> intArrayOf(0, 1, 2, 1, 2, 1, 0)
                    PipClip.Coin -> intArrayOf(0, 1, 2, 0, 1, 2)
                    PipClip.Receipt -> intArrayOf(0, 1, 0, 1, 1, 2)
                    PipClip.Inspect -> intArrayOf(0, 1, 1, 2, 1, 2)
                    PipClip.Flag -> intArrayOf(0, 1, 1, 2, 2, 0)
                    PipClip.Mood -> intArrayOf(0)
                }
                for (nextFrame in frames) {
                    frame = nextFrame
                    delay(if (clip == PipClip.Wave) 230L else 340L)
                }
                delay(600)
                bubble = null
                performing = false
                frame = 0
                // Quiet pauses make these little performances feel spontaneous, not frantic.
                delay(if (activity == PipActivity.Thinking) 650L else 3200L + (act % 3) * 900L)
                act++
            }
        }
    }
    LaunchedEffect(reactionKey, pets, effectiveScene) {
        hop.snapTo(1f)
        hop.animateTo(0f, spring(dampingRatio = 0.4f, stiffness = 180f))
    }
    val touch = if (interactive) Modifier
        .semantics { contentDescription = if (isArabic) "بيب" else "Pip" }
        .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            role = Role.Button,
            onClickLabel = if (isArabic) "العب مع بيب" else "Play with Pip",
            onClick = { pets++ }
        ) else Modifier

    Box(modifier.size(size.dp).then(touch)) {
        Canvas(Modifier.fillMaxSize()) {
            drawOval(
                Color(0xFF568BA6).copy(alpha = 0.12f),
                topLeft = Offset(this.size.width * 0.26f, this.size.height * 0.94f),
                size = Size(this.size.width * 0.48f, this.size.height * 0.035f)
            )
        }
        // Explicit fill is essential inside wrappers: the sprite must never measure to zero.
        Canvas(Modifier.fillMaxSize().graphicsLayer {
            val breath = sin(phase)
            translationY = -size.dp.toPx() * (0.008f * breath + hop.value * 0.07f)
            rotationZ = (if (performing) 1.2f else 0.5f) * breath + hop.value * 6f
            scaleX = 1f + breath * 0.008f - hop.value * 0.03f
            scaleY = 1f - breath * 0.006f + hop.value * 0.04f
        }) {
            val cellWidth = sprite.width / clip.columns
            val cellHeight = sprite.height / clip.rows
            val column = if (clip == PipClip.Mood) mood.coerceIn(0, 3) % 2 else frame
            val row = if (clip == PipClip.Mood) mood.coerceIn(0, 3) / 2 else clip.row
            drawImage(
                image = sprite,
                srcOffset = IntOffset(column * cellWidth, row * cellHeight),
                srcSize = IntSize(cellWidth, cellHeight),
                dstSize = IntSize(this.size.width.toInt(), this.size.height.toInt())
            )
        }
        if (size >= 80) {
            AnimatedVisibility(
                visible = bubble != null,
                enter = fadeIn() + scaleIn(initialScale = 0.7f),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.TopCenter)
                    .offset(y = (-23).dp).wrapContentWidth(unbounded = true)
            ) {
                Text(
                    text = bubbleText,
                    color = Color(0xFF253858),
                    fontSize = if (size >= 120) 14.sp else 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    modifier = Modifier
                        .background(Color(0xFFF4EBD5), RoundedCornerShape(14.dp, 14.dp, 14.dp, 2.dp))
                        .padding(horizontal = 11.dp, vertical = 6.dp)
                )
            }
        }
    }
}
