package cn.ppps.forwarder.core

import android.content.Context
import android.os.Build
import androidx.core.content.edit

object Prefs {
    private const val FILE = "settings"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_DEVICE_NAME = "device_name"
    private const val KEY_START_ON_BOOT = "start_on_boot"
    private const val KEY_KEEP_ALIVE = "keep_alive"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun isEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_ENABLED, true)

    fun setEnabled(context: Context, value: Boolean) {
        prefs(context).edit { putBoolean(KEY_ENABLED, value) }
    }

    fun deviceName(context: Context): String =
        prefs(context).getString(KEY_DEVICE_NAME, null)?.ifBlank { Build.MODEL }
            ?: Build.MODEL

    fun setDeviceName(context: Context, value: String) {
        prefs(context).edit { putString(KEY_DEVICE_NAME, value.trim()) }
    }

    fun startOnBoot(context: Context): Boolean = prefs(context).getBoolean(KEY_START_ON_BOOT, true)

    fun setStartOnBoot(context: Context, value: Boolean) {
        prefs(context).edit { putBoolean(KEY_START_ON_BOOT, value) }
    }

    fun keepAlive(context: Context): Boolean = prefs(context).getBoolean(KEY_KEEP_ALIVE, false)

    fun setKeepAlive(context: Context, value: Boolean) {
        prefs(context).edit { putBoolean(KEY_KEEP_ALIVE, value) }
    }
}