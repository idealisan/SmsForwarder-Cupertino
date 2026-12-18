package cn.ppps.forwarder.core

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Telephony
import android.telephony.SubscriptionManager
import androidx.core.content.ContextCompat
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf

class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (!Prefs.isEnabled(context)) return
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION &&
            intent.action != Telephony.Sms.Intents.SMS_DELIVER_ACTION
        ) return

        val parts = try {
            Telephony.Sms.Intents.getMessagesFromIntent(intent)
        } catch (e: Exception) {
            emptyArray()
        }
        if (parts.isEmpty()) return

        val grouped = parts.groupBy { it.displayOriginatingAddress ?: it.originatingAddress ?: "" }
        val workManager = WorkManager.getInstance(context)
        for ((from, messages) in grouped) {
            val content = messages.joinToString("") { it.messageBody.orEmpty() }
            if (content.isEmpty()) continue
            val time = messages.firstOrNull()?.timestampMillis ?: System.currentTimeMillis()
            val request = OneTimeWorkRequestBuilder<ForwardWorker>().setInputData(
                workDataOf(
                    ForwardWorker.KEY_FROM to from,
                    ForwardWorker.KEY_CONTENT to content,
                    ForwardWorker.KEY_TIME to time,
                    ForwardWorker.KEY_SIM to simLabel(context, intent)
                )
            ).build()
            workManager.enqueue(request)
        }
    }

    private fun simLabel(context: Context, intent: Intent): String {
        val extras = intent.extras
        val slot = extras?.getInt("slot", -1) ?: -1
        val simId = extras?.getInt("simId", -1) ?: -1
        val subscription = extras?.getInt("subscription", -1)?.takeIf { it >= 0 } ?: simId
        var resolvedSlot = when {
            slot == 0 || slot == 1 -> slot
            simId == 0 || simId == 1 -> simId
            else -> -1
        }

        if (subscription >= 0 &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            try {
                val info = SubscriptionManager.from(context).activeSubscriptionInfoList
                    ?.firstOrNull { it.subscriptionId == subscription }
                if (info != null) resolvedSlot = info.simSlotIndex
            } catch (e: Exception) {
                // 保留广播中的卡槽信息
            }
        }

        return when (resolvedSlot) {
            0 -> "SIM1"
            1 -> "SIM2"
            else -> ""
        }
    }
}