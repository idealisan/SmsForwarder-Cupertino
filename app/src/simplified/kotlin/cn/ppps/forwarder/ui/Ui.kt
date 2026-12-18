package cn.ppps.forwarder.ui

import android.content.Context
import cn.ppps.forwarder.R
import cn.ppps.forwarder.data.BarkConfig
import cn.ppps.forwarder.data.Channel
import cn.ppps.forwarder.data.ChannelType
import cn.ppps.forwarder.data.Configs
import cn.ppps.forwarder.data.EmailConfig
import cn.ppps.forwarder.data.MatchField
import cn.ppps.forwarder.data.MatchMode
import cn.ppps.forwarder.data.Rule
import cn.ppps.forwarder.data.SmsConfig
import cn.ppps.forwarder.data.WebhookConfig
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Ui {
    fun shortTime(time: Long): String =
        SimpleDateFormat("MM-dd HH:mm:ss", Locale.getDefault()).format(Date(time))

    fun fullTime(time: Long): String =
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(time))

    fun channelTypeName(context: Context, type: String): String = when (type) {
        ChannelType.SMS -> context.getString(R.string.channel_type_sms)
        ChannelType.WEBHOOK -> context.getString(R.string.channel_type_webhook)
        ChannelType.BARK -> context.getString(R.string.channel_type_bark)
        ChannelType.EMAIL -> context.getString(R.string.channel_type_email)
        else -> type
    }

    fun channelSummary(channel: Channel): String = when (channel.type) {
        ChannelType.SMS -> Configs.parse(channel.config, SmsConfig::class.java).phones
        ChannelType.WEBHOOK -> Configs.parse(channel.config, WebhookConfig::class.java).url
        ChannelType.BARK -> Configs.parse(channel.config, BarkConfig::class.java).server
        ChannelType.EMAIL -> Configs.parse(channel.config, EmailConfig::class.java).to
        else -> ""
    }

    fun ruleSummary(context: Context, rule: Rule): String {
        if (rule.matchField == MatchField.ALL) return context.getString(R.string.all_messages)
        val field = when (rule.matchField) {
            MatchField.SENDER -> context.getString(R.string.match_field_sender)
            MatchField.CONTENT -> context.getString(R.string.match_field_content)
            else -> rule.matchField
        }
        val mode = when (rule.matchMode) {
            MatchMode.CONTAINS -> context.getString(R.string.match_mode_contains)
            MatchMode.EQUALS -> context.getString(R.string.match_mode_equals)
            MatchMode.STARTS_WITH -> context.getString(R.string.match_mode_starts_with)
            MatchMode.ENDS_WITH -> context.getString(R.string.match_mode_ends_with)
            MatchMode.REGEX -> context.getString(R.string.match_mode_regex)
            else -> rule.matchMode
        }
        return context.getString(R.string.rule_summary_format, field, mode, rule.pattern)
    }
}