package com.musicium.util

import android.util.Log

/** Single logging path. Logcat only — nothing leaves the device, no analytics. */
object AppLog {
    const val TAG = "SimpleMusic"

    var enabled: Boolean = true

    fun i(msg: String) { if (enabled) Log.i(TAG, msg) }
    fun w(msg: String, t: Throwable? = null) {
        if (!enabled) return
        if (t == null) Log.w(TAG, msg) else Log.w(TAG, msg, t)
    }
    fun e(msg: String, t: Throwable? = null) {
        if (!enabled) return
        if (t == null) Log.e(TAG, msg) else Log.e(TAG, msg, t)
    }

    /** Watch with: adb logcat -s SimpleMusic:V */
    fun howTo(): String = "adb logcat -s $TAG:V"
}
