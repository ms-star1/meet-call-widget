package com.msstar.meetcallwidget.data

data class WidgetConfig(
    val contactId: Long,
    val lookupKey: String,
    val displayName: String,
    val phoneNumber: String,
    val normalizedNumber: String?,
    val photoUri: String?,
    val callType: CallType
)
