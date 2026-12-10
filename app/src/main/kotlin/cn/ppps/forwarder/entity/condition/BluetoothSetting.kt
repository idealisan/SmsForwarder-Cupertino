package cn.ppps.forwarder.entity.condition

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import cn.ppps.forwarder.App
import cn.ppps.forwarder.R
import com.xuexiang.xutil.resource.ResUtils.getString
import java.io.Serializable

data class BluetoothSetting(
    var description: String = "",
    var action: String = BluetoothAdapter.ACTION_STATE_CHANGED,
    var state: Int = BluetoothAdapter.STATE_ON,
    var result: Int = 1,
    var device: String = "",
) : Serializable {

    constructor(action: String, state: Int, result: Int, deviceAddress: String) : this() {
        this.action = action
        this.state = state
        this.result = result
        device = deviceAddress
        val sb = StringBuilder()

        if (this.action == BluetoothAdapter.ACTION_STATE_CHANGED) {
            sb.append(getString(R.string.bluetooth_state_changed)).append(", ").append(getString(R.string.specified_state)).append(": ")
            if (this.state == BluetoothAdapter.STATE_ON) {
                sb.append(getString(R.string.state_on))
            } else {
                sb.append(getString(R.string.state_off))
            }
        } else if (this.action == BluetoothAdapter.ACTION_DISCOVERY_FINISHED) {
            sb.append(getString(R.string.bluetooth_discovery_finished)).append(", ")
            if (this.result == 1) {
                sb.append(getString(R.string.discovered))
            } else {
                sb.append(getString(R.string.undiscovered))
            }
            val blank = if (App.isNeedSpaceBetweenWords) " " else ""
            sb.append(blank).append(getString(R.string.specified_device)).append(": ").append(device)
        } else {
            if (this.action == BluetoothDevice.ACTION_ACL_CONNECTED) {
                sb.append(getString(R.string.bluetooth_acl_connected))
            } else if (this.action == BluetoothDevice.ACTION_ACL_DISCONNECTED) {
                sb.append(getString(R.string.bluetooth_acl_disconnected))
            }
            sb.append(", ").append(getString(R.string.specified_device)).append(": ").append(device)
        }

        description = sb.toString()
    }

    fun getActionString(): String {
        return action
    }
}
