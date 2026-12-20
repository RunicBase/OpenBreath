package org.runicbase.openbreath

import android.app.PendingIntent
import android.os.Build
import android.service.quicksettings.TileService

class OpenBreathTileService : TileService() {
    override fun onClick() {
        val intent = startExerciseIntent()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startActivityAndCollapse(
                PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE)
            )
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }
}
