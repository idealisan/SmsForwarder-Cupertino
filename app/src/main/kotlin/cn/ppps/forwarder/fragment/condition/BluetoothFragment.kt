package cn.ppps.forwarder.fragment.condition

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.ppps.forwarder.R
import cn.ppps.forwarder.core.BaseFragment
import cn.ppps.forwarder.core.Core
import cn.ppps.forwarder.databinding.FragmentTasksConditionBluetoothBinding
import cn.ppps.forwarder.entity.condition.BluetoothSetting
import cn.ppps.forwarder.service.BluetoothScanService
import cn.ppps.forwarder.utils.ACTION_START
import cn.ppps.forwarder.utils.KEY_BACK_DATA_CONDITION
import cn.ppps.forwarder.utils.KEY_BACK_DESCRIPTION_CONDITION
import cn.ppps.forwarder.utils.Log
import cn.ppps.forwarder.utils.SettingUtils
import cn.ppps.forwarder.utils.TASK_CONDITION_BLUETOOTH
import cn.ppps.forwarder.utils.XToastUtils
import com.google.gson.Gson
import com.hjq.permissions.XXPermissions
import com.hjq.permissions.permission.PermissionLists
import com.xuexiang.xpage.annotation.Page
import com.xuexiang.xrouter.annotation.AutoWired
import com.xuexiang.xrouter.launcher.XRouter
import com.xuexiang.xui.widget.actionbar.TitleBar
import io.github.robinpcrd.cupertino.CupertinoButton
import io.github.robinpcrd.cupertino.CupertinoButtonSize
import io.github.robinpcrd.cupertino.CupertinoSurface
import io.github.robinpcrd.cupertino.CupertinoText
import io.github.robinpcrd.cupertino.ExperimentalCupertinoApi
import io.github.robinpcrd.cupertino.theme.CupertinoTheme

@Page(name = "Bluetooth")
@Suppress("PrivatePropertyName", "SameParameterValue", "DEPRECATION")
class BluetoothFragment : BaseFragment<FragmentTasksConditionBluetoothBinding?>() {

    private val TAG: String = BluetoothFragment::class.java.simpleName

    private lateinit var bluetoothAdapter: BluetoothAdapter
    private val bluetoothReceiver = object : BroadcastReceiver() {
        @SuppressLint("MissingPermission", "NotifyDataSetChanged")
        override fun onReceive(context: Context?, intent: Intent?) {
            val action: String? = intent?.action
            when (action) {
                BluetoothDevice.ACTION_FOUND -> {
                    val device: BluetoothDevice? = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                    device?.let {
                        Log.d(TAG, "Discovered device: ${it.name} - ${it.address}")
                    }
                }
                BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> {
                    Log.d(TAG, "Bluetooth scan finished")
                }
            }
        }
    }

    @JvmField
    @AutoWired(name = "event_data_condition")
    var eventData: String? = null

    // UI 状态
    private val uiState = BluetoothUiState()

    override fun initArgs() {
        XRouter.getInstance().inject(this)
    }

    override fun viewBindingInflate(
        inflater: LayoutInflater,
        container: ViewGroup,
    ): FragmentTasksConditionBluetoothBinding {
        return FragmentTasksConditionBluetoothBinding.inflate(inflater, container, false)
    }

    override fun initTitle(): TitleBar? {
        val titleBar = super.initTitle()!!.setImmersive(false).setTitle(R.string.task_bluetooth)
        return titleBar
    }

    override fun initViews() {
        // 恢复设置
        if (eventData != null) {
            val settingVo = Gson().fromJson(eventData, BluetoothSetting::class.java)
            Log.d(TAG, "initViews settingVo:$settingVo")
            uiState.description = settingVo.description
            uiState.action = settingVo.action
            uiState.state = settingVo.state
            uiState.result = settingVo.result
            uiState.deviceAddress = settingVo.device
        } else {
            uiState.action = BluetoothAdapter.ACTION_STATE_CHANGED
            uiState.state = BluetoothAdapter.STATE_ON
            uiState.result = 1
        }

        binding!!.composeBluetooth.setContent {
            BluetoothContent(uiState)
        }

        bluetoothAdapter = BluetoothAdapter.getDefaultAdapter()
        if (bluetoothAdapter == null) {
            XToastUtils.error(getString(R.string.bluetooth_not_supported))
        }
    }

    @OptIn(ExperimentalCupertinoApi::class)
    @Composable
    private fun BluetoothContent(uiState: BluetoothUiState) {
        var action by remember { mutableStateOf(uiState.action) }
        var state by remember { mutableStateOf(uiState.state) }
        var result by remember { mutableStateOf(uiState.result) }
        var deviceAddress by remember { mutableStateOf(uiState.deviceAddress) }
        var description by remember { mutableStateOf(uiState.description) }
        var discoverySeconds by remember { mutableStateOf(uiState.discoverySeconds) }
        var discoveredDevices by remember { mutableStateOf(uiState.discoveredDevices) }

        // 同步 uiState 变化
        androidx.compose.runtime.LaunchedEffect(uiState) {
            action = uiState.action
            state = uiState.state
            result = uiState.result
            deviceAddress = uiState.deviceAddress
            description = uiState.description
            discoverySeconds = uiState.discoverySeconds
            discoveredDevices = uiState.discoveredDevices
        }

        // 倒计时
        androidx.compose.runtime.LaunchedEffect(discoverySeconds) {
            if (discoverySeconds > 0) {
                var remaining = discoverySeconds
                while (remaining > 0) {
                    Thread.sleep(1000)
                    remaining--
                    discoverySeconds = remaining
                    uiState.discoverySeconds = remaining
                }
            }
        }

        val context = LocalContext.current

        CupertinoTheme {
            CupertinoSurface(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // 蓝牙图标
                    CupertinoText(text = "📱")
                    Spacer(modifier = Modifier.height(16.dp))

                    // 标题
                    CupertinoText(
                        text = getString(R.string.task_bluetooth),
                        style = CupertinoTheme.typography.body,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    CupertinoText(
                        text = description,
                        style = CupertinoTheme.typography.caption1,
                        color = CupertinoTheme.colorScheme.secondaryLabel,
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    // 蓝牙动作选择
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    ) {
                        CupertinoText(
                            text = getString(R.string.task_bluetooth),
                            style = CupertinoTheme.typography.body,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        actionRow(
                            label = getString(R.string.bluetooth_state_changed),
                            value = BluetoothAdapter.ACTION_STATE_CHANGED,
                            selected = action == BluetoothAdapter.ACTION_STATE_CHANGED,
                            onClick = { action = BluetoothAdapter.ACTION_STATE_CHANGED },
                        )
                        if (action == BluetoothAdapter.ACTION_STATE_CHANGED) {
                            Spacer(modifier = Modifier.height(16.dp))
                            stateRow(
                                label = getString(R.string.specified_state),
                                onStateChanged = { state = it },
                                selectedState = state,
                            )
                        }

                        actionRow(
                            label = getString(R.string.bluetooth_discovery_finished),
                            value = BluetoothAdapter.ACTION_DISCOVERY_FINISHED,
                            selected = action == BluetoothAdapter.ACTION_DISCOVERY_FINISHED,
                            onClick = { action = BluetoothAdapter.ACTION_DISCOVERY_FINISHED },
                        )
                        if (action == BluetoothAdapter.ACTION_DISCOVERY_FINISHED) {
                            Spacer(modifier = Modifier.height(16.dp))
                            resultRow(
                                label = getString(R.string.specified_result),
                                onResultChanged = { result = it },
                                selectedResult = result,
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            deviceAddressRow(
                                label = getString(R.string.specified_device),
                                value = deviceAddress,
                                onChange = { deviceAddress = it },
                                hint = getString(R.string.mac_hint),
                            )
                        }

                        actionRow(
                            label = getString(R.string.bluetooth_acl_connected),
                            value = BluetoothDevice.ACTION_ACL_CONNECTED,
                            selected = action == BluetoothDevice.ACTION_ACL_CONNECTED,
                            onClick = { action = BluetoothDevice.ACTION_ACL_CONNECTED },
                        )
                        if (action == BluetoothDevice.ACTION_ACL_CONNECTED) {
                            Spacer(modifier = Modifier.height(16.dp))
                            deviceAddressRow(
                                label = getString(R.string.specified_device),
                                value = deviceAddress,
                                onChange = { deviceAddress = it },
                                hint = getString(R.string.mac_hint),
                            )
                        }

                        actionRow(
                            label = getString(R.string.bluetooth_acl_disconnected),
                            value = BluetoothDevice.ACTION_ACL_DISCONNECTED,
                            selected = action == BluetoothDevice.ACTION_ACL_DISCONNECTED,
                            onClick = { action = BluetoothDevice.ACTION_ACL_DISCONNECTED },
                        )
                        if (action == BluetoothDevice.ACTION_ACL_DISCONNECTED) {
                            Spacer(modifier = Modifier.height(16.dp))
                            deviceAddressRow(
                                label = getString(R.string.specified_device),
                                value = deviceAddress,
                                onChange = { deviceAddress = it },
                                hint = getString(R.string.mac_hint),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // 搜索设备按钮 + 设备列表（仅在搜索完成模式下显示）
                    if (action == BluetoothAdapter.ACTION_DISCOVERY_FINISHED) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CupertinoButton(
                                onClick = {
                                    startBluetoothDiscovery(uiState)
                                },
                                size = CupertinoButtonSize.Small,
                                colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors(),
                            ) {
                                CupertinoText(
                                    text = if (discoverySeconds > 0) getString(R.string.seconds_n, discoverySeconds) else getString(R.string.start_discovery),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        if (discoveredDevices.isNotEmpty()) {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                itemsIndexed(discoveredDevices) { index, device ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        CupertinoText(
                                            text = device.name ?: device.address,
                                            style = CupertinoTheme.typography.body,
                                            modifier = Modifier.weight(1f),
                                        )
                                        CupertinoText(
                                            text = device.address,
                                            style = CupertinoTheme.typography.caption1,
                                            color = CupertinoTheme.colorScheme.secondaryLabel,
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        CupertinoButton(
                                            onClick = {
                                                deviceAddress = device.address
                                                uiState.deviceAddress = device.address
                                            },
                                            size = CupertinoButtonSize.Small,
                                            colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors(),
                                        ) {
                                            CupertinoText(text = getString(R.string.select))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // 底部按钮
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        CupertinoButton(
                            onClick = {
                                popToBack()
                            },
                            size = CupertinoButtonSize.Small,
                            colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors(),
                        ) {
                            CupertinoText(text = getString(R.string.discard))
                        }
                        CupertinoButton(
                            onClick = {
                                val settingVo = checkSetting(action, state, result, deviceAddress, description)
                                val intent = android.content.Intent()
                                intent.putExtra(KEY_BACK_DESCRIPTION_CONDITION, settingVo.description)
                                intent.putExtra(KEY_BACK_DATA_CONDITION, Gson().toJson(settingVo))
                                setFragmentResult(TASK_CONDITION_BLUETOOTH, intent)
                                popToBack()
                            },
                            size = CupertinoButtonSize.Small,
                            colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors(),
                        ) {
                            CupertinoText(text = getString(R.string.submit))
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun actionRow(
        label: String,
        value: String,
        selected: Boolean,
        onClick: () -> Unit,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CupertinoButton(
                onClick = onClick,
                size = CupertinoButtonSize.Small,
                colors = if (selected)
                    io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors()
                else
                    io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors(),
            ) {
                CupertinoText(text = label)
            }
        }
    }

    @Composable
    private fun stateRow(
        label: String,
        onStateChanged: (Int) -> Unit,
        selectedState: Int,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CupertinoText(text = label, style = CupertinoTheme.typography.body)
            Spacer(modifier = Modifier.width(16.dp))
            CupertinoButton(
                onClick = { onStateChanged(BluetoothAdapter.STATE_ON) },
                size = CupertinoButtonSize.Small,
                colors = if (selectedState == BluetoothAdapter.STATE_ON)
                    io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors()
                else
                    io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors(),
            ) {
                CupertinoText(text = getString(R.string.state_on))
            }
            Spacer(modifier = Modifier.width(8.dp))
            CupertinoButton(
                onClick = { onStateChanged(BluetoothAdapter.STATE_OFF) },
                size = CupertinoButtonSize.Small,
                colors = if (selectedState == BluetoothAdapter.STATE_OFF)
                    io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors()
                else
                    io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors(),
            ) {
                CupertinoText(text = getString(R.string.state_off))
            }
        }
    }

    @Composable
    private fun resultRow(
        label: String,
        onResultChanged: (Int) -> Unit,
        selectedResult: Int,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CupertinoText(text = label, style = CupertinoTheme.typography.body)
            Spacer(modifier = Modifier.width(16.dp))
            CupertinoButton(
                onClick = { onResultChanged(1) },
                size = CupertinoButtonSize.Small,
                colors = if (selectedResult == 1)
                    io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors()
                else
                    io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors(),
            ) {
                CupertinoText(text = getString(R.string.discovered))
            }
            Spacer(modifier = Modifier.width(8.dp))
            CupertinoButton(
                onClick = { onResultChanged(0) },
                size = CupertinoButtonSize.Small,
                colors = if (selectedResult == 0)
                    io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors()
                else
                    io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors(),
            ) {
                CupertinoText(text = getString(R.string.undiscovered))
            }
        }
    }

    @Composable
    private fun deviceAddressRow(
        label: String,
        value: String,
        onChange: (String) -> Unit,
        hint: String,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        ) {
            CupertinoText(text = label, style = CupertinoTheme.typography.body)
            Spacer(modifier = Modifier.height(8.dp))
            BasicTextField(
                value = value,
                onValueChange = onChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
        }
    }

    @SuppressLint("MissingPermission")
    private fun startBluetoothDiscovery(uiState: BluetoothUiState) {
        if (!SettingUtils.enableBluetooth) {
            XToastUtils.error(getString(R.string.enable_bluetooth_dialog))
            return
        }

        uiState.discoverySeconds = 12

        if (bluetoothAdapter.isDiscovering) {
            bluetoothAdapter.cancelDiscovery()
        }

        // 注册广播接收器
        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_FOUND)
            addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
        }
        requireActivity().registerReceiver(bluetoothReceiver, filter)

        uiState.discoveredDevices.clear()
        bluetoothAdapter.startDiscovery()
    }

    private fun checkSetting(
        action: String,
        state: Int,
        result: Int,
        deviceAddress: String,
        description: String,
    ): BluetoothSetting {
        val trimmedAddress = deviceAddress.trim()
        if (action != BluetoothAdapter.ACTION_STATE_CHANGED &&
            (trimmedAddress.isEmpty() || !BluetoothAdapter.checkBluetoothAddress(trimmedAddress))
        ) {
            throw Exception(getString(R.string.invalid_bluetooth_mac_address))
        }

        return BluetoothSetting(action, state, result, trimmedAddress)
    }

    override fun onDestroyView() {
        try {
            requireActivity().unregisterReceiver(bluetoothReceiver)
        } catch (e: Exception) {
            // 忽略未注册异常
        }
        super.onDestroyView()
    }

    private class BluetoothUiState {
        var description by mutableStateOf("")
        var action by mutableStateOf(BluetoothAdapter.ACTION_STATE_CHANGED)
        var state by mutableStateOf(BluetoothAdapter.STATE_ON)
        var result by mutableStateOf(1)
        var deviceAddress by mutableStateOf("")
        var discoverySeconds by mutableStateOf(0)
        val discoveredDevices by mutableStateOf(mutableListOf<BluetoothDevice>())
    }
}
