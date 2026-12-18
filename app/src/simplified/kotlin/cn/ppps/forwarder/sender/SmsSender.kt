package cn.ppps.forwarder.sender

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.telephony.SmsManager
import android.telephony.SubscriptionManager
import androidx.core.content.ContextCompat
import cn.ppps.forwarder.R
import cn.ppps.forwarder.core.MessageData
import cn.ppps.forwarder.core.Template
import cn.ppps.forwarder.data.Channel
import cn.ppps.forwarder.data.Configs
import cn.ppps.forwarder.data.Rule
import cn.ppps.forwarder.data.SmsConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object SmsSender : MessageSender {
    override suspend fun send(
        context: Context,
        channel: Channel,
        rule: Rule,
        message: MessageData
    ): SendResult = withContext(Dispatchers.IO) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.SEND_SMS) != PackageManager.PERMISSION_GRANTED) {
            return@withContext SendResult(false, context.getString(R.string.sms_permission_missing))
        }
        val config = Configs.parse(channel.config, SmsConfig::class.java)
        val phones = config.phones.split(Regex("[,，;；\n]+"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        if (phones.isEmpty()) {
            return@withContext SendResult(false, context.getString(R.string.sms_no_phones))
        }

        val content = Template.render(context, rule.template, message)
        try {
            val smsManager = getSmsManager(context, config.simSlot)
            val parts = smsManager.divideMessage(content)
            for (phone in phones) {
                if (parts.size > 1) {
                    smsManager.sendMultipartTextMessage(phone, null, parts, null, null)
                } else {
                    smsManager.sendTextMessage(phone, null, content, null, null)
                }
            }
            SendResult(true, context.getString(R.string.sms_submitted, phones.size))
        } catch (e: Exception) {
            SendResult(false, context.getString(R.string.sms_send_failed, e.message.orEmpty()))
        }
    }

    private fun getSmsManager(context: Context, simSlot: Int): SmsManager {
        if (simSlot == 0 || Build.VERSION.SDK_INT < Build.VERSION_CODES.LOLLIPOP_MR1) {
            return SmsManager.getDefault()
        }
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED) {
            try {
                val subscriptionManager = SubscriptionManager.from(context)
                val info = subscriptionManager.activeSubscriptionInfoList
                    ?.firstOrNull { it.simSlotIndex == simSlot - 1 }
                if (info != null) {
                    return SmsManager.getSmsManagerForSubscriptionId(info.subscriptionId)
                }
            } catch (e: Exception) {
                // 回退到默认卡
            }
        }
        return SmsManager.getDefault()
    }
}