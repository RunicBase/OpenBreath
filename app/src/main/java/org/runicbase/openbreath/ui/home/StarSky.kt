package org.runicbase.openbreath.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.PointerInputModifierNode
import androidx.compose.ui.node.requireLayoutCoordinates
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.sin
import kotlin.random.Random

internal class StarSky {
    private var foreground = false
    private var pending: Job? = null
    private var held by mutableStateOf(false)
    private var visible by mutableStateOf(false)
    private var origin = Offset.Zero

    val holdModifier: Modifier = HoldElement(this)

    private fun press(node: HoldNode) {
        if (!foreground) return
        pending = node.coroutineScope.launch {
            delay(550)
            val circle = node.requireLayoutCoordinates()
            origin = circle.localToRoot(Offset(circle.size.width / 2f, circle.size.height / 2f))
            held = true
            visible = true
        }
    }

    private fun release() {
        pending?.cancel()
        pending = null
        held = false
    }

    @Composable
    fun Background() {
        LifecycleResumeEffect(this) {
            foreground = true
            onPauseOrDispose {
                foreground = false
                release()
                visible = false
            }
        }
        if (!visible) return

        val scheme = MaterialTheme.colorScheme
        val dark = scheme.surfaceContainerLow.luminance() < 0.5f
        val density = LocalDensity.current.density
        val stars = remember(dark, density) {
            val colors = if (dark) {
                arrayOf(Color(0xFFD8C5FF), Color(0xFFFFF3DC), Color(0xFFB8BDFF))
            } else {
                arrayOf(Color(0xFF7355A1), Color(0xFF9974C5), Color(0xFF5D62A1))
            }
            StarField(dark, density, colors)
        }
        var canvasOrigin by remember { mutableStateOf(Offset.Zero) }
        var seconds by remember { mutableFloatStateOf(0f) }
        var strength by remember { mutableFloatStateOf(0f) }
        LaunchedEffect(stars) {
            val motion = coroutineContext[MotionDurationScale]
            var rising = held
            var start = strength
            var elapsed = 0f
            var previous = withFrameNanos { it }
            while (visible && (held || strength > 0f)) {
                val scale = motion?.scaleFactor ?: 1f
                if (scale == 0f) {
                    strength = if (held) 1f else 0f
                    snapshotFlow { !held || (motion?.scaleFactor ?: 1f) > 0f }.first { it }
                    if (!held) break
                    previous = withFrameNanos { it }
                    continue
                }
                withFrameNanos { now ->
                    val dt = (now - previous) / 1_000_000_000f / scale
                    previous = now
                    seconds += dt
                    if (rising != held) {
                        rising = held
                        start = strength
                        elapsed = 0f
                    }
                    if (rising && strength == 1f) return@withFrameNanos
                    elapsed += dt
                    val target = if (rising) 1f else 0f
                    val duration = if (rising) 2f else 1.25f
                    strength = if (elapsed >= duration) target else start + (target - start) * (elapsed / duration)
                }
            }
            visible = false
        }
        Canvas(
            Modifier.fillMaxSize()
                .onGloballyPositioned { canvasOrigin = it.positionInRoot() }
                .graphicsLayer()
        ) {
            stars.draw(this, origin - canvasOrigin, seconds, strength)
        }
    }

    private data class HoldElement(val sky: StarSky) : ModifierNodeElement<HoldNode>() {
        override fun create() = HoldNode(sky)
        override fun update(node: HoldNode) {
            if (node.sky !== sky) {
                node.onCancelPointerInput()
                node.sky = sky
            }
        }
    }

    private class HoldNode(var sky: StarSky) : Modifier.Node(), PointerInputModifierNode {
        private var finger: PointerId? = null

        override fun onPointerEvent(pointerEvent: PointerEvent, pass: PointerEventPass, bounds: IntSize) {
            // Observe after scrolling has had a chance to take the gesture.
            if (pass != PointerEventPass.Final) return
            val change = pointerEvent.changes.firstOrNull {
                if (finger == null) it.changedToDown() else it.id == finger
            } ?: return
            val center = Offset(bounds.width / 2f, bounds.height / 2f)
            val radius = minOf(center.x, center.y)
            if (!change.pressed || change.isConsumed ||
                (change.position - center).getDistanceSquared() > radius * radius
            ) {
                onCancelPointerInput()
            } else if (finger == null) {
                finger = change.id
                sky.press(this)
            }
        }

        override fun onCancelPointerInput() {
            finger = null
            sky.release()
        }

        override fun onDetach() = onCancelPointerInput()
    }
}

private class StarField(dark: Boolean, density: Float, colors: Array<Color>) {
    private val intensity = if (dark) 0.82f else 0.56f
    private val stars = Array(240) { Star(it % 20, colors.random(), density) }.apply { shuffle() }
    private var bounds = Size.Zero

    fun draw(scope: DrawScope, origin: Offset, seconds: Float, strength: Float) = with(scope) {
        if (size.isEmpty()) return@with
        val initial = bounds != size
        bounds = size
        val controls = origin.y + 100f * density
        val title = 72f * density
        val falloff = 1f / (56f * density)
        for (index in stars.indices) {
            val star = stars[index]
            if (initial || seconds >= star.exit) {
                val point = if (initial) {
                    Offset(
                        (index % 12 + Random.nextFloat()) * size.width / 12,
                        (index / 12 + Random.nextFloat()) * size.height / 20
                    )
                } else {
                    Offset(Random.nextFloat() * size.width, Random.nextFloat() * size.height)
                }
                star.place(size, origin, point, seconds, initial)
            }
            val position = star.start + star.velocity * (seconds - star.birth)
            val clearance = minOf(position.y - title, controls - position.y)
            val contrast = 0.55f + 0.45f * (clearance * falloff).coerceIn(0f, 1f)
            val alpha = intensity * contrast * star.brightness(seconds, strength)
            if (alpha <= 0f) continue
            val glow = star.glow
            if (glow == null) {
                drawCircle(star.color, star.radius, position, alpha)
            } else {
                translate(position.x, position.y) {
                    drawCircle(glow, star.radius * 3f, Offset.Zero, alpha * 0.45f)
                    val path = star.sparkle
                    if (path == null) drawCircle(star.color, star.radius, Offset.Zero, alpha)
                    else drawPath(path, star.color, alpha)
                }
            }
        }
    }
}

private class Star(kind: Int, val color: Color, density: Float) {
    private val large = kind >= 16
    val radius = density * when {
        kind == 19 -> 2.6f + Random.nextFloat() * 1.6f
        large -> 1f + Random.nextFloat() * 0.45f
        else -> 0.48f + Random.nextFloat() * 0.42f
    }
    val glow = if (large) Brush.radialGradient(
        colors = listOf(color, color.copy(alpha = 0f)),
        center = Offset.Zero,
        radius = radius * 3f
    ) else null
    val sparkle = if (kind == 19) Path().apply {
        val bend = radius * 0.16f
        moveTo(0f, -radius)
        quadraticTo(bend, -bend, radius, 0f)
        quadraticTo(bend, bend, 0f, radius)
        quadraticTo(-bend, bend, -radius, 0f)
        quadraticTo(-bend, -bend, 0f, -radius)
        close()
    } else null
    private val speed = density * when {
        kind == 19 -> 22f + Random.nextFloat() * 6f
        large -> 15f + Random.nextFloat() * 6f
        else -> 7f + Random.nextFloat() * 7f
    }
    private val opacity = (if (large) 0.68f else 0.45f) + Random.nextFloat() * 0.3f
    private val phase = Random.nextFloat() * 6.28f
    private val frequency = 0.9f + Random.nextFloat() * 1.4f
    private val delay = Random.nextFloat() * 0.28f
    var start = Offset.Zero
    var velocity = Offset.Zero
    var birth = 0f
    var exit = 0f
    private var fadeStart = 0f

    fun place(size: Size, origin: Offset, point: Offset, seconds: Float, initial: Boolean) {
        val delta = point - origin
        val distance = delta.getDistance()
        velocity = if (distance > 0f) delta * (speed / distance) else Offset(speed, 0f)
        val edge = minOf(
            timeToEdge(point.x, velocity.x, size.width),
            timeToEdge(point.y, velocity.y, size.height)
        )
        // Seed the full screen first, then replenish along the rays, away from a single spawn point.
        val travel = if (initial) edge else Random.nextFloat() * (edge + distance / speed)
        start = point + velocity * (edge - travel)
        birth = seconds
        exit = seconds + travel
        fadeStart = if (initial) seconds - 1f else seconds
    }

    private fun timeToEdge(position: Float, velocity: Float, limit: Float) = when {
        velocity > 0f -> (limit - position) / velocity
        velocity < 0f -> -position / velocity
        else -> Float.POSITIVE_INFINITY
    }

    fun brightness(seconds: Float, strength: Float): Float {
        val progress = ((strength - delay) / (1f - delay)).coerceIn(0f, 1f)
        val fade = progress * progress * (3f - 2f * progress)
        val life = minOf(1f, (seconds - fadeStart) / 0.85f, (exit - seconds) / 0.45f)
        val angle = seconds * frequency + phase
        val twinkle = 0.77f + 0.15f * sin(angle) + 0.08f * sin(angle * 1.73f + phase)
        return opacity * fade * life * twinkle
    }
}
