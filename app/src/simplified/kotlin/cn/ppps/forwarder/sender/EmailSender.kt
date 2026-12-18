package cn.ppps.forwarder.sender

import android.content.Context
import cn.ppps.forwarder.R
import cn.ppps.forwarder.core.MessageData
import cn.ppps.forwarder.core.Template
import cn.ppps.forwarder.data.Channel
import cn.ppps.forwarder.data.Configs
import cn.ppps.forwarder.data.EmailConfig
import cn.ppps.forwarder.data.Rule
import jakarta.mail.Authenticator
import jakarta.mail.PasswordAuthentication
import jakarta.mail.Session
import jakarta.mail.Transport
import jakarta.mail.internet.InternetAddress
import jakarta.mail.internet.MimeMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Properties

object EmailSender : MessageSender {
    override suspend fun send(
        context: Context,
        channel: Channel,
        rule: Rule,
        message: MessageData
    ): SendResult = withContext(Dispatchers.IO) {
        val config = Configs.parse(channel.config, EmailConfig::class.java)
        if (config.host.isBlank() || config.username.isBlank() || config.to.isBlank()) {
            return@withContext SendResult(false, context.getString(R.string.email_config_missing))
        }

        val properties = Properties().apply {
            put("mail.smtp.host", config.host)
            put("mail.smtp.port", config.port.ifBlank { if (config.ssl) "465" else "587" })
            put("mail.smtp.auth", "true")
            put("mail.smtp.connectiontimeout", "20000")
            put("mail.smtp.timeout", "30000")
            put("mail.smtp.writetimeout", "30000")
            if (config.ssl) {
                put("mail.smtp.ssl.enable", "true")
                put("mail.smtp.ssl.protocols", "TLSv1.2")
            }
            if (config.startTls) {
                put("mail.smtp.starttls.enable", "true")
            }
        }

        try {
            val session = Session.getInstance(properties, object : Authenticator() {
                override fun getPasswordAuthentication(): PasswordAuthentication {
                    return PasswordAuthentication(config.username, config.password)
                }
            })
            val mimeMessage = MimeMessage(session).apply {
                setFrom(InternetAddress(config.from.ifBlank { config.username }))
                val recipients = config.to.split(Regex("[,，;；\n]+"))
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                setRecipients(MimeMessage.RecipientType.TO, recipients.joinToString(","))
                val subjectTemplate = config.subject.ifBlank { context.getString(R.string.email_default_subject) }
                subject = Template.render(context, subjectTemplate, message)
                setText(Template.render(context, rule.template, message), "UTF-8")
            }
            Transport.send(mimeMessage)
            SendResult(true, context.getString(R.string.email_submitted))
        } catch (e: Exception) {
            SendResult(false, context.getString(R.string.email_send_failed, e.message.orEmpty()))
        }
    }
}