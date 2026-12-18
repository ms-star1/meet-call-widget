package com.msstar.meetcallwidget.data

enum class CallType(val key: String) {
    VIDEO("video"),
    AUDIO("audio");

    companion object {
        fun fromKey(key: String?): CallType = when (key) {
            AUDIO.key -> AUDIO
            else -> VIDEO
        }
    }
}
