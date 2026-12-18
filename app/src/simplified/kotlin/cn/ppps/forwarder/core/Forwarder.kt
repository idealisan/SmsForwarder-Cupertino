package cn.ppps.forwarder.core

import android.content.Context
import cn.ppps.forwarder.R
import cn.ppps.forwarder.data.AppDatabase
import cn.ppps.forwarder.data.ForwardLog
import cn.ppps.forwarder.data.LogStatus
import cn.ppps.forwarder.sender.SenderFactory

object Forwarder {
    suspend fun handle(context: Context, message: MessageData) {
        val db = AppDatabase.get(context)
        val rules = db.ruleDao().enabledRules()
        for (rule in rules) {
            if (!RuleMatcher.matches(rule, message)) continue
            val channel = db.channelDao().get(rule.channelId)
            val log = ForwardLog(
                time = System.currentTimeMillis(),
                msgTime = message.time,
                sender = message.from,
                content = message.content,
                sim = message.sim,
                ruleId = rule.id,
                ruleName = rule.name,
                channelId = rule.channelId,
                channelName = channel?.name ?: context.getString(R.string.channel_deleted),
                status = LogStatus.PENDING
            )
            val logId = db.logDao().insert(log)
            if (channel == null) {
                db.logDao().update(
                    log.copy(
                        id = logId,
                        status = LogStatus.FAILED,
                        response = context.getString(R.string.channel_missing)
                    )
                )
                continue
            }
            if (!channel.enabled) {
                db.logDao().update(
                    log.copy(
                        id = logId,
                        status = LogStatus.FAILED,
                        response = context.getString(R.string.channel_disabled_message)
                    )
                )
                continue
            }
            val result = SenderFactory.get(channel.type).send(context, channel, rule, message)
            db.logDao().update(
                log.copy(
                    id = logId,
                    status = if (result.success) LogStatus.SUCCESS else LogStatus.FAILED,
                    response = result.message
                )
            )
        }
    }

    suspend fun retry(context: Context, logId: Long): Boolean {
        val db = AppDatabase.get(context)
        val log = db.logDao().get(logId) ?: return false
        val rule = db.ruleDao().get(log.ruleId) ?: return false
        val channel = db.channelDao().get(log.channelId) ?: return false
        if (!channel.enabled) {
            db.logDao().update(
                log.copy(
                    status = LogStatus.FAILED,
                    response = context.getString(R.string.channel_disabled_message)
                )
            )
            return false
        }
        val message = MessageData(log.sender, log.content, log.msgTime, log.sim)
        db.logDao().update(
            log.copy(status = LogStatus.PENDING, response = context.getString(R.string.retrying))
        )
        val result = SenderFactory.get(channel.type).send(context, channel, rule, message)
        db.logDao().update(
            log.copy(
                time = System.currentTimeMillis(),
                status = if (result.success) LogStatus.SUCCESS else LogStatus.FAILED,
                response = result.message
            )
        )
        return result.success
    }
}