package cn.ppps.forwarder.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.net.toUri
import androidx.fragment.app.Fragment
import cn.ppps.forwarder.R
import cn.ppps.forwarder.core.ForwardService
import cn.ppps.forwarder.core.Prefs
import com.google.android.material.switchmaterial.SwitchMaterial
import com.google.android.material.textfield.TextInputEditText

class SettingsFragment : Fragment(R.layout.fragment_settings) {
    private lateinit var permissionStatus: TextView

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { refreshPermissions() }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val context = requireContext()
        val enabled = view.findViewById<SwitchMaterial>(R.id.switch_enabled)
        val deviceName = view.findViewById<TextInputEditText>(R.id.edit_device_name)
        val startBoot = view.findViewById<SwitchMaterial>(R.id.switch_start_boot)
        val keepAlive = view.findViewById<SwitchMaterial>(R.id.switch_keep_alive)
        permissionStatus = view.findViewById(R.id.permission_status)

        enabled.isChecked = Prefs.isEnabled(context)
        deviceName.setText(Prefs.deviceName(context))
        startBoot.isChecked = Prefs.startOnBoot(context)
        keepAlive.isChecked = Prefs.keepAlive(context)

        enabled.setOnCheckedChangeListener { _, checked -> Prefs.setEnabled(context, checked) }
        startBoot.setOnCheckedChangeListener { _, checked -> Prefs.setStartOnBoot(context, checked) }
        keepAlive.setOnCheckedChangeListener { _, checked ->
            Prefs.setKeepAlive(context, checked)
            if (checked) ForwardService.start(context) else ForwardService.stop(context)
        }
        view.findViewById<Button>(R.id.btn_save_device).setOnClickListener {
            Prefs.setDeviceName(context, deviceName.text?.toString().orEmpty())
            Toast.makeText(context, R.string.saved, Toast.LENGTH_SHORT).show()
        }
        view.findViewById<Button>(R.id.btn_permissions).setOnClickListener {
            permissionLauncher.launch(PermissionHelper.requiredPermissions())
        }
        view.findViewById<Button>(R.id.btn_battery).setOnClickListener {
            openBatterySettings()
        }
        view.findViewById<TextView>(R.id.version_text).text = versionText()
        refreshPermissions()
    }

    override fun onResume() {
        super.onResume()
        if (::permissionStatus.isInitialized) refreshPermissions()
    }

    private fun refreshPermissions() {
        permissionStatus.text = PermissionHelper.statusText(requireContext())
    }

    private fun openBatterySettings() {
        val context = requireContext()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                    data = "package:${context.packageName}".toUri()
                }
                startActivity(intent)
                return
            } catch (e: ActivityNotFoundException) {
                try {
                    startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                    return
                } catch (ignored: Exception) {
                }
            }
        }
        try {
            startActivity(Intent(Settings.ACTION_SETTINGS))
        } catch (ignored: Exception) {
        }
    }

    private fun versionText(): String {
        val context = requireContext()
        val version = try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        } catch (e: Exception) {
            "-"
        }
        return getString(R.string.settings_version_format, getString(R.string.settings_version), version)
    }
}