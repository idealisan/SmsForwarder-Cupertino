package cn.ppps.forwarder.fragment

import android.content.Intent
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cn.ppps.forwarder.R
import cn.ppps.forwarder.core.BaseFragment
import cn.ppps.forwarder.databinding.FragmentSettingsBinding
import cn.ppps.forwarder.utils.Log
import cn.ppps.forwarder.utils.SettingUtils
import cn.ppps.forwarder.utils.XToastUtils
import com.xuexiang.xpage.annotation.Page
import com.xuexiang.xui.widget.actionbar.TitleBar
import io.github.robinpcrd.cupertino.CupertinoButton
import io.github.robinpcrd.cupertino.CupertinoButtonSize
import io.github.robinpcrd.cupertino.CupertinoSwitch
import io.github.robinpcrd.cupertino.CupertinoSurface
import io.github.robinpcrd.cupertino.CupertinoText
import io.github.robinpcrd.cupertino.ExperimentalCupertinoApi
import io.github.robinpcrd.cupertino.theme.CupertinoTheme

@Page(name = "通用设置")
@Suppress("PrivatePropertyName", "DEPRECATION")
class SettingsFragment : BaseFragment<FragmentSettingsBinding?>() {

    private val TAG: String = SettingsFragment::class.java.simpleName

    // UI 状态
    private val uiState = SettingsUiState()

    override fun viewBindingInflate(
        inflater: LayoutInflater,
        container: ViewGroup,
    ): FragmentSettingsBinding {
        return FragmentSettingsBinding.inflate(inflater, container, false)
    }

    override fun initTitle(): TitleBar? {
        val titleBar = super.initTitle()!!.setImmersive(false).setTitle(R.string.menu_settings)
        return titleBar
    }

    override fun initViews() {
        // 恢复设置
        uiState.enableSms = SettingUtils.enableSms
        uiState.enablePhone = SettingUtils.enablePhone
        uiState.enableAppNotify = SettingUtils.enableAppNotify
        uiState.enableLocation = SettingUtils.enableLocation
        uiState.enableSmsCommand = SettingUtils.enableSmsCommand
        uiState.enableLoadAppList = SettingUtils.enableLoadAppList
        uiState.locationMinInterval = SettingUtils.locationMinInterval
        uiState.locationMinDistance = SettingUtils.locationMinDistance
        uiState.duplicateMessagesLimits = SettingUtils.duplicateMessagesLimits

        binding!!.composeSettings.setContent {
            SettingsContent(uiState)
        }
    }

    @OptIn(ExperimentalCupertinoApi::class)
    @Composable
    private fun SettingsContent(uiState: SettingsUiState) {
        var enableSms by remember { mutableStateOf(uiState.enableSms) }
        var enablePhone by remember { mutableStateOf(uiState.enablePhone) }
        var enableAppNotify by remember { mutableStateOf(uiState.enableAppNotify) }
        var enableLocation by remember { mutableStateOf(uiState.enableLocation) }
        var enableSmsCommand by remember { mutableStateOf(uiState.enableSmsCommand) }
        var enableLoadAppList by remember { mutableStateOf(uiState.enableLoadAppList) }
        var locationMinInterval by remember { mutableStateOf(uiState.locationMinInterval.toString()) }
        var locationMinDistance by remember { mutableStateOf(uiState.locationMinDistance.toString()) }
        var duplicateMessagesLimits by remember { mutableStateOf(uiState.duplicateMessagesLimits.toString()) }
        var smsCommandSafePhone by remember { mutableStateOf(uiState.smsCommandSafePhone) }

        // 同步 uiState 变化
        androidx.compose.runtime.LaunchedEffect(uiState) {
            enableSms = uiState.enableSms
            enablePhone = uiState.enablePhone
            enableAppNotify = uiState.enableAppNotify
            enableLocation = uiState.enableLocation
            enableSmsCommand = uiState.enableSmsCommand
            enableLoadAppList = uiState.enableLoadAppList
            locationMinInterval = uiState.locationMinInterval.toString()
            locationMinDistance = uiState.locationMinDistance.toString()
            duplicateMessagesLimits = uiState.duplicateMessagesLimits.toString()
            smsCommandSafePhone = uiState.smsCommandSafePhone
        }

        CupertinoTheme {
            CupertinoSurface(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // 标题
                    CupertinoText(
                        text = "通用设置",
                        style = CupertinoTheme.typography.body,
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    // 转发功能
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    ) {
                        CupertinoText(text = "转发功能", style = CupertinoTheme.typography.caption1, color = CupertinoTheme.colorScheme.secondaryLabel)
                        Spacer(modifier = Modifier.height(8.dp))
                        switchRow(label = "转发短信", checked = enableSms, onChange = { enableSms = it })
                        switchRow(label = "转发通话", checked = enablePhone, onChange = { enablePhone = it })
                        switchRow(label = "转发应用通知", checked = enableAppNotify, onChange = { enableAppNotify = it })
                    }
                    Spacer(modifier = Modifier.height(16.dp))

                    // 位置设置
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    ) {
                        CupertinoText(text = "位置设置", style = CupertinoTheme.typography.caption1, color = CupertinoTheme.colorScheme.secondaryLabel)
                        Spacer(modifier = Modifier.height(8.dp))
                        switchRow(label = "启用定位", checked = enableLocation, onChange = { enableLocation = it })
                        if (enableLocation) {
                            Spacer(modifier = Modifier.height(8.dp))
                            numberInputRow(label = "最小间隔(秒)", value = locationMinInterval, onChange = { locationMinInterval = it })
                            numberInputRow(label = "最小距离(米)", value = locationMinDistance, onChange = { locationMinDistance = it })
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))

                    // 短信命令
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    ) {
                        CupertinoText(text = "短信指令", style = CupertinoTheme.typography.caption1, color = CupertinoTheme.colorScheme.secondaryLabel)
                        Spacer(modifier = Modifier.height(8.dp))
                        switchRow(label = "接受短信指令", checked = enableSmsCommand, onChange = { enableSmsCommand = it })
                        if (enableSmsCommand) {
                            Spacer(modifier = Modifier.height(8.dp))
                            textInputRow(label = "安全手机号", value = smsCommandSafePhone, onChange = { smsCommandSafePhone = it }, hint = "输入手机号")
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))

                    // 应用列表
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    ) {
                        CupertinoText(text = "应用列表", style = CupertinoTheme.typography.caption1, color = CupertinoTheme.colorScheme.secondaryLabel)
                        Spacer(modifier = Modifier.height(8.dp))
                        switchRow(label = "加载应用列表", checked = enableLoadAppList, onChange = { enableLoadAppList = it })
                    }
                    Spacer(modifier = Modifier.height(16.dp))

                    // 重复消息限制
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    ) {
                        CupertinoText(text = "其他设置", style = CupertinoTheme.typography.caption1, color = CupertinoTheme.colorScheme.secondaryLabel)
                        Spacer(modifier = Modifier.height(8.dp))
                        numberInputRow(label = "重复消息限制", value = duplicateMessagesLimits, onChange = { duplicateMessagesLimits = it })
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // 应用按钮
                    CupertinoButton(
                        onClick = {
                            saveSettings(
                                enableSms, enablePhone, enableAppNotify, enableLocation,
                                enableSmsCommand, enableLoadAppList,
                                locationMinInterval, locationMinDistance, duplicateMessagesLimits, smsCommandSafePhone
                            )
                        },
                        size = CupertinoButtonSize.Small,
                        colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors(),
                    ) {
                        CupertinoText(text = "应用")
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    CupertinoButton(
                        onClick = {
                            popToBack()
                        },
                        size = CupertinoButtonSize.Small,
                        colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors(),
                    ) {
                        CupertinoText(text = "取消")
                    }
                }
            }
        }
    }

    @Composable
    private fun switchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CupertinoSwitch(
                checked = checked,
                onCheckedChange = onChange,
            )
            Spacer(modifier = Modifier.width(8.dp))
            CupertinoText(text = label, style = CupertinoTheme.typography.body)
        }
    }

    @Composable
    private fun numberInputRow(label: String, value: String, onChange: (String) -> Unit) {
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

    @Composable
    private fun textInputRow(label: String, value: String, onChange: (String) -> Unit, hint: String) {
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
            CupertinoText(
                text = hint,
                style = CupertinoTheme.typography.caption1,
                color = CupertinoTheme.colorScheme.secondaryLabel,
            )
        }
    }

    private fun saveSettings(
        enableSms: Boolean,
        enablePhone: Boolean,
        enableAppNotify: Boolean,
        enableLocation: Boolean,
        enableSmsCommand: Boolean,
        enableLoadAppList: Boolean,
        locationMinInterval: String,
        locationMinDistance: String,
        duplicateMessagesLimits: String,
        smsCommandSafePhone: String,
    ) {
        try {
            SettingUtils.enableSms = enableSms
            SettingUtils.enablePhone = enablePhone
            SettingUtils.enableAppNotify = enableAppNotify
            SettingUtils.enableLocation = enableLocation
            SettingUtils.enableSmsCommand = enableSmsCommand
            SettingUtils.enableLoadAppList = enableLoadAppList
            SettingUtils.locationMinInterval = locationMinInterval.toLong()
            SettingUtils.locationMinDistance = locationMinDistance.toInt()
            SettingUtils.duplicateMessagesLimits = duplicateMessagesLimits.toInt()
            SettingUtils.smsCommandSafePhone = smsCommandSafePhone

            XToastUtils.success("设置已保存")
            popToBack()
        } catch (e: Exception) {
            XToastUtils.error(e.message.toString(), 30000)
        }
    }

    private class SettingsUiState {
        var enableSms by mutableStateOf(false)
        var enablePhone by mutableStateOf(false)
        var enableAppNotify by mutableStateOf(false)
        var enableLocation by mutableStateOf(false)
        var enableSmsCommand by mutableStateOf(false)
        var enableLoadAppList by mutableStateOf(false)
        var locationMinInterval by mutableStateOf(10000L)
        var locationMinDistance by mutableStateOf(0)
        var duplicateMessagesLimits by mutableStateOf(5)
        var smsCommandSafePhone by mutableStateOf("")
    }
}
