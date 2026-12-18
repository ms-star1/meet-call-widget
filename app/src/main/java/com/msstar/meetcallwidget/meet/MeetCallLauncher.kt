package com.msstar.meetcallwidget.meet

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.msstar.meetcallwidget.R
import com.msstar.meetcallwidget.data.CallType
import com.msstar.meetcallwidget.data.ContactsRepository
import com.msstar.meetcallwidget.data.WidgetConfig

object MeetCallLauncher {

    const val MEET_PACKAGE = "com.google.android.apps.tachyon"
    private const val TACHYON_MIME_PREFIX = "vnd.android.cursor.item/com.google.android.apps.tachyon"
    private const val ACTION_TACHYON_CALL = "com.google.android.apps.tachyon.action.CALL"

    fun isGoogleMeetInstalled(context: Context): Boolean {
        return try {
            context.packageManager.getPackageInfo(MEET_PACKAGE, 0)
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }

    fun startMeetCall(context: Context, config: WidgetConfig): Boolean {
        if (!isGoogleMeetInstalled(context)) {
            Toast.makeText(context, R.string.meet_not_installed, Toast.LENGTH_LONG).show()
            openMeetInPlayStore(context)
            return false
        }

        val hasContactsPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED

        // Tier 1: Launch via Google Meet's native ContactsContract Data row (same path as Android Contacts app)
        if (hasContactsPermission) {
            val tachyonRow = findBestTachyonDataRow(context, config)
            if (tachyonRow != null) {
                val dataUri = ContentUris.withAppendedId(ContactsContract.Data.CONTENT_URI, tachyonRow.dataId)
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(dataUri, tachyonRow.mimeType)
                    setPackage(MEET_PACKAGE)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                if (tryStartActivity(context, intent)) {
                    return true
                }
            }
        }

        // Tier 2: Launch via Google Meet's external call intent with tel: URI
        val cleanPhone = config.normalizedNumber?.takeIf { it.isNotBlank() } ?: config.phoneNumber
        val callIntent = Intent(ACTION_TACHYON_CALL).apply {
            data = Uri.fromParts("tel", cleanPhone, null)
            setPackage(MEET_PACKAGE)
            putExtra("com.google.android.apps.tachyon.extra.IS_AUDIO_ONLY", config.callType == CallType.AUDIO)
            putExtra("IS_AUDIO_ONLY", config.callType == CallType.AUDIO)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (tryStartActivity(context, callIntent)) {
            return true
        }

        // Tier 3: Explicit ContactsVideoActionActivity / ContactsAudioActionActivity with phone row URI
        if (hasContactsPermission) {
            val phoneDataId = findPhoneDataId(context, config)
            if (phoneDataId != null) {
                val activityClass = if (config.callType == CallType.AUDIO) {
                    "$MEET_PACKAGE.ContactsAudioActionActivity"
                } else {
                    "$MEET_PACKAGE.ContactsVideoActionActivity"
                }
                val directIntent = Intent(Intent.ACTION_VIEW).apply {
                    setClassName(MEET_PACKAGE, activityClass)
                    data = ContentUris.withAppendedId(ContactsContract.Data.CONTENT_URI, phoneDataId)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                if (tryStartActivity(context, directIntent)) {
                    return true
                }
            }
        }

        // Tier 4: Fallback — open Google Meet directly and notify the user
        val launchIntent = context.packageManager.getLaunchIntentForPackage(MEET_PACKAGE)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (launchIntent != null && tryStartActivity(context, launchIntent)) {
            Toast.makeText(context, R.string.meet_direct_call_fallback, Toast.LENGTH_LONG).show()
            return true
        }

        Toast.makeText(context, R.string.meet_launch_failed, Toast.LENGTH_LONG).show()
        return false
    }

    private fun tryStartActivity(context: Context, intent: Intent): Boolean {
        return try {
            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
                true
            } else {
                false
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun openMeetInPlayStore(context: Context) {
        val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$MEET_PACKAGE")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (!tryStartActivity(context, marketIntent)) {
            val webIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://play.google.com/store/apps/details?id=$MEET_PACKAGE")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            tryStartActivity(context, webIntent)
        }
    }

    private data class TachyonRow(
        val dataId: Long,
        val mimeType: String,
        val data1: String,
        val data3: String
    )

    private fun findBestTachyonDataRow(context: Context, config: WidgetConfig): TachyonRow? {
        val resolvedId = ContactsRepository.resolveCurrentContactId(context, config.contactId, config.lookupKey)
        val rows = queryTachyonRowsForContact(context, resolvedId)
        if (rows.isEmpty()) return null

        val targetDigits = ContactsRepository.normalizeDigits(config.normalizedNumber ?: config.phoneNumber)
        val targetSuffix = targetDigits.takeLast(8)

        fun matchesNumber(row: TachyonRow): Boolean {
            if (targetSuffix.isEmpty()) return false
            val d1 = ContactsRepository.normalizeDigits(row.data1)
            val d3 = ContactsRepository.normalizeDigits(row.data3)
            return (d1.isNotEmpty() && (d1 == targetDigits || d1.endsWith(targetSuffix))) ||
                (d3.isNotEmpty() && (d3 == targetDigits || d3.endsWith(targetSuffix)))
        }

        fun matchesCallType(row: TachyonRow): Boolean {
            val mime = row.mimeType.lowercase()
            return when (config.callType) {
                CallType.AUDIO -> mime.contains("audio") || mime.contains("voice")
                CallType.VIDEO -> !mime.contains("audio") && !mime.contains("voice") &&
                    (mime.contains("video") || mime.endsWith(".phone") || mime.endsWith(".tachyon"))
            }
        }

        return rows.firstOrNull { matchesCallType(it) && matchesNumber(it) }
            ?: rows.firstOrNull { matchesCallType(it) }
            ?: rows.firstOrNull { matchesNumber(it) }
            ?: rows.firstOrNull()
    }

    private fun queryTachyonRowsForContact(context: Context, contactId: Long): List<TachyonRow> {
        if (contactId <= 0) return emptyList()
        val result = ArrayList<TachyonRow>()
        val projection = arrayOf(
            ContactsContract.Data._ID,
            ContactsContract.Data.MIMETYPE,
            ContactsContract.Data.DATA1,
            ContactsContract.Data.DATA3
        )
        val selection = "${ContactsContract.Data.CONTACT_ID} = ? AND ${ContactsContract.Data.MIMETYPE} LIKE ?"
        val selectionArgs = arrayOf(contactId.toString(), "$TACHYON_MIME_PREFIX%")

        try {
            context.contentResolver.query(
                ContactsContract.Data.CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                null
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex(ContactsContract.Data._ID)
                val mimeIdx = cursor.getColumnIndex(ContactsContract.Data.MIMETYPE)
                val d1Idx = cursor.getColumnIndex(ContactsContract.Data.DATA1)
                val d3Idx = cursor.getColumnIndex(ContactsContract.Data.DATA3)

                while (cursor.moveToNext()) {
                    if (idIdx < 0 || mimeIdx < 0) continue
                    val dataId = cursor.getLong(idIdx)
                    val mime = cursor.getString(mimeIdx) ?: continue
                    val d1 = if (d1Idx >= 0) cursor.getString(d1Idx).orEmpty() else ""
                    val d3 = if (d3Idx >= 0) cursor.getString(d3Idx).orEmpty() else ""
                    result.add(TachyonRow(dataId, mime, d1, d3))
                }
            }
        } catch (_: Exception) {
            return emptyList()
        }
        return result
    }

    private fun findPhoneDataId(context: Context, config: WidgetConfig): Long? {
        val resolvedId = ContactsRepository.resolveCurrentContactId(context, config.contactId, config.lookupKey)
        if (resolvedId <= 0) return null

        val targetDigits = ContactsRepository.normalizeDigits(config.normalizedNumber ?: config.phoneNumber)
        val targetSuffix = targetDigits.takeLast(8)

        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone._ID,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
            ContactsContract.CommonDataKinds.Phone.NORMALIZED_NUMBER
        )
        val selection = "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?"
        val selectionArgs = arrayOf(resolvedId.toString())

        var fallbackId: Long? = null
        try {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                null
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone._ID)
                val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                val normIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NORMALIZED_NUMBER)

                while (cursor.moveToNext()) {
                    if (idIdx < 0) continue
                    val id = cursor.getLong(idIdx)
                    if (fallbackId == null) fallbackId = id
                    val num = if (numIdx >= 0) cursor.getString(numIdx) else null
                    val norm = if (normIdx >= 0) cursor.getString(normIdx) else null
                    val digits = ContactsRepository.normalizeDigits(norm ?: num)
                    if (targetSuffix.isNotEmpty() && (digits == targetDigits || digits.endsWith(targetSuffix))) {
                        return id
                    }
                }
            }
        } catch (_: Exception) {
            return null
        }
        return fallbackId
    }
}
