package cn.ppps.forwarder.data

import androidx.room.Entity
import androidx.room.PrimaryKey

object ChannelType {
    const val SMS = "sms"
    const val WEBHOOK = "webhook"
    const val BARK = "bark"
    const val EMAIL = "email"
}

object MatchField {
    const val ALL = "all"
    const val SENDER = "sender"
    const val CONTENT = "content"
}

object MatchMode {
    const val CONTAINS = "contains"
    const val EQUALS = "equals"
    const val STARTS_WITH = "starts_with"
    const val ENDS_WITH = "ends_with"
    const val REGEX = "regex"
}

object LogStatus {
    const val FAILED = 0
    const val PENDING = 1
    const val SUCCESS = 2
}

@Entity(tableName = "channel")
data class Channel(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String = "",
    val type: String = ChannelType.SMS,
    val config: String = "{}",
    val enabled: Boolean = true
)

@Entity(tableName = "rule")
data class Rule(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String = "",
    val enabled: Boolean = true,
    val matchField: String = MatchField.ALL,
    val matchMode: String = MatchMode.CONTAINS,
    val pattern: String = "",
    val channelId: Long = 0,
    val template: String = ""
)

@Entity(tableName = "forward_log")
data class ForwardLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val time: Long = System.currentTimeMillis(),
    val msgTime: Long = time,
    val sender: String = "",
    val content: String = "",
    val sim: String = "",
    val ruleId: Long = 0,
    val ruleName: String = "",
    val channelId: Long = 0,
    val channelName: String = "",
    val status: Int = LogStatus.PENDING,
    val response: String = ""
)