package cn.ppps.forwarder.sender

import android.content.Context
import androidx.core.net.toUri
import cn.ppps.forwarder.R
import cn.ppps.forwarder.core.MessageData
import cn.ppps.forwarder.core.Template
import cn.ppps.forwarder.data.Channel
import cn.ppps.forwarder.data.Configs
import cn.ppps.forwarder.data.Rule
import cn.ppps.forwarder.data.WebhookConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

object WebhookSender : MessageSender {
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    override suspend fun send(
        context: Context,
        channel: Channel,
        rule: Rule,
        message: MessageData
    ): SendResult = withContext(Dispatchers.IO) {
        val config = Configs.parse(channel.config, WebhookConfig::class.java)
        if (config.url.isBlank()) {
            return@withContext SendResult(false, context.getString(R.string.webhook_url_missing))
        }

        val method = config.method.uppercase(Locale.ROOT)
        val headers = parseHeaders(config.headers)
        val contentType = headers.entries.firstOrNull { it.key.equals("Content-Type", true) }?.value

        val bodyTemplate = when {
            config.body.isNotBlank() -> config.body
            rule.template.isNotBlank() -> rule.template
            else -> "{\"from\":\"{{from}}\",\"content\":\"{{content}}\",\"time\":\"{{time}}\",\"device\":\"{{device}}\",\"sim\":\"{{sim}}\"}"
        }
        val trimmedBody = bodyTemplate.trimStart()
        val isJson = contentType?.contains("json", true) == true ||
            trimmedBody.startsWith("{") || trimmedBody.startsWith("[")
        val body = Template.render(context, bodyTemplate, message, jsonEscape = isJson)

        val requestBuilder = Request.Builder()
        for ((key, value) in headers) {
            if (key.isNotBlank()) requestBuilder.header(key, value)
        }

        try {
            when (method) {
                "GET" -> {
                    val uri = config.url.toUri().buildUpon()
                        .appendQueryParameter("from", message.from)
                        .appendQueryParameter("content", message.content)
                        .appendQueryParameter("time", formatTime(message.time))
                        .appendQueryParameter("device", cn.ppps.forwarder.core.Prefs.deviceName(context))
                        .appendQueryParameter("sim", message.sim)
                        .appendQueryParameter("message", Template.render(context, rule.template, message))
                        .build()
                    requestBuilder.url(uri.toString()).get()
                }

                else -> {
                    val defaultContentType = if (isJson) {
                        "application/json; charset=utf-8"
                    } else {
                        "text/plain; charset=utf-8"
                    }
                    val mediaType = (contentType ?: defaultContentType).toMediaType()
                    val requestBody = body.toRequestBody(mediaType)
                    requestBuilder.url(config.url)
                    when (method) {
                        "PUT" -> requestBuilder.put(requestBody)
                        "PATCH" -> requestBuilder.patch(requestBody)
                        else -> requestBuilder.post(requestBody)
                    }
                }
            }

            client.newCall(requestBuilder.build()).execute().use { response ->
                val responseBody = response.body?.string().orEmpty().take(2000)
                val summary = if (responseBody.isBlank()) {
                    context.getString(R.string.http_response, response.code)
                } else {
                    context.getString(R.string.http_response_with_body, response.code, responseBody)
                }
                if (response.isSuccessful) {
                    SendResult(true, summary)
                } else {
                    SendResult(false, summary)
                }
            }
        } catch (e: Exception) {
            SendResult(false, context.getString(R.string.webhook_request_failed, e.message.orEmpty()))
        }
    }

    private fun parseHeaders(raw: String): Map<String, String> {
        val result = linkedMapOf<String, String>()
        for (line in raw.lines()) {
            val index = line.indexOf(':')
            if (index > 0) {
                result[line.substring(0, index).trim()] = line.substring(index + 1).trim()
            }
        }
        return result
    }

    private fun formatTime(time: Long): String =
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(time))
}