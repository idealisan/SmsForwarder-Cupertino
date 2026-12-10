package cn.ppps.forwarder.fragment.action

import android.content.Intent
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
import cn.ppps.forwarder.databinding.FragmentTasksActionSettingsBinding
import cn.ppps.forwarder.entity.TaskSetting
import cn.ppps.forwarder.entity.action.SettingsSetting
import cn.ppps.forwarder.entity.MsgInfo
import cn.ppps.forwarder.utils.KEY_BACK_DATA_ACTION
import cn.ppps.forwarder.utils.KEY_BACK_DESCRIPTION_ACTION
import cn.ppps.forwarder.utils.KEY_EVENT_DATA_ACTION
import cn.ppps.forwarder.utils.Log
import cn.ppps.forwarder.utils.TASK_ACTION_SETTINGS
import cn.ppps.forwarder.utils.TaskWorker
import cn.ppps.forwarder.utils.XToastUtils
import com.google.gson.Gson
import com.xuexiang.xpage.annotation.Page
import com.xuexiang.xrouter.annotation.AutoWired
import com.xuexiang.xrouter.launcher.XRouter
import com.xuexiang.xui.widget.actionbar.TitleBar
import androidx.work.Data
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import io.github.robinpcrd.cupertino.CupertinoButton
import io.github.robinpcrd.cupertino.CupertinoButtonSize
import io.github.robinpcrd.cupertino.CupertinoSwitch
import io.github.robinpcrd.cupertino.CupertinoSurface
import io.github.robinpcrd.cupertino.CupertinoText
import io.github.robinpcrd.cupertino.ExperimentalCupertinoApi
import io.github.robinpcrd.cupertino.theme.CupertinoTheme
import java.util.Date

@Page(name = "Settings")
@Suppress("PrivatePropertyName", "DEPRECATION")
class SettingsFragment : BaseFragment<FragmentTasksActionSettingsBinding?>() {

    private val TAG: String = SettingsFragment::class.java.simpleName

    @JvmField
    @AutoWired(name = KEY_EVENT_DATA_ACTION)
    var eventData: String? = null

    // UI 状态
    private val uiState = SettingsUiState()

    override fun initArgs() {
        XRouter.getInstance().inject(this)
    }

    override fun viewBindingInflate(
        inflater: LayoutInflater,
        container: ViewGroup,
    ): FragmentTasksActionSettingsBinding {
        return FragmentTasksActionSettingsBinding.inflate(inflater, container, false)
    }

    override fun initTitle(): TitleBar? {
        val titleBar = super.initTitle()!!.setImmersive(false).setTitle(R.string.task_settings)
        return titleBar
    }

    override fun initViews() {
        // 恢复设置
        if (eventData != null) {
            val settingVo = Gson().fromJson(eventData, SettingsSetting::class.java)
            Log.d(TAG, "initViews settingVo:$settingVo")
            uiState.enableSms = settingVo.enableSms
            uiState.enablePhone = settingVo.enablePhone
            uiState.enableCallType1 = settingVo.enableCallType1
            uiState.enableCallType2 = settingVo.enableCallType2
            uiState.enableCallType3 = settingVo.enableCallType3
            uiState.enableCallType4 = settingVo.enableCallType4
            uiState.enableCallType5 = settingVo.enableCallType5
            uiState.enableCallType6 = settingVo.enableCallType6
            uiState.enableAppNotify = settingVo.enableAppNotify
            uiState.enableCancelAppNotify = settingVo.enableCancelAppNotify
            uiState.enableNotUserPresent = settingVo.enableNotUserPresent
            uiState.enableLocation = settingVo.enableLocation
            uiState.locationAccuracy = settingVo.locationAccuracy
            uiState.locationPowerRequirement = settingVo.locationPowerRequirement
            uiState.locationMinInterval = settingVo.locationMinInterval
            uiState.locationMinDistance = settingVo.locationMinDistance
            uiState.enableSmsCommand = settingVo.enableSmsCommand
            uiState.smsCommandSafePhone = settingVo.smsCommandSafePhone
            uiState.enableLoadAppList = settingVo.enableLoadAppList
            uiState.enableLoadUserAppList = settingVo.enableLoadUserAppList
            uiState.enableLoadSystemAppList = settingVo.enableLoadSystemAppList
            uiState.cancelExtraAppNotify = settingVo.cancelExtraAppNotify
            uiState.duplicateMessagesLimits = settingVo.duplicateMessagesLimits
        }

        binding!!.composeActionSettings.setContent {
            SettingsContent(uiState)
        }
    }

    @OptIn(ExperimentalCupertinoApi::class)
    @Composable
    private fun SettingsContent(uiState: SettingsUiState) {
        // 同步 uiState 到局部状态
        var enableSms by remember { mutableStateOf(uiState.enableSms) }
        var enablePhone by remember { mutableStateOf(uiState.enablePhone) }
        var enableCallType1 by remember { mutableStateOf(uiState.enableCallType1) }
        var enableCallType2 by remember { mutableStateOf(uiState.enableCallType2) }
        var enableCallType3 by remember { mutableStateOf(uiState.enableCallType3) }
        var enableCallType4 by remember { mutableStateOf(uiState.enableCallType4) }
        var enableCallType5 by remember { mutableStateOf(uiState.enableCallType5) }
        var enableCallType6 by remember { mutableStateOf(uiState.enableCallType6) }
        var enableAppNotify by remember { mutableStateOf(uiState.enableAppNotify) }
        var enableCancelAppNotify by remember { mutableStateOf(uiState.enableCancelAppNotify) }
        var enableNotUserPresent by remember { mutableStateOf(uiState.enableNotUserPresent) }
        var enableLocation by remember { mutableStateOf(uiState.enableLocation) }
        var locationAccuracy by remember { mutableStateOf(uiState.locationAccuracy) }
        var locationPowerRequirement by remember { mutableStateOf(uiState.locationPowerRequirement) }
        var locationMinInterval by remember { mutableStateOf(uiState.locationMinInterval.toString()) }
        var locationMinDistance by remember { mutableStateOf(uiState.locationMinDistance.toString()) }
        var enableSmsCommand by remember { mutableStateOf(uiState.enableSmsCommand) }
        var smsCommandSafePhone by remember { mutableStateOf(uiState.smsCommandSafePhone) }
        var enableLoadAppList by remember { mutableStateOf(uiState.enableLoadAppList) }
        var enableLoadUserAppList by remember { mutableStateOf(uiState.enableLoadUserAppList) }
        var enableLoadSystemAppList by remember { mutableStateOf(uiState.enableLoadSystemAppList) }
        var cancelExtraAppNotify by remember { mutableStateOf(uiState.cancelExtraAppNotify) }
        var duplicateMessagesLimits by remember { mutableStateOf(uiState.duplicateMessagesLimits.toString()) }

        // 同步 uiState 变化
        androidx.compose.runtime.LaunchedEffect(uiState) {
            enableSms = uiState.enableSms
            enablePhone = uiState.enablePhone
            enableCallType1 = uiState.enableCallType1
            enableCallType2 = uiState.enableCallType2
            enableCallType3 = uiState.enableCallType3
            enableCallType4 = uiState.enableCallType4
            enableCallType5 = uiState.enableCallType5
            enableCallType6 = uiState.enableCallType6
            enableAppNotify = uiState.enableAppNotify
            enableCancelAppNotify = uiState.enableCancelAppNotify
            enableNotUserPresent = uiState.enableNotUserPresent
            enableLocation = uiState.enableLocation
            locationAccuracy = uiState.locationAccuracy
            locationPowerRequirement = uiState.locationPowerRequirement
            locationMinInterval = uiState.locationMinInterval.toString()
            locationMinDistance = uiState.locationMinDistance.toString()
            enableSmsCommand = uiState.enableSmsCommand
            smsCommandSafePhone = uiState.smsCommandSafePhone
            enableLoadAppList = uiState.enableLoadAppList
            enableLoadUserAppList = uiState.enableLoadUserAppList
            enableLoadSystemAppList = uiState.enableLoadSystemAppList
            cancelExtraAppNotify = uiState.cancelExtraAppNotify
            duplicateMessagesLimits = uiState.duplicateMessagesLimits.toString()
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
                        text = getString(R.string.task_settings),
                        style = CupertinoTheme.typography.body,
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    // SMS 转发
                    switchRow(label = "转发短信", checked = enableSms, onChange = { enableSms = it })
                    // 电话转发
                    switchRow(label = "转发通话", checked = enablePhone, onChange = { enablePhone = it })
                    Spacer(modifier = Modifier.height(8.dp))
                    // 通话类型
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    ) {
                        CupertinoText(text = "通话类型", style = CupertinoTheme.typography.caption1, color = CupertinoTheme.colorScheme.secondaryLabel)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            switchRowCompact(label = "来电挂机", checked = enableCallType1, onChange = { enableCallType1 = it })
                            switchRowCompact(label = "去电挂机", checked = enableCallType2, onChange = { enableCallType2 = it })
                            switchRowCompact(label = "未接来电", checked = enableCallType3, onChange = { enableCallType3 = it })
                            switchRowCompact(label = "来电提醒", checked = enableCallType4, onChange = { enableCallType4 = it })
                            switchRowCompact(label = "来电接通", checked = enableCallType5, onChange = { enableCallType5 = it })
                            switchRowCompact(label = "去电拨出", checked = enableCallType6, onChange = { enableCallType6 = it })
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))

                    // 应用通知
                    switchRow(label = "转发应用通知", checked = enableAppNotify, onChange = { enableAppNotify = it })
                    if (enableAppNotify) {
                        switchRow(label = "自动消除通知", checked = enableCancelAppNotify, onChange = { enableCancelAppNotify = it })
                        switchRow(label = "仅锁屏状态", checked = enableNotUserPresent, onChange = { enableNotUserPresent = it })
                    }
                    Spacer(modifier = Modifier.height(16.dp))

                    // 位置设置
                    switchRow(label = "启用定位", checked = enableLocation, onChange = { enableLocation = it })
                    if (enableLocation) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        ) {
                            CupertinoText(text = "位置精度", style = CupertinoTheme.typography.caption1, color = CupertinoTheme.colorScheme.secondaryLabel)
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                accuracyRow(label = "高精度", value = 1, selected = locationAccuracy == 1, onChange = { locationAccuracy = it })
                                accuracyRow(label = "粗糙", value = 2, selected = locationAccuracy == 2, onChange = { locationAccuracy = it })
                                accuracyRow(label = "无要求", value = 3, selected = locationAccuracy == 3, onChange = { locationAccuracy = it })
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                powerRow(label = "高耗电", value = 1, selected = locationPowerRequirement == 1, onChange = { locationPowerRequirement = it })
                                powerRow(label = "中耗电", value = 2, selected = locationPowerRequirement == 2, onChange = { locationPowerRequirement = it })
                                powerRow(label = "低耗电", value = 3, selected = locationPowerRequirement == 3, onChange = { locationPowerRequirement = it })
                                powerRow(label = "无要求", value = 4, selected = locationPowerRequirement == 4, onChange = { locationPowerRequirement = it })
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            numberInputRow(label = "最小间隔(秒)", value = locationMinInterval, onChange = { locationMinInterval = it })
                            numberInputRow(label = "最小距离(米)", value = locationMinDistance, onChange = { locationMinDistance = it })
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))

                    // 短信命令
                    switchRow(label = "接受短信指令", checked = enableSmsCommand, onChange = { enableSmsCommand = it })
                    if (enableSmsCommand) {
                        Spacer(modifier = Modifier.height(8.dp))
                        textInputRow(label = "安全手机号", value = smsCommandSafePhone, onChange = { smsCommandSafePhone = it }, hint = "输入手机号")
                    }
                    Spacer(modifier = Modifier.height(16.dp))

                    // 应用列表
                    switchRow(label = "加载应用列表", checked = enableLoadAppList, onChange = { enableLoadAppList = it })
                    if (enableLoadAppList) {
                        Spacer(modifier = Modifier.height(8.dp))
                        switchRow(label = "加载用户应用", checked = enableLoadUserAppList, onChange = { enableLoadUserAppList = it })
                        switchRow(label = "加载系统应用", checked = enableLoadSystemAppList, onChange = { enableLoadSystemAppList = it })
                        Spacer(modifier = Modifier.height(8.dp))
                        textInputRow(label = "额外应用通知", value = cancelExtraAppNotify, onChange = { cancelExtraAppNotify = it }, hint = "包名，逗号分隔")
                    }
                    Spacer(modifier = Modifier.height(16.dp))

                    // 重复消息限制
                    numberInputRow(label = "重复消息限制", value = duplicateMessagesLimits, onChange = { duplicateMessagesLimits = it })

                    Spacer(modifier = Modifier.height(24.dp))

                    // 测试按钮
                    CupertinoButton(
                        onClick = {
                            testSettings()
                        },
                        size = CupertinoButtonSize.Small,
                        colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors(),
                    ) {
                        CupertinoText(text = getString(R.string.test))
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // 底部按钮
                    Row(
                        modifier = Modifier.fillMaxWidth(),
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
                                saveSettings()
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
    private fun switchRowCompact(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CupertinoSwitch(
                checked = checked,
                onCheckedChange = onChange,
            )
            Spacer(modifier = Modifier.height(4.dp))
            CupertinoText(text = label, style = CupertinoTheme.typography.caption1)
        }
    }

    @Composable
    private fun accuracyRow(label: String, value: Int, selected: Boolean, onChange: (Int) -> Unit) {
        CupertinoButton(
            onClick = { onChange(value) },
            size = CupertinoButtonSize.Small,
            colors = if (selected)
                io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors()
            else
                io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors(),
        ) {
            CupertinoText(text = label)
        }
    }

    @Composable
    private fun powerRow(label: String, value: Int, selected: Boolean, onChange: (Int) -> Unit) {
        CupertinoButton(
            onClick = { onChange(value) },
            size = CupertinoButtonSize.Small,
            colors = if (selected)
                io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors()
            else
                io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors(),
        ) {
            CupertinoText(text = label)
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

    private fun testSettings() {
        try {
            val settingVo = checkSetting()
            val taskAction = TaskSetting(TASK_ACTION_SETTINGS, getString(R.string.task_settings), settingVo.description, Gson().toJson(settingVo), 0)
            val taskActionsJson = Gson().toJson(arrayListOf(taskAction))
            val msgInfo = MsgInfo("task", getString(R.string.task_settings), settingVo.description, Date(), getString(R.string.task_settings))
            val actionData = Data.Builder()
                .putLong(TaskWorker.TASK_ID, 0)
                .putString(TaskWorker.TASK_ACTIONS, taskActionsJson)
                .putString(TaskWorker.MSG_INFO, Gson().toJson(msgInfo))
                .build()
            val actionRequest = OneTimeWorkRequestBuilder<androidx.work.Worker>()
                .setInputData(actionData)
                .build()
            WorkManager.getInstance(requireContext()).enqueue(actionRequest)
            XToastUtils.success(getString(R.string.test))
        } catch (e: Exception) {
            e.printStackTrace()
            Log.e(TAG, "testSettings error: ${e.message}")
            XToastUtils.error(e.message.toString(), 30000)
        }
    }

    private fun saveSettings() {
        try {
            val settingVo = checkSetting()
            val intent = Intent()
            intent.putExtra(KEY_BACK_DESCRIPTION_ACTION, settingVo.description)
            intent.putExtra(KEY_BACK_DATA_ACTION, Gson().toJson(settingVo))
            setFragmentResult(TASK_ACTION_SETTINGS, intent)
            popToBack()
        } catch (e: Exception) {
            XToastUtils.error(e.message.toString(), 30000)
        }
    }

    private fun checkSetting(): SettingsSetting {
        val description = StringBuilder("设置")
        if (uiState.enableSms) description.append(", 短信")
        if (uiState.enablePhone) description.append(", 电话")
        if (uiState.enableLocation) description.append(", 定位")
        if (uiState.enableAppNotify) description.append(", 应用通知")

        return SettingsSetting(
            description = description.toString(),
            enableSms = uiState.enableSms,
            enablePhone = uiState.enablePhone,
            enableCallType1 = uiState.enableCallType1,
            enableCallType2 = uiState.enableCallType2,
            enableCallType3 = uiState.enableCallType3,
            enableCallType4 = uiState.enableCallType4,
            enableCallType5 = uiState.enableCallType5,
            enableCallType6 = uiState.enableCallType6,
            enableAppNotify = uiState.enableAppNotify,
            enableCancelAppNotify = uiState.enableCancelAppNotify,
            enableNotUserPresent = uiState.enableNotUserPresent,
            enableLocation = uiState.enableLocation,
            locationAccuracy = uiState.locationAccuracy,
            locationPowerRequirement = uiState.locationPowerRequirement,
            locationMinInterval = uiState.locationMinInterval.toLong(),
            locationMinDistance = uiState.locationMinDistance.toInt(),
            enableSmsCommand = uiState.enableSmsCommand,
            smsCommandSafePhone = uiState.smsCommandSafePhone,
            enableLoadAppList = uiState.enableLoadAppList,
            enableLoadUserAppList = uiState.enableLoadUserAppList,
            enableLoadSystemAppList = uiState.enableLoadSystemAppList,
            cancelExtraAppNotify = uiState.cancelExtraAppNotify,
            duplicateMessagesLimits = uiState.duplicateMessagesLimits.toInt(),
        )
    }

    private class SettingsUiState {
        var enableSms by mutableStateOf(false)
        var enablePhone by mutableStateOf(false)
        var enableCallType1 by mutableStateOf(false)
        var enableCallType2 by mutableStateOf(false)
        var enableCallType3 by mutableStateOf(false)
        var enableCallType4 by mutableStateOf(false)
        var enableCallType5 by mutableStateOf(false)
        var enableCallType6 by mutableStateOf(false)
        var enableAppNotify by mutableStateOf(false)
        var enableCancelAppNotify by mutableStateOf(false)
        var enableNotUserPresent by mutableStateOf(false)
        var enableLocation by mutableStateOf(false)
        var locationAccuracy by mutableStateOf(1)
        var locationPowerRequirement by mutableStateOf(3)
        var locationMinInterval by mutableStateOf(10000L)
        var locationMinDistance by mutableStateOf(0)
        var enableSmsCommand by mutableStateOf(false)
        var smsCommandSafePhone by mutableStateOf("")
        var enableLoadAppList by mutableStateOf(false)
        var enableLoadUserAppList by mutableStateOf(false)
        var enableLoadSystemAppList by mutableStateOf(false)
        var cancelExtraAppNotify by mutableStateOf("")
        var duplicateMessagesLimits by mutableStateOf(5)
    }
}
