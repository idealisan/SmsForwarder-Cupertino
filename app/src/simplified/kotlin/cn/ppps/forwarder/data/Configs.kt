package cn.ppps.forwarder.data

import com.google.gson.Gson

data class SmsConfig(
    val phones: String = "",
    // 0=默认卡，1=卡槽1，2=卡槽2
    val simSlot: Int = 0
)

data class WebhookConfig(
    val url: String = "",
    val method: String = "POST",
    val headers: String = "",
    val body: String = ""
)

data class BarkConfig(
    val server: String = "",
    val group: String = ""
)

data class EmailConfig(
    val host: String = "",
    val port: String = "465",
    val ssl: Boolean = true,
    val startTls: Boolean = false,
    val username: String = "",
    val password: String = "",
    val from: String = "",
    val to: String = "",
    val subject: String = ""
)

object Configs {
    private val gson = Gson()

    fun <T> parse(json: String, clazz: Class<T>): T {
        return try {
            gson.fromJson(json, clazz) ?: clazz.getDeclaredConstructor().newInstance()
        } catch (e: Exception) {
            clazz.getDeclaredConstructor().newInstance()
        }
    }

    fun toJson(value: Any): String = gson.toJson(value)
}