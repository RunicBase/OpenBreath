package org.runicbase.openbreath.exercise

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExerciseSessionTest {
    private var now = 100_000L
    private val signals = RecordingListener()

    private fun session(
        exercise: BreathingExercise = BreathingExercise.Relaxation,
        rhythm: CustomRhythm = CustomRhythm.Default,
        restoredMillis: Long = -1L,
        restoredPreparationMillis: Long = 0L
    ) = ExerciseSession(exercise.phases(rhythm), 30, restoredMillis, restoredPreparationMillis) { now }
        .also { it.listener = signals }

    private fun ExerciseSession.advance(millis: Long) {
        now += millis
        tick()
    }

    private fun ExerciseSession.assertPhase(expected: BreathAction, seconds: Int) {
        assertEquals(expected, action)
        assertEquals(seconds, phaseSeconds)
    }

    @Test
    fun countdownWaitsForTransitionThenStartsOneFullExercise() {
        val s = session()
        s.start(withCountdown = true)
        assertTrue(s.active)
        assertTrue(s.waitingForTransition)
        s.advance(5000)
        assertTrue(signals.phases.isEmpty())
        assertEquals(3000L, s.preparationRemainingMillis)

        s.onExerciseShown()
        assertEquals(3, s.countdownSeconds)
        s.advance(999)
        assertEquals(3, s.countdownSeconds)
        s.advance(1)
        assertEquals(2, s.countdownSeconds)
        s.advance(1000)
        assertEquals(1, s.countdownSeconds)
        s.advance(999)
        assertEquals(0.75f, s.scale, 0.0001f)
        assertTrue(signals.phases.isEmpty())
        assertEquals(30, s.remainingSeconds)
        s.advance(1)
        assertFalse(s.preparing)
        assertEquals(listOf(BreathAction.Inhale), signals.phases)
        assertEquals(30, s.remainingSeconds)
        s.assertPhase(BreathAction.Inhale, 4)
        s.advance(29_999)
        assertTrue(s.active)
        s.advance(1)
        assertTrue(s.finished)
        assertEquals(3, s.finishedCycles)
    }

    @Test
    fun repeatedStartsAndTransitionCallbacksDoNotResetCountdownOrRepeatCue() {
        val s = session()
        s.start(withCountdown = true)
        s.onExerciseShown()
        s.advance(1500)
        s.start(withCountdown = true)
        s.start(withCountdown = false)
        s.onExerciseShown()
        assertTrue(signals.phases.isEmpty())
        s.advance(1500)
        s.onExerciseShown()
        s.tick()
        assertEquals(listOf(BreathAction.Inhale), signals.phases)
    }

    @Test
    fun pauseBeforeTransitionEndsDoesNotStartCountdownInBackground() {
        val s = session()
        s.start(withCountdown = true)
        s.pause()
        s.onExerciseShown()
        s.advance(60_000)
        assertTrue(s.paused)
        assertEquals(3000L, s.preparationRemainingMillis)
        s.resume()
        s.advance(2999)
        assertTrue(signals.phases.isEmpty())
        s.advance(1)
        assertEquals(listOf(BreathAction.Inhale), signals.phases)
    }

    @Test
    fun pauseAndRestoreKeepPartialCountdownAndNeverRepeatItDuringBreathing() {
        val s = session()
        s.start(withCountdown = true)
        s.onExerciseShown()
        now += 1350
        s.pause()
        assertEquals(1650L, s.preparationRemainingMillis)
        val restored = session(
            restoredMillis = s.savedPosition(),
            restoredPreparationMillis = s.preparationRemainingMillis
        )
        restored.advance(60_000)
        assertTrue(restored.paused)
        assertEquals(2, restored.countdownSeconds)
        restored.resume()
        restored.advance(1649)
        assertTrue(signals.phases.isEmpty())
        restored.advance(1)
        restored.advance(2500)
        restored.pause()
        restored.advance(5000)
        restored.resume()
        restored.advance(1500)
        assertFalse(restored.preparing)
        restored.assertPhase(BreathAction.Exhale, 6)
        assertEquals(listOf(BreathAction.Inhale, BreathAction.Exhale), signals.phases)
    }

    @Test
    fun cancellingDuringTransitionOrCountdownLeavesNoPendingStart() {
        val s = session()
        s.start(withCountdown = true)
        s.end()
        s.onExerciseShown()
        s.advance(4000)
        assertFalse(s.active)
        s.start(withCountdown = true)
        s.onExerciseShown()
        s.advance(2999)
        s.end()
        s.resume()
        s.advance(60_000)
        assertFalse(s.active)
        assertFalse(s.finished)
        assertFalse(s.preparing)
        assertEquals(-1L, s.savedPosition())
        assertTrue(signals.phases.isEmpty())
        assertEquals(0, signals.interruptions)
        assertEquals(0, signals.finishes)
    }

    @Test
    fun pauseAtCountdownDeadlineDefersFirstCueUntilResumed() {
        val s = session()
        s.start(withCountdown = true)
        s.onExerciseShown()
        now += 3000
        s.pause()
        assertTrue(signals.phases.isEmpty())
        s.resume()
        s.advance(100)
        assertEquals(listOf(BreathAction.Inhale), signals.phases)
        assertEquals(0L, s.savedPosition())
    }

    @Test
    fun disabledCountdownStartsImmediately() {
        val s = session()
        s.start(withCountdown = false)
        assertFalse(s.waitingForTransition)
        assertFalse(s.preparing)
        assertEquals(listOf(BreathAction.Inhale), signals.phases)
        s.advance(4000)
        s.assertPhase(BreathAction.Exhale, 6)
    }

    @Test
    fun relaxationRoundsUpAndChangesPhaseAtExactBoundaries() {
        val s = session()
        s.start()
        s.assertPhase(BreathAction.Inhale, 4)
        s.advance(999)
        assertEquals(30, s.remainingSeconds)
        s.advance(1)
        assertEquals(29, s.remainingSeconds)
        s.assertPhase(BreathAction.Inhale, 3)
        s.advance(2999)
        s.assertPhase(BreathAction.Inhale, 1)
        s.advance(1)
        s.assertPhase(BreathAction.Exhale, 6)
        s.advance(6000)
        s.assertPhase(BreathAction.Inhale, 4)
        assertEquals(listOf(BreathAction.Inhale, BreathAction.Exhale, BreathAction.Inhale), signals.phases)
    }

    @Test
    fun equalBreathingKeepsTimeAcrossSkippedFrames() {
        val s = session(BreathingExercise.EqualBreathing)
        s.start()
        s.advance(17_500)
        s.assertPhase(BreathAction.Exhale, 3)
        assertEquals(13, s.remainingSeconds)
        assertEquals(listOf(BreathAction.Inhale, BreathAction.Exhale), signals.phases)
        s.advance(2500)
        s.assertPhase(BreathAction.Inhale, 5)
    }

    @Test
    fun boxBreathingHoldsTheCircleAtBothExtremes() {
        val s = session(BreathingExercise.BoxBreathing)
        s.start()
        assertEquals(0.75f, s.scale, 0.0001f)
        s.advance(2000)
        assertEquals(1f, s.scale, 0.0001f)
        s.advance(2000)
        s.assertPhase(BreathAction.Hold, 4)
        s.advance(3999)
        assertEquals(1.25f, s.scale, 0.0001f)
        s.advance(1)
        s.assertPhase(BreathAction.Exhale, 4)
        s.advance(2000)
        assertEquals(1f, s.scale, 0.0001f)
        s.advance(2000)
        s.assertPhase(BreathAction.Hold, 4)
        s.advance(3999)
        assertEquals(0.75f, s.scale, 0.0001f)
        s.advance(1)
        s.assertPhase(BreathAction.Inhale, 4)
    }

    @Test
    fun fourSevenEightCountsOnlyCompleteCycles() {
        val s = session(BreathingExercise.FourSevenEight)
        s.start()
        s.advance(4000)
        s.assertPhase(BreathAction.Hold, 7)
        s.advance(7000)
        s.assertPhase(BreathAction.Exhale, 8)
        s.advance(8000)
        s.assertPhase(BreathAction.Inhale, 4)
        s.advance(11_000)
        assertTrue(s.finished)
        assertEquals(1, s.finishedCycles)
    }

    @Test
    fun customRhythmSkipsZeroHoldsAndCapsLastPhaseAtSessionEnd() {
        val s = session(BreathingExercise.Custom, CustomRhythm(3, 0, 5, 0))
        s.start()
        s.advance(3000)
        s.assertPhase(BreathAction.Exhale, 5)
        s.advance(5000)
        s.assertPhase(BreathAction.Inhale, 3)
        s.advance(19_000)
        s.assertPhase(BreathAction.Exhale, 3)
        s.advance(3000)
        assertTrue(s.finished)
        assertEquals(3, s.finishedCycles)
    }

    @Test
    fun customRhythmKeepsHoldAfterExhaleWhenFirstHoldIsZero() {
        val s = session(BreathingExercise.Custom, CustomRhythm(2, 0, 3, 1))
        s.start()
        s.advance(2000)
        s.assertPhase(BreathAction.Exhale, 3)
        s.advance(3000)
        s.assertPhase(BreathAction.Hold, 1)
        s.advance(1000)
        s.assertPhase(BreathAction.Inhale, 2)
    }

    @Test
    fun pauseCapturesTimeBetweenFramesAndExcludesTimeAway() {
        val s = session()
        s.start()
        now += 3500
        s.pause()
        s.pause()
        s.advance(60_000)
        assertTrue(s.paused)
        assertEquals(3500L, s.savedPosition())
        assertEquals(1, signals.interruptions)
        s.resume()
        s.advance(500)
        s.assertPhase(BreathAction.Exhale, 6)
        assertEquals(26, s.remainingSeconds)
        s.advance(26_000)
        assertTrue(s.finished)
        assertEquals(30, s.finishedSeconds)
    }

    @Test
    fun restoredSessionWaitsForResumeAndPreservesPhaseProgress() {
        val original = session()
        original.start()
        original.advance(5250)
        val restored = session(restoredMillis = original.savedPosition())
        assertTrue(restored.active)
        assertTrue(restored.paused)
        restored.advance(90_000)
        restored.assertPhase(BreathAction.Exhale, 5)
        assertEquals(original.scale, restored.scale, 0.0001f)
        restored.resume()
        restored.advance(4750)
        restored.assertPhase(BreathAction.Inhale, 4)
    }

    @Test
    fun earlyEndDoesNotShowCompletionAndRestartResetsTime() {
        val s = session()
        s.start()
        s.advance(8000)
        s.end()
        s.advance(30_000)
        assertFalse(s.active)
        assertFalse(s.finished)
        assertEquals(-1L, s.savedPosition())
        assertEquals(1, signals.interruptions)
        assertEquals(0, signals.finishes)
        s.start()
        assertEquals(30, s.remainingSeconds)
        s.assertPhase(BreathAction.Inhale, 4)
    }

    @Test
    fun pauseAtDeadlineFinishesOnceAndCompletionSurvivesRestoreUntilDismissed() {
        val s = session()
        s.start()
        now += 30_000
        s.pause()
        s.advance(1000)
        assertTrue(s.finished)
        assertFalse(s.paused)
        assertFalse(s.active)
        assertEquals(0, signals.interruptions)
        assertEquals(1, signals.finishes)
        val restored = session(restoredMillis = s.savedPosition())
        assertTrue(restored.finished)
        assertEquals(3, restored.finishedCycles)
        restored.dismiss()
        assertFalse(restored.finished)
        assertEquals(-1L, restored.savedPosition())
    }

    private class RecordingListener : ExerciseSession.Listener {
        val phases = mutableListOf<BreathAction>()
        var finishes = 0
        var interruptions = 0

        override fun onPhaseStart(action: BreathAction) { phases.add(action) }
        override fun onFinish() { finishes++ }
        override fun onInterrupt() { interruptions++ }
    }
}
