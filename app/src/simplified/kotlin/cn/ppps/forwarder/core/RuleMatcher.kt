package cn.ppps.forwarder.core

import cn.ppps.forwarder.data.MatchField
import cn.ppps.forwarder.data.MatchMode
import cn.ppps.forwarder.data.Rule

object RuleMatcher {
    fun matches(rule: Rule, message: MessageData): Boolean {
        if (rule.matchField == MatchField.ALL) return true
        val target = when (rule.matchField) {
            MatchField.SENDER -> message.from
            MatchField.CONTENT -> message.content
            else -> return false
        }
        val pattern = rule.pattern
        if (pattern.isEmpty() && rule.matchMode != MatchMode.REGEX) return false
        return try {
            when (rule.matchMode) {
                MatchMode.CONTAINS -> target.contains(pattern, ignoreCase = true)
                MatchMode.EQUALS -> target.equals(pattern, ignoreCase = true)
                MatchMode.STARTS_WITH -> target.startsWith(pattern, ignoreCase = true)
                MatchMode.ENDS_WITH -> target.endsWith(pattern, ignoreCase = true)
                MatchMode.REGEX -> Regex(pattern).containsMatchIn(target)
                else -> false
            }
        } catch (e: Exception) {
            false
        }
    }
}