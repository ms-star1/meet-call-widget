package com.msstar.meetcallwidget.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.RemoteViews
import com.msstar.meetcallwidget.R
import com.msstar.meetcallwidget.data.CallType
import com.msstar.meetcallwidget.data.WidgetConfig
import com.msstar.meetcallwidget.data.WidgetPrefs
import com.msstar.meetcallwidget.ui.AvatarRenderer
import com.msstar.meetcallwidget.ui.CallLauncherActivity
import com.msstar.meetcallwidget.ui.WidgetConfigActivity

class MeetCallWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            WidgetPrefs.deleteWidgetConfig(context, appWidgetId)
        }
    }

    companion object {
        fun updateWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val config = WidgetPrefs.loadWidgetConfig(context, appWidgetId)
            val views = buildRemoteViews(context, appWidgetId, config)
            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        fun buildRemoteViews(
            context: Context,
            appWidgetId: Int,
            config: WidgetConfig?
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_meet_call)

            if (config == null) {
                views.setTextViewText(R.id.widget_name, context.getString(R.string.widget_unconfigured))
                val placeholder = AvatarRenderer.renderCircularAvatar(context, "+", null, 144)
                views.setImageViewBitmap(R.id.widget_avatar, placeholder)
                views.setInt(R.id.widget_call_badge, "setBackgroundResource", R.drawable.bg_badge_video)
                views.setImageViewResource(R.id.widget_call_badge, R.drawable.ic_meet_video)

                if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                    val configIntent = Intent(context, WidgetConfigActivity::class.java).apply {
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                        data = Uri.parse("meetcall://config/$appWidgetId")
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                    }
                    val pi = PendingIntent.getActivity(
                        context,
                        appWidgetId,
                        configIntent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    views.setOnClickPendingIntent(R.id.widget_root, pi)
                }
                return views
            }

            views.setTextViewText(R.id.widget_name, config.displayName)
            val avatar = AvatarRenderer.renderCircularAvatar(
                context = context,
                displayName = config.displayName,
                photoUri = config.photoUri,
                sizePx = 144
            )
            views.setImageViewBitmap(R.id.widget_avatar, avatar)

            if (config.callType == CallType.AUDIO) {
                views.setInt(R.id.widget_call_badge, "setBackgroundResource", R.drawable.bg_badge_audio)
                views.setImageViewResource(R.id.widget_call_badge, R.drawable.ic_meet_audio)
            } else {
                views.setInt(R.id.widget_call_badge, "setBackgroundResource", R.drawable.bg_badge_video)
                views.setImageViewResource(R.id.widget_call_badge, R.drawable.ic_meet_video)
            }

            if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                val launchIntent = Intent(context, CallLauncherActivity::class.java).apply {
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                    data = Uri.parse("meetcall://widget/$appWidgetId")
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                val pendingIntent = PendingIntent.getActivity(
                    context,
                    appWidgetId,
                    launchIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)
            }

            return views
        }
    }
}
