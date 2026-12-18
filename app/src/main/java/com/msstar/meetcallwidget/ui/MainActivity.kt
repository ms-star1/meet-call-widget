package com.msstar.meetcallwidget.ui

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import com.msstar.meetcallwidget.R
import com.msstar.meetcallwidget.data.WidgetConfig
import com.msstar.meetcallwidget.data.WidgetPrefs
import com.msstar.meetcallwidget.widget.MeetCallWidgetProvider
import com.msstar.meetcallwidget.widget.PinWidgetReceiver
import java.util.UUID

class MainActivity : BaseContactPickerActivity() {

    override val screenTitleRes: Int = R.string.app_name
    override val screenSubtitleRes: Int = R.string.main_subtitle
    override val confirmButtonRes: Int = R.string.sheet_add_widget_button

    override fun onWidgetConfigConfirmed(config: WidgetConfig) {
        pinWidgetToHomescreen(config)
    }

    private fun pinWidgetToHomescreen(config: WidgetConfig) {
        val appWidgetManager = AppWidgetManager.getInstance(this)
        val provider = ComponentName(this, MeetCallWidgetProvider::class.java)

        if (!appWidgetManager.isRequestPinAppWidgetSupported) {
            Toast.makeText(this, R.string.widget_pin_unsupported, Toast.LENGTH_LONG).show()
            return
        }

        val requestId = UUID.randomUUID().toString()
        WidgetPrefs.savePendingConfig(this, requestId, config)

        val callbackIntent = Intent(this, PinWidgetReceiver::class.java).apply {
            putExtra(PinWidgetReceiver.EXTRA_REQUEST_ID, requestId)
        }

        // FLAG_MUTABLE is required so Android can populate EXTRA_APPWIDGET_ID on the explicit callback Intent
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }

        val successCallback = PendingIntent.getBroadcast(
            this,
            requestId.hashCode(),
            callbackIntent,
            flags
        )

        val previewViews = MeetCallWidgetProvider.buildRemoteViews(
            context = this,
            appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID,
            config = config
        )
        val extras = Bundle().apply {
            putParcelable(AppWidgetManager.EXTRA_APPWIDGET_PREVIEW, previewViews)
        }

        val requested = appWidgetManager.requestPinAppWidget(provider, extras, successCallback)
        if (requested) {
            Toast.makeText(this, R.string.widget_pin_requested, Toast.LENGTH_SHORT).show()
        } else {
            WidgetPrefs.consumePendingConfig(this, requestId)
            Toast.makeText(this, R.string.widget_pin_unsupported, Toast.LENGTH_LONG).show()
        }
    }
}
