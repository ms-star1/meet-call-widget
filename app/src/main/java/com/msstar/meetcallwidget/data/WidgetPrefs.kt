package com.msstar.meetcallwidget.data

import android.content.Context
import android.content.SharedPreferences

object WidgetPrefs {
    private const val PREFS_NAME = "meet_call_widget_prefs"

    private const val FIELD_CONTACT_ID = "contact_id"
    private const val FIELD_LOOKUP_KEY = "lookup_key"
    private const val FIELD_DISPLAY_NAME = "display_name"
    private const val FIELD_PHONE_NUMBER = "phone_number"
    private const val FIELD_NORMALIZED_NUMBER = "normalized_number"
    private const val FIELD_PHOTO_URI = "photo_uri"
    private const val FIELD_CALL_TYPE = "call_type"

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun key(prefix: String, field: String): String = "${prefix}_$field"

    fun saveWidgetConfig(context: Context, appWidgetId: Int, config: WidgetConfig) {
        saveWithPrefix(prefs(context), "widget_$appWidgetId", config)
    }

    fun loadWidgetConfig(context: Context, appWidgetId: Int): WidgetConfig? =
        loadWithPrefix(prefs(context), "widget_$appWidgetId")

    fun deleteWidgetConfig(context: Context, appWidgetId: Int) {
        deleteWithPrefix(prefs(context), "widget_$appWidgetId")
    }

    fun savePendingConfig(context: Context, requestId: String, config: WidgetConfig) {
        saveWithPrefix(prefs(context), "pending_$requestId", config)
    }

    fun consumePendingConfig(context: Context, requestId: String): WidgetConfig? {
        val sp = prefs(context)
        val prefix = "pending_$requestId"
        val config = loadWithPrefix(sp, prefix)
        if (config != null) {
            deleteWithPrefix(sp, prefix)
        }
        return config
    }

    private fun saveWithPrefix(sp: SharedPreferences, prefix: String, config: WidgetConfig) {
        sp.edit()
            .putLong(key(prefix, FIELD_CONTACT_ID), config.contactId)
            .putString(key(prefix, FIELD_LOOKUP_KEY), config.lookupKey)
            .putString(key(prefix, FIELD_DISPLAY_NAME), config.displayName)
            .putString(key(prefix, FIELD_PHONE_NUMBER), config.phoneNumber)
            .putString(key(prefix, FIELD_NORMALIZED_NUMBER), config.normalizedNumber)
            .putString(key(prefix, FIELD_PHOTO_URI), config.photoUri)
            .putString(key(prefix, FIELD_CALL_TYPE), config.callType.key)
            .apply()
    }

    private fun loadWithPrefix(sp: SharedPreferences, prefix: String): WidgetConfig? {
        val displayName = sp.getString(key(prefix, FIELD_DISPLAY_NAME), null) ?: return null
        val phoneNumber = sp.getString(key(prefix, FIELD_PHONE_NUMBER), null) ?: return null
        return WidgetConfig(
            contactId = sp.getLong(key(prefix, FIELD_CONTACT_ID), -1L),
            lookupKey = sp.getString(key(prefix, FIELD_LOOKUP_KEY), "") ?: "",
            displayName = displayName,
            phoneNumber = phoneNumber,
            normalizedNumber = sp.getString(key(prefix, FIELD_NORMALIZED_NUMBER), null),
            photoUri = sp.getString(key(prefix, FIELD_PHOTO_URI), null),
            callType = CallType.fromKey(sp.getString(key(prefix, FIELD_CALL_TYPE), null))
        )
    }

    private fun deleteWithPrefix(sp: SharedPreferences, prefix: String) {
        sp.edit()
            .remove(key(prefix, FIELD_CONTACT_ID))
            .remove(key(prefix, FIELD_LOOKUP_KEY))
            .remove(key(prefix, FIELD_DISPLAY_NAME))
            .remove(key(prefix, FIELD_PHONE_NUMBER))
            .remove(key(prefix, FIELD_NORMALIZED_NUMBER))
            .remove(key(prefix, FIELD_PHOTO_URI))
            .remove(key(prefix, FIELD_CALL_TYPE))
            .apply()
    }
}
