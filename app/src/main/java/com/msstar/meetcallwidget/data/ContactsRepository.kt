package com.msstar.meetcallwidget.data

import android.content.Context
import android.provider.ContactsContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object ContactsRepository {

    private const val TACHYON_MIME_PREFIX = "vnd.android.cursor.item/com.google.android.apps.tachyon"

    suspend fun loadContacts(context: Context): List<ContactItem> = withContext(Dispatchers.IO) {
        val meetContactIds = queryMeetContactIds(context)
        val resolver = context.contentResolver

        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
            ContactsContract.CommonDataKinds.Phone.NORMALIZED_NUMBER,
            ContactsContract.CommonDataKinds.Phone.TYPE,
            ContactsContract.CommonDataKinds.Phone.LABEL,
            ContactsContract.CommonDataKinds.Phone.PHOTO_THUMBNAIL_URI,
            ContactsContract.CommonDataKinds.Phone._ID
        )

        val contactsMap = LinkedHashMap<Long, MutableContactBuilder>()

        resolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            projection,
            null,
            null,
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY} COLLATE NOCASE ASC"
        )?.use { cursor ->
            val idIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
            val lookupIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY)
            val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY)
            val numberIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
            val normIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NORMALIZED_NUMBER)
            val typeIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.TYPE)
            val labelIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.LABEL)
            val photoIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.PHOTO_THUMBNAIL_URI)
            val dataIdIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone._ID)

            while (cursor.moveToNext()) {
                val contactId = if (idIdx >= 0) cursor.getLong(idIdx) else continue
                val rawNumber = if (numberIdx >= 0) cursor.getString(numberIdx)?.trim() else null
                if (rawNumber.isNullOrBlank()) continue

                val lookupKey = if (lookupIdx >= 0) cursor.getString(lookupIdx).orEmpty() else ""
                val displayName = (if (nameIdx >= 0) cursor.getString(nameIdx) else null)
                    ?.takeIf { it.isNotBlank() } ?: rawNumber
                val normalized = if (normIdx >= 0) cursor.getString(normIdx) else null
                val phoneType = if (typeIdx >= 0) cursor.getInt(typeIdx) else ContactsContract.CommonDataKinds.Phone.TYPE_OTHER
                val customLabel = if (labelIdx >= 0) cursor.getString(labelIdx) else null
                val typeLabel = ContactsContract.CommonDataKinds.Phone.getTypeLabel(
                    context.resources,
                    phoneType,
                    customLabel
                ).toString()
                val photoUri = if (photoIdx >= 0) cursor.getString(photoIdx) else null
                val dataId = if (dataIdIdx >= 0) cursor.getLong(dataIdIdx) else -1L

                val builder = contactsMap.getOrPut(contactId) {
                    MutableContactBuilder(
                        contactId = contactId,
                        lookupKey = lookupKey,
                        displayName = displayName,
                        photoUri = photoUri,
                        hasMeetData = meetContactIds.contains(contactId)
                    )
                }

                if (builder.photoUri == null && photoUri != null) {
                    builder.photoUri = photoUri
                }

                val dedupKey = normalizeDigits(normalized ?: rawNumber)
                if (builder.seenNumbers.add(dedupKey)) {
                    builder.phones.add(
                        PhoneEntry(
                            number = rawNumber,
                            normalizedNumber = normalized,
                            label = typeLabel,
                            dataId = dataId
                        )
                    )
                }
            }
        }

        contactsMap.values.map { it.build() }
    }

    fun resolveCurrentContactId(context: Context, contactId: Long, lookupKey: String): Long {
        if (lookupKey.isNotBlank()) {
            val lookupUri = ContactsContract.Contacts.getLookupUri(contactId, lookupKey)
            if (lookupUri != null) {
                val resolved = ContactsContract.Contacts.lookupContact(context.contentResolver, lookupUri)
                if (resolved != null) {
                    val id = resolved.lastPathSegment?.toLongOrNull()
                    if (id != null && id > 0) return id
                }
            }
        }
        return contactId
    }

    private fun queryMeetContactIds(context: Context): Set<Long> {
        val ids = HashSet<Long>()
        val projection = arrayOf(ContactsContract.Data.CONTACT_ID)
        val selection = "${ContactsContract.Data.MIMETYPE} LIKE ?"
        val selectionArgs = arrayOf("$TACHYON_MIME_PREFIX%")

        try {
            context.contentResolver.query(
                ContactsContract.Data.CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                null
            )?.use { cursor ->
                val idx = cursor.getColumnIndex(ContactsContract.Data.CONTACT_ID)
                while (cursor.moveToNext()) {
                    if (idx >= 0) {
                        ids.add(cursor.getLong(idx))
                    }
                }
            }
        } catch (_: SecurityException) {
            // Permission not granted yet
        }
        return ids
    }

    fun normalizeDigits(number: String?): String {
        if (number.isNullOrBlank()) return ""
        return number.filter { it.isDigit() || it == '+' }
    }

    private class MutableContactBuilder(
        val contactId: Long,
        val lookupKey: String,
        val displayName: String,
        var photoUri: String?,
        val hasMeetData: Boolean
    ) {
        val seenNumbers = HashSet<String>()
        val phones = ArrayList<PhoneEntry>()

        fun build() = ContactItem(
            contactId = contactId,
            lookupKey = lookupKey,
            displayName = displayName,
            phoneNumbers = phones,
            photoUri = photoUri,
            hasMeetData = hasMeetData
        )
    }
}
