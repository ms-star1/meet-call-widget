package com.msstar.meetcallwidget.ui

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import com.msstar.meetcallwidget.R
import com.msstar.meetcallwidget.data.WidgetConfig
import com.msstar.meetcallwidget.data.WidgetPrefs
import com.msstar.meetcallwidget.widget.MeetCallWidgetProvider

class WidgetConfigActivity : BaseContactPickerActivity() {

    private var appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID

    override val screenTitleRes: Int = R.string.widget_config_title
    override val screenSubtitleRes: Int = R.string.config_subtitle
    override val confirmButtonRes: Int = R.string.sheet_save_widget_button

    override fun onCreate(savedInstanceState: Bundle?) {
        // Default to CANCELED if the user backs out before picking a contact
        setResult(RESULT_CANCELED)
        super.onCreate(savedInstanceState)

        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        // If reconfiguring an existing widget, pre-select its previous call type
        WidgetPrefs.loadWidgetConfig(this, appWidgetId)?.let { existing ->
            setInitialCallType(existing.callType)
        }
    }

    override fun onWidgetConfigConfirmed(config: WidgetConfig) {
        WidgetPrefs.saveWidgetConfig(this, appWidgetId, config)

        val appWidgetManager = AppWidgetManager.getInstance(this)
        MeetCallWidgetProvider.updateWidget(this, appWidgetManager, appWidgetId)

        val resultIntent = Intent().apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        }
        setResult(RESULT_OK, resultIntent)
        finish()
    }
}
