package com.msstar.meetcallwidget.ui

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.msstar.meetcallwidget.data.WidgetPrefs
import com.msstar.meetcallwidget.meet.MeetCallLauncher

class CallLauncherActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val appWidgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )

        val config = if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            WidgetPrefs.loadWidgetConfig(this, appWidgetId)
        } else {
            null
        }

        if (config != null) {
            MeetCallLauncher.startMeetCall(this, config)
        } else if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
            val configIntent = Intent(this, WidgetConfigActivity::class.java).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(configIntent)
        }

        finish()
    }
}
