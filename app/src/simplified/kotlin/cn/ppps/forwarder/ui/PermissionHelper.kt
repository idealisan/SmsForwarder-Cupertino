package cn.ppps.forwarder.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import cn.ppps.forwarder.R

object PermissionHelper {
    fun requiredPermissions(): Array<String> {
        val permissions = mutableListOf(
            Manifest.permission.RECEIVE_SMS,
            Manifest.permission.SEND_SMS,
            Manifest.permission.READ_PHONE_STATE
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        return permissions.toTypedArray()
    }

    fun statusText(context: Context): String {
        val items = mutableListOf(
            Manifest.permission.RECEIVE_SMS to R.string.permission_receive_sms,
            Manifest.permission.SEND_SMS to R.string.permission_send_sms,
            Manifest.permission.READ_PHONE_STATE to R.string.permission_phone
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            items.add(Manifest.permission.POST_NOTIFICATIONS to R.string.permission_notifications)
        }
        return items.joinToString("\n") { (permission, label) ->
            val granted = ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
            val state = context.getString(if (granted) R.string.permission_granted else R.string.permission_denied)
            "${context.getString(label)}：$state"
        }
    }
}