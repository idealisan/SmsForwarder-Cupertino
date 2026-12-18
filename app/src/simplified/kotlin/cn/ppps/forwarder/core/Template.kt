package cn.ppps.forwarder.core

import android.content.Context
import cn.ppps.forwarder.R
import com.google.gson.Gson
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class MessageData(
    val from: String,
    val content: String,
    val time: Long,
    val sim: String = ""
)

object Template {
    fun default(context: Context): String = context.getString(R.string.default_template)

    fun render(
        context: Context,
        template: String,
        message: MessageData,
        jsonEscape: Boolean = false
    ): String {
        val actual = template.ifBlank { default(context) }
        val values = mapOf(
            "from" to message.from,
            "content" to message.content,
            "time" to formatTime(message.time),
            "device" to Prefs.deviceName(context),
            "sim" to message.sim
        )
        var result = actual
        for ((key, value) in values) {
            val replacement = if (jsonEscape) escapeJson(value) else value
            result = result.replace("{{\$key}}", replacement)
        }
        return result
    }

    private fun formatTime(time: Long): String =
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(time))

    private fun escapeJson(value: String): String {
        val json = Gson().toJson(value)
        return if (json.length >= 2) json.substring(1, json.length - 1) else json
    }
}