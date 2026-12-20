package org.runicbase.openbreath.exercise

import android.content.Context
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import org.runicbase.openbreath.preferences.HapticFeedbackPreference

internal class BreathHaptics(private val context: Context) : ExerciseSession.Listener {
    private val vibrator = context.vibrator()

    override fun onPhaseStart(action: BreathAction) = play(
        when (action) {
            BreathAction.Inhale -> INHALE_MS
            BreathAction.Exhale -> EXHALE_MS
            BreathAction.Hold -> HOLD_MS
        }
    )

    override fun onFinish() = play(FINISH_MS)

    override fun onInterrupt() {
        vibrator?.cancel()
    }

    private fun play(millis: Long) {
        val vibrator = vibrator ?: return
        if (!vibrator.hasVibrator() || !HapticFeedbackPreference.current(context)) return
        val effect = VibrationEffect.createOneShot(millis, AMPLITUDE)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            // Follows the system's media vibration setting and its main vibration switch.
            vibrator.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_MEDIA))
        } else {
            vibrator.vibrate(effect)
        }
    }

    private companion object {
        const val INHALE_MS = 120L
        const val EXHALE_MS = 210L
        const val HOLD_MS = 50L
        const val FINISH_MS = 400L

        // Devices without amplitude control use a fixed strength.
        const val AMPLITUDE = 78
    }
}

internal fun Context.hasVibrator(): Boolean = vibrator()?.hasVibrator() == true

private fun Context.vibrator(): Vibrator? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        getSystemService(Vibrator::class.java)
    }
