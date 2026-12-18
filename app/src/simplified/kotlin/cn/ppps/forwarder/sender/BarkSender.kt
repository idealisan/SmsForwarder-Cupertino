package cn.ppps.forwarder.sender

import android.content.Context
import cn.ppps.forwarder.R
import cn.ppps.forwarder.core.MessageData
import cn.ppps.forwarder.core.Template
import cn.ppps.forwarder.data.BarkConfig
import cn.ppps.forwarder.data.Channel
import cn.ppps.forwarder.data.Configs
import cn.ppps.forwarder.data.Rule
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.concurrent.TimeUnit

object BarkSender : MessageSender {
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    override suspend fun send(
        context: Context,
        channel: Channel,
        rule: Rule,
        message: MessageData
    ): SendResult = withContext(Dispatchers.IO) {
        val config = Configs.parse(channel.config, BarkConfig::class.java)
        if (config.server.isBlank()) {
            return@withContext SendResult(false, context.getString(R.string.bark_server_missing))
        }

        val title = Template.render(context, context.getString(R.string.bark_default_title), message)
        val body = Template.render(context, rule.template, message)
        val payload = mutableMapOf<String, Any>(
            "title" to title,
            "body" to body,
            "isArchive" to 1
        )
        if (config.group.isNotBlank()) payload["group"] = config.group

        try {
            val request = Request.Builder()
                .url(config.server.trim())
                .post(Gson().toJson(payload).toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()
            client.newCall(request).execute().use { response ->
                val responseBody = response.body?.string().orEmpty().take(2000)
                val summary = if (responseBody.isBlank()) {
                    context.getString(R.string.http_response, response.code)
                } else {
                    context.getString(R.string.http_response_with_body, response.code, responseBody)
                }
                if (response.isSuccessful) SendResult(true, summary) else SendResult(false, summary)
            }
        } catch (e: Exception) {
            SendResult(false, context.getString(R.string.bark_request_failed, e.message.orEmpty()))
        }
    }
}