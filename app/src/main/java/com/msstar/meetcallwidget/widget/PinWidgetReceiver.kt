package com.msstar.meetcallwidget.widget

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast
import com.msstar.meetcallwidget.R
import com.msstar.meetcallwidget.data.WidgetPrefs

class PinWidgetReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val appWidgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
        val requestId = intent.getStringExtra(EXTRA_REQUEST_ID) ?: return

        val config = WidgetPrefs.consumePendingConfig(context, requestId) ?: return
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return

        WidgetPrefs.saveWidgetConfig(context, appWidgetId, config)
        val appWidgetManager = AppWidgetManager.getInstance(context)
        MeetCallWidgetProvider.updateWidget(context, appWidgetManager, appWidgetId)

        Toast.makeText(
            context,
            context.getString(R.string.widget_added_toast, config.displayName),
            Toast.LENGTH_SHORT
        ).show()
    }

    companion object {
        const val EXTRA_REQUEST_ID = "com.msstar.meetcallwidget.EXTRA_REQUEST_ID"
    }
}
