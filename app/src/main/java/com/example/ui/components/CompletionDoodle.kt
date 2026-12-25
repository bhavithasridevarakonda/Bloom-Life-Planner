package com.example.ui.components

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.DoodleEvent
import com.example.data.DoodleKind
import com.example.ui.theme.BloomTextMain
import com.example.ui.theme.DoodleCloud
import com.example.ui.theme.DoodleCream
import com.example.ui.theme.DoodleGold
import com.example.ui.theme.DoodleHeart
import com.example.ui.theme.DoodleLavender
import com.example.ui.theme.DoodleLeaf
import com.example.ui.theme.DoodleMint
import com.example.ui.theme.DoodlePink
import com.example.ui.theme.DoodleRose
import com.example.ui.theme.DoodleSky
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun CompletionDoodle(
    event: DoodleEvent,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
) {
    val context = LocalContext.current
    val reducedMotion = remember(context) {
        val scale = runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            )
        }.getOrDefault(1f)
        scale == 0f
    }

    val scaleAnim = remember(event.id) { Animatable(if (reducedMotion) 1f else 0.25f) }
    val floatY = remember(event.id) { Animatable(0f) }
    val alphaAnim = remember(event.id) { Animatable(1f) }
    val wiggle = remember(event.id) { Animatable(0f) }

    LaunchedEffect(event.id) {
        if (reducedMotion) {
            kotlinx.coroutines.delay(900L)
            alphaAnim.animateTo(0f, tween(300))
        } else {
            launch {
                scaleAnim.animateTo(
                    targetValue = 1.12f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium,
                    ),
                )
                scaleAnim.animateTo(1f, tween(200))
            }
            launch {
                floatY.animateTo(
                    targetValue = -36f,
                    animationSpec = tween(durationMillis = 1350, easing = FastOutSlowInEasing),
                )
            }
            launch {
                wiggle.animateTo(12f, tween(180))
                wiggle.animateTo(-10f, tween(220))
                wiggle.animateTo(4f, tween(200))
                wiggle.animateTo(0f, tween(200))
            }
            launch {
                kotlinx.coroutines.delay(850L)
                alphaAnim.animateTo(0f, tween(500))
            }
        }
    }

    Canvas(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = scaleAnim.value
                scaleY = scaleAnim.value
                translationY = floatY.value
                rotationZ = wiggle.value
                alpha = alphaAnim.value
            },
    ) {
        when (event.kind) {
            DoodleKind.FLOWER -> drawFlowerDoodle()
            DoodleKind.STAR -> drawStarDoodle()
            DoodleKind.HEART -> drawHeartDoodle()
            DoodleKind.CLOUD -> drawCloudDoodle()
            DoodleKind.SPROUT -> drawSproutDoodle()
            DoodleKind.BUTTERFLY -> drawButterflyDoodle()
            DoodleKind.SPARKLES -> drawSparklesDoodle()
            DoodleKind.DAISY -> drawDaisyDoodle()
        }
    }
}

/** Tiny static brand blossom used in the Bloom header. */
@Composable
fun BloomLogoFlower(
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
) {
    Canvas(modifier = modifier.size(size)) {
        drawFlowerDoodle()
    }
}

private fun DrawScope.drawFlowerDoodle() {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val petalOffset = size.minDimension * 0.24f
    val petalRadius = size.minDimension * 0.19f
    for (i in 0 until 5) {
        val angle = (i * 72.0 - 90.0) * PI / 180.0
        val px = cx + (cos(angle) * petalOffset).toFloat()
        val py = cy + (sin(angle) * petalOffset).toFloat()
        drawCircle(color = DoodlePink, radius = petalRadius, center = Offset(px, py))
        drawCircle(
            color = DoodleLavender.copy(alpha = 0.55f),
            radius = petalRadius * 0.48f,
            center = Offset(px, py),
        )
    }
    drawCircle(color = DoodleGold, radius = size.minDimension * 0.17f, center = Offset(cx, cy))
    drawCircle(
        color = DoodleCream,
        radius = size.minDimension * 0.08f,
        center = Offset(cx - size.minDimension * 0.04f, cy - size.minDimension * 0.04f),
    )
}

private fun DrawScope.drawDaisyDoodle() {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val rx = size.minDimension * 0.11f
    val ry = size.minDimension * 0.23f
    for (i in 0 until 8) {
        rotate(degrees = i * 45f, pivot = Offset(cx, cy)) {
            drawOval(
                color = DoodleCloud,
                topLeft = Offset(cx - rx, cy - size.minDimension * 0.43f),
                size = Size(rx * 2f, ry * 2f),
            )
            drawOval(
                color = DoodlePink.copy(alpha = 0.3f),
                topLeft = Offset(cx - rx, cy - size.minDimension * 0.43f),
                size = Size(rx * 2f, ry * 2f),
                style = Stroke(width = size.minDimension * 0.025f),
            )
        }
    }
    drawCircle(color = DoodleGold, radius = size.minDimension * 0.20f, center = Offset(cx, cy))
    drawSmile(cx, cy + size.minDimension * 0.02f, size.minDimension * 0.10f)
}

private fun DrawScope.drawStarDoodle() {
    val cx = size.width / 2f
    val cy = size.height / 2f
    val outer = size.minDimension * 0.44f
    val inner = size.minDimension * 0.20f
    val path = Path()
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) outer else inner
        val angle = (i * 36.0 - 90.0) * PI / 180.0
        val x = cx + (cos(angle) * r).toFloat()
        val y = cy + (sin(angle) * r).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color = DoodleGold)
    drawPath(path, color = DoodleCream.copy(alpha = 0.8f), style = Stroke(width = size.minDimension * 0.04f))
    drawSmile(cx, cy + size.minDimension * 0.03f, size.minDimension * 0.09f)
}

private fun DrawScope.drawHeartDoodle() {
    val w = size.width
    val h = size.height
    val path = Path().apply {
        moveTo(w * 0.5f, h * 0.86f)
        cubicTo(w * 0.12f, h * 0.62f, w * 0.08f, h * 0.25f, w * 0.34f, h * 0.20f)
        cubicTo(w * 0.44f, h * 0.18f, w * 0.50f, h * 0.28f, w * 0.50f, h * 0.34f)
        cubicTo(w * 0.50f, h * 0.28f, w * 0.56f, h * 0.18f, w * 0.66f, h * 0.20f)
        cubicTo(w * 0.92f, h * 0.25f, w * 0.88f, h * 0.62f, w * 0.5f, h * 0.86f)
        close()
    }
    drawPath(path, color = DoodleHeart)
    drawCircle(
        color = Color.White.copy(alpha = 0.6f),
        radius = w * 0.07f,
        center = Offset(w * 0.34f, h * 0.34f),
    )
    drawMiniSparkle(Offset(w * 0.80f, h * 0.18f), w * 0.09f, DoodleGold)
}

private fun DrawScope.drawCloudDoodle() {
    val w = size.width
    val h = size.height
    drawRoundRect(
        color = DoodleCloud,
        topLeft = Offset(w * 0.14f, h * 0.46f),
        size = Size(w * 0.72f, h * 0.30f),
        cornerRadius = CornerRadius(h * 0.18f, h * 0.18f),
    )
    drawCircle(color = DoodleCloud, radius = w * 0.20f, center = Offset(w * 0.36f, h * 0.46f))
    drawCircle(color = DoodleCloud, radius = w * 0.23f, center = Offset(w * 0.58f, h * 0.42f))
    drawRoundRect(
        color = DoodleSky.copy(alpha = 0.45f),
        topLeft = Offset(w * 0.14f, h * 0.46f),
        size = Size(w * 0.72f, h * 0.30f),
        cornerRadius = CornerRadius(h * 0.18f, h * 0.18f),
        style = Stroke(width = w * 0.03f),
    )
    drawCircle(color = DoodlePink.copy(alpha = 0.7f), radius = w * 0.045f, center = Offset(w * 0.34f, h * 0.62f))
    drawCircle(color = DoodlePink.copy(alpha = 0.7f), radius = w * 0.045f, center = Offset(w * 0.66f, h * 0.62f))
    drawSmile(w * 0.50f, h * 0.56f, w * 0.10f)
}

private fun DrawScope.drawSproutDoodle() {
    val w = size.width
    val h = size.height
    val stemPath = Path().apply {
        moveTo(w * 0.50f, h * 0.86f)
        quadraticTo(w * 0.48f, h * 0.62f, w * 0.50f, h * 0.46f)
    }
    drawPath(
        stemPath,
        color = DoodleLeaf,
        style = Stroke(width = w * 0.08f, cap = StrokeCap.Round),
    )
    val leftLeaf = Path().apply {
        moveTo(w * 0.50f, h * 0.54f)
        cubicTo(w * 0.22f, h * 0.54f, w * 0.16f, h * 0.28f, w * 0.36f, h * 0.26f)
        cubicTo(w * 0.48f, h * 0.25f, w * 0.52f, h * 0.44f, w * 0.50f, h * 0.54f)
        close()
    }
    val rightLeaf = Path().apply {
        moveTo(w * 0.50f, h * 0.48f)
        cubicTo(w * 0.78f, h * 0.48f, w * 0.84f, h * 0.22f, w * 0.64f, h * 0.20f)
        cubicTo(w * 0.52f, h * 0.19f, w * 0.48f, h * 0.38f, w * 0.50f, h * 0.48f)
        close()
    }
    drawPath(leftLeaf, color = DoodleMint)
    drawPath(rightLeaf, color = DoodleMint)
    drawOval(
        color = DoodleRose.copy(alpha = 0.35f),
        topLeft = Offset(w * 0.28f, h * 0.80f),
        size = Size(w * 0.44f, h * 0.12f),
    )
    drawMiniSparkle(Offset(w * 0.76f, h * 0.16f), w * 0.09f, DoodleGold)
}

private fun DrawScope.drawButterflyDoodle() {
    val w = size.width
    val h = size.height
    drawCircle(color = DoodleLavender, radius = w * 0.20f, center = Offset(w * 0.30f, h * 0.38f))
    drawCircle(color = DoodleLavender, radius = w * 0.20f, center = Offset(w * 0.70f, h * 0.38f))
    drawCircle(color = DoodlePink, radius = w * 0.14f, center = Offset(w * 0.34f, h * 0.62f))
    drawCircle(color = DoodlePink, radius = w * 0.14f, center = Offset(w * 0.66f, h * 0.62f))
    drawRoundRect(
        color = BloomTextMain.copy(alpha = 0.8f),
        topLeft = Offset(w * 0.46f, h * 0.30f),
        size = Size(w * 0.08f, h * 0.40f),
        cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
    )
    drawCircle(color = DoodleCream, radius = w * 0.05f, center = Offset(w * 0.28f, h * 0.36f))
    drawCircle(color = DoodleCream, radius = w * 0.05f, center = Offset(w * 0.72f, h * 0.36f))
}

private fun DrawScope.drawSparklesDoodle() {
    val w = size.width
    val h = size.height
    drawMiniSparkle(Offset(w * 0.50f, h * 0.46f), w * 0.28f, DoodleGold)
    drawMiniSparkle(Offset(w * 0.24f, h * 0.28f), w * 0.14f, DoodlePink)
    drawMiniSparkle(Offset(w * 0.78f, h * 0.26f), w * 0.12f, DoodleLavender)
    drawMiniSparkle(Offset(w * 0.74f, h * 0.72f), w * 0.14f, DoodleMint)
    drawCircle(color = DoodleGold, radius = w * 0.04f, center = Offset(w * 0.28f, h * 0.72f))
}

private fun DrawScope.drawMiniSparkle(center: Offset, radius: Float, color: Color) {
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticTo(center.x, center.y, center.x + radius, center.y)
        quadraticTo(center.x, center.y, center.x, center.y + radius)
        quadraticTo(center.x, center.y, center.x - radius, center.y)
        quadraticTo(center.x, center.y, center.x, center.y - radius)
        close()
    }
    drawPath(path, color = color)
}

private fun DrawScope.drawSmile(cx: Float, cy: Float, span: Float) {
    val eyeOffset = span * 0.9f
    val eyeY = cy - span * 0.55f
    drawCircle(color = BloomTextMain, radius = span * 0.22f, center = Offset(cx - eyeOffset, eyeY))
    drawCircle(color = BloomTextMain, radius = span * 0.22f, center = Offset(cx + eyeOffset, eyeY))
    val smile = Path().apply {
        moveTo(cx - span * 0.65f, cy)
        quadraticTo(cx, cy + span * 0.72f, cx + span * 0.65f, cy)
    }
    drawPath(
        smile,
        color = BloomTextMain,
        style = Stroke(width = span * 0.22f, cap = StrokeCap.Round),
    )
}
