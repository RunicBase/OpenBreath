package org.runicbase.openbreath

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle

internal const val EXTRA_START_EXERCISE = "org.runicbase.openbreath.extra.START_EXERCISE"

internal fun Context.startExerciseIntent(): Intent =
    Intent.makeMainActivity(ComponentName(this, MainActivity::class.java))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        .putExtra(EXTRA_START_EXERCISE, true)

/** Static shortcuts clear their target task. Forward only the start request to the app task. */
class StartExerciseActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        startActivity(startExerciseIntent())
        finish()
    }
}
