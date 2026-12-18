package com.msstar.meetcallwidget.data

data class PhoneEntry(
    val number: String,
    val normalizedNumber: String?,
    val label: String,
    val dataId: Long
)

data class ContactItem(
    val contactId: Long,
    val lookupKey: String,
    val displayName: String,
    val phoneNumbers: List<PhoneEntry>,
    val photoUri: String?,
    val hasMeetData: Boolean
) {
    val primaryPhone: String
        get() = phoneNumbers.firstOrNull()?.number.orEmpty()
}
