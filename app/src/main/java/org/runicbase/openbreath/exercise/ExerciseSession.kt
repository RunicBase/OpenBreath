package org.runicbase.openbreath.exercise

import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import org.runicbase.openbreath.preferences.KeepScreenOnPreference
import kotlin.math.PI
import kotlin.math.cos

private const val PREPARATION_MILLIS = 3000L

internal class ExerciseSession(
    private val phases: List<BreathPhase>,
    durationSeconds: Int,
    restoredMillis: Long = -1L,
    restoredPreparationMillis: Long = 0L,
    private val clockMillis: () -> Long = SystemClock::elapsedRealtime
) {
    private val cycleMillis = phases.sumOf { it.seconds } * 1000L
    private val durationMillis = durationSeconds * 1000L
    private var startedAt = 0L
    private var elapsed by mutableLongStateOf(restoredMillis.coerceIn(0L, durationMillis))

    var active by mutableStateOf(restoredMillis in 0L until durationMillis)
        private set
    var paused by mutableStateOf(active)
        private set

    // During preparation startedAt is the upcoming exercise start on the same clock.
    var waitingForTransition by mutableStateOf(false)
        private set
    var preparationRemainingMillis = restoredPreparationMillis
        private set
    // Keep the last value visible during fade-out.
    var countdownSeconds by mutableIntStateOf(secondsLeft(restoredPreparationMillis))
        private set
    val preparing: Boolean get() = active && countdownSeconds > 0

    /** True only after a natural finish, until [dismiss]. */
    var finished by mutableStateOf(restoredMillis == durationMillis)
        private set

    /** Elapsed exercise time at completion, excluding pauses. */
    val finishedSeconds: Int
        get() = (durationMillis / 1000L).toInt()

    /** Counts only complete breath cycles. */
    val finishedCycles: Int
        get() = (durationMillis / cycleMillis).toInt()

    val remainingSeconds: Int
        get() = secondsLeft(durationMillis - elapsed)

    private var phaseIndex by mutableStateOf(0)
    private var phaseElapsed by mutableLongStateOf(0L)
    val action: BreathAction get() = phases[phaseIndex].action
    private val phaseDuration get() = phases[phaseIndex].seconds * 1000L
    val phaseSeconds: Int
        get() = secondsLeft(minOf(phaseDuration - phaseElapsed, durationMillis - elapsed))

    // Consecutive inhales or exhales share one movement in proportion to their durations.
    private val phaseShares: List<Pair<Float, Float>> = phases.indices.map { index ->
        val phase = phases[index]
        fun sameRun(step: Int): Int {
            var seconds = 0
            var i = index
            for (n in 1 until phases.size) {
                i = (i + step + phases.size) % phases.size
                if (phases[i].action != phase.action) break
                seconds += phases[i].seconds
            }
            return seconds
        }
        val before = sameRun(-1)
        val total = (before + phase.seconds + sameRun(1)).toFloat()
        before / total to (before + phase.seconds) / total
    }

    val scale: Float
        get() {
            val progress = phaseElapsed.toDouble() / phaseDuration
            val (from, to) = phaseShares[phaseIndex]
            val share = from + (to - from) * (1f - cos(PI * progress).toFloat()) / 2f
            return when (action) {
                BreathAction.Inhale -> 0.75f + 0.5f * share
                BreathAction.Exhale -> 1.25f - 0.5f * share
                BreathAction.Hold -> {
                    val previous = phases[(phaseIndex + phases.size - 1) % phases.size]
                    if (previous.action == BreathAction.Inhale) 1.25f else 0.75f
                }
            }
        }

    interface Listener {
        fun onPhaseStart(action: BreathAction)
        fun onFinish()
        fun onInterrupt()
    }

    var listener: Listener? = null

    init {
        updatePhase()
    }

    fun start(withCountdown: Boolean = false) {
        if (active) return
        finished = false
        elapsed = 0L
        updatePhase()
        active = true
        waitingForTransition = withCountdown
        if (withCountdown) setPreparationRemaining(PREPARATION_MILLIS) else beginBreathing(clockMillis())
    }

    fun onExerciseShown() {
        if (!waitingForTransition) return
        waitingForTransition = false
        if (!paused) startedAt = clockMillis() + preparationRemainingMillis
    }

    private fun setPreparationRemaining(millis: Long) {
        preparationRemainingMillis = millis
        countdownSeconds = secondsLeft(millis)
    }

    private fun beginBreathing(now: Long) {
        startedAt = now
        setPreparationRemaining(0L)
        listener?.onPhaseStart(action)
    }

    fun resume() {
        if (!active || !paused) return
        startedAt = clockMillis() + preparationRemainingMillis - elapsed
        paused = false
    }

    fun pause() {
        if (!active || paused) return
        if (preparing) {
            // Only a foreground frame may start the first phase and its haptic cue.
            if (!waitingForTransition) {
                setPreparationRemaining((startedAt - clockMillis()).coerceAtLeast(1L))
            }
            paused = true
            return
        }
        tick()
        paused = active
        if (paused) listener?.onInterrupt()
    }

    fun end() {
        if (active && !preparing) listener?.onInterrupt()
        stop()
    }

    private fun stop() {
        active = false
        paused = false
        waitingForTransition = false
        preparationRemainingMillis = 0L
    }

    fun dismiss() {
        finished = false
    }

    // The full duration restores the completion screen.
    fun savedPosition(): Long = when {
        active -> elapsed
        finished -> durationMillis
        else -> -1L
    }

    fun tick() {
        if (!active || paused || waitingForTransition) return
        val time = clockMillis()
        val now = time - startedAt
        if (preparing) {
            if (now < 0L) setPreparationRemaining(-now) else beginBreathing(time)
            return
        }
        if (now >= durationMillis) {
            stop()
            finished = true
            listener?.onFinish()
            return
        }
        elapsed = now
        val previousIndex = phaseIndex
        updatePhase()
        if (phaseIndex != previousIndex) listener?.onPhaseStart(action)
    }

    // Derive the phase from the same clock as the total, even after skipped frames.
    private fun updatePhase() {
        var offset = elapsed % cycleMillis
        for ((index, phase) in phases.withIndex()) {
            val length = phase.seconds * 1000L
            if (offset < length) {
                phaseIndex = index
                phaseElapsed = offset
                return
            }
            offset -= length
        }
    }

    private fun secondsLeft(millis: Long) = ((millis + 999L) / 1000L).toInt()
}

@Composable
internal fun ComponentActivity.rememberExerciseSession(
    phases: List<BreathPhase>,
    durationSeconds: Int
): ExerciseSession {
    val session = rememberSaveable(
        phases,
        durationSeconds,
        saver = Saver<ExerciseSession, LongArray>(
            save = { longArrayOf(it.savedPosition(), it.preparationRemainingMillis) },
            restore = { ExerciseSession(phases, durationSeconds, it[0], it[1]) }
        )
    ) { ExerciseSession(phases, durationSeconds) }

    // Attach before the first phase and let the final pulse finish after disposal.
    DisposableEffect(session) {
        session.listener = BreathHaptics(applicationContext)
        onDispose { session.listener = null }
    }

    if (session.active && !session.paused) {
        LaunchedEffect(session) {
            while (session.active && !session.paused) {
                withFrameNanos { session.tick() }
            }
        }
        DisposableEffect(session) {
            val flag = WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            val keepAwake = KeepScreenOnPreference.current(this@rememberExerciseSession)
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_START -> if (keepAwake) window.addFlags(flag)
                    Lifecycle.Event.ON_PAUSE -> if (session.preparing) session.pause()
                    Lifecycle.Event.ON_STOP -> {
                        session.pause()
                        if (keepAwake) window.clearFlags(flag)
                    }
                    else -> Unit
                }
            }
            lifecycle.addObserver(observer)
            onDispose {
                lifecycle.removeObserver(observer)
                if (keepAwake) window.clearFlags(flag)
            }
        }
    }
    return session
}
