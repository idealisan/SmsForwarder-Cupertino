package cn.ppps.forwarder.sender

import android.content.Context
import cn.ppps.forwarder.R
import cn.ppps.forwarder.core.MessageData
import cn.ppps.forwarder.data.Channel
import cn.ppps.forwarder.data.ChannelType
import cn.ppps.forwarder.data.Rule

data class SendResult(val success: Boolean, val message: String)

fun interface MessageSender {
    suspend fun send(
        context: Context,
        channel: Channel,
        rule: Rule,
        message: MessageData
    ): SendResult
}

object SenderFactory {
    fun get(type: String): MessageSender = when (type) {
        ChannelType.SMS -> SmsSender
        ChannelType.WEBHOOK -> WebhookSender
        ChannelType.BARK -> BarkSender
        ChannelType.EMAIL -> EmailSender
        else -> MessageSender { context, _, _, _ ->
            SendResult(false, context.getString(R.string.unknown_channel_type, type))
        }
    }
}