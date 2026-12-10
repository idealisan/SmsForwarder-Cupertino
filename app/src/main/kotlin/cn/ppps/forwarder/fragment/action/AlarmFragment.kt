package cn.ppps.forwarder.fragment.action

import android.Manifest
import android.content.Intent
import android.os.Bundle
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
import cn.ppps.forwarder.databinding.FragmentTasksActionAlarmBinding
import cn.ppps.forwarder.entity.TaskSetting
import cn.ppps.forwarder.entity.action.AlarmSetting
import cn.ppps.forwarder.entity.MsgInfo
import cn.ppps.forwarder.utils.KEY_BACK_DATA_ACTION
import cn.ppps.forwarder.utils.KEY_BACK_DESCRIPTION_ACTION
import cn.ppps.forwarder.utils.KEY_EVENT_DATA_ACTION
import cn.ppps.forwarder.utils.Log
import cn.ppps.forwarder.utils.TASK_ACTION_ALARM
import cn.ppps.forwarder.utils.TaskWorker
import cn.ppps.forwarder.utils.XToastUtils
import com.google.gson.Gson
import com.jeremyliao.liveeventbus.LiveEventBus
import com.xuexiang.xpage.annotation.Page
import com.xuexiang.xrouter.annotation.AutoWired
import com.xuexiang.xrouter.launcher.XRouter
import com.xuexiang.xui.widget.actionbar.TitleBar
import io.github.robinpcrd.cupertino.CupertinoButton
import io.github.robinpcrd.cupertino.CupertinoButtonSize
import io.github.robinpcrd.cupertino.CupertinoSwitch
import io.github.robinpcrd.cupertino.CupertinoSurface
import io.github.robinpcrd.cupertino.CupertinoText
import io.github.robinpcrd.cupertino.ExperimentalCupertinoApi
import io.github.robinpcrd.cupertino.theme.CupertinoTheme
import androidx.work.Data
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import java.util.Date

@Page(name = "Alarm")
@Suppress("PrivatePropertyName", "DEPRECATION")
class AlarmFragment : BaseFragment<FragmentTasksActionAlarmBinding?>() {

    private val TAG: String = AlarmFragment::class.java.simpleName

    @JvmField
    @AutoWired(name = KEY_EVENT_DATA_ACTION)
    var eventData: String? = null

    // UI 状态
    private val uiState = AlarmUiState()

    override fun initArgs() {
        XRouter.getInstance().inject(this)
    }

    override fun viewBindingInflate(
        inflater: LayoutInflater,
        container: ViewGroup,
    ): FragmentTasksActionAlarmBinding {
        return FragmentTasksActionAlarmBinding.inflate(inflater, container, false)
    }

    override fun initTitle(): TitleBar? {
        val titleBar = super.initTitle()!!.setImmersive(false).setTitle(R.string.task_alarm)
        return titleBar
    }

    override fun initViews() {
        // 恢复设置
        if (eventData != null) {
            val settingVo = Gson().fromJson(eventData, AlarmSetting::class.java)
            Log.d(TAG, "initViews settingVo:$settingVo")
            uiState.action = settingVo.action
            uiState.volume = settingVo.volume
            uiState.playTimes = settingVo.playTimes
            uiState.music = settingVo.music
            uiState.repeatTimes = settingVo.repeatTimes
            uiState.vibrate = settingVo.vibrate
            uiState.flashTimes = settingVo.flashTimes
            uiState.flash = settingVo.flash
            uiState.enableMusic = settingVo.playTimes >= 0
            uiState.enableVibrate = settingVo.repeatTimes >= 0
            uiState.enableFlash = settingVo.flashTimes >= 0
        } else {
            uiState.action = "stop"
            uiState.enableMusic = false
            uiState.enableVibrate = false
            uiState.enableFlash = false
        }

        binding!!.composeAlarm.setContent {
            AlarmContent(uiState)
        }
    }

    @OptIn(ExperimentalCupertinoApi::class)
    @Composable
    private fun AlarmContent(uiState: AlarmUiState) {
        var action by remember { mutableStateOf(uiState.action) }
        var enableMusic by remember { mutableStateOf(uiState.enableMusic) }
        var volume by remember { mutableStateOf(uiState.volume) }
        var playTimes by remember { mutableStateOf(uiState.playTimes) }
        var music by remember { mutableStateOf(uiState.music) }
        var enableVibrate by remember { mutableStateOf(uiState.enableVibrate) }
        var repeatTimes by remember { mutableStateOf(uiState.repeatTimes) }
        var vibrate by remember { mutableStateOf(uiState.vibrate) }
        var enableFlash by remember { mutableStateOf(uiState.enableFlash) }
        var flashTimes by remember { mutableStateOf(uiState.flashTimes) }
        var flash by remember { mutableStateOf(uiState.flash) }

        // 同步 uiState 变化
        androidx.compose.runtime.LaunchedEffect(uiState) {
            action = uiState.action
            enableMusic = uiState.enableMusic
            volume = uiState.volume
            playTimes = uiState.playTimes
            music = uiState.music
            enableVibrate = uiState.enableVibrate
            repeatTimes = uiState.repeatTimes
            vibrate = uiState.vibrate
            enableFlash = uiState.enableFlash
            flashTimes = uiState.flashTimes
            flash = uiState.flash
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
                        text = getString(R.string.task_alarm),
                        style = CupertinoTheme.typography.body,
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    // 告警动作选择
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    ) {
                        CupertinoText(text = "告警动作", style = CupertinoTheme.typography.caption1, color = CupertinoTheme.colorScheme.secondaryLabel)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CupertinoButton(
                                onClick = { action = "start" },
                                size = CupertinoButtonSize.Small,
                                colors = if (action == "start")
                                    io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors()
                                else
                                    io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors(),
                            ) {
                                CupertinoText(text = getString(R.string.start_alarm))
                            }
                            CupertinoButton(
                                onClick = { action = "stop" },
                                size = CupertinoButtonSize.Small,
                                colors = if (action == "stop")
                                    io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors()
                                else
                                    io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors(),
                            ) {
                                CupertinoText(text = getString(R.string.stop_alarm))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 音乐设置（仅 start 模式）
                    if (action == "start") {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        ) {
                            CupertinoSwitch(
                                checked = enableMusic,
                                onCheckedChange = { enableMusic = it },
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            CupertinoText(text = "启用音乐", style = CupertinoTheme.typography.body)
                        }
                        Spacer(modifier = Modifier.height(8.dp))

                        if (enableMusic) {
                            // 音量
                            numberInputRow(
                                label = getString(R.string.alarm_volume),
                                value = volume.toString(),
                                onChange = { volume = it.toIntOrNull() ?: 0 },
                                hint = "0-100",
                            )
                            // 播放次数
                            numberInputRow(
                                label = getString(R.string.alarm_play_times),
                                value = playTimes.toString(),
                                onChange = { playTimes = it.toIntOrNull() ?: 1 },
                                hint = "0=无限",
                            )
                            // 音乐路径
                            textInputRow(
                                label = getString(R.string.alarm_music),
                                value = music,
                                onChange = { music = it },
                                hint = "音乐文件路径",
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 震动设置（仅 start 模式）
                    if (action == "start") {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        ) {
                            CupertinoSwitch(
                                checked = enableVibrate,
                                onCheckedChange = { enableVibrate = it },
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            CupertinoText(text = "启用震动", style = CupertinoTheme.typography.body)
                        }
                        Spacer(modifier = Modifier.height(8.dp))

                        if (enableVibrate) {
                            numberInputRow(
                                label = getString(R.string.alarm_repeat_times),
                                value = repeatTimes.toString(),
                                onChange = { repeatTimes = it.toIntOrNull() ?: 5 },
                                hint = "0=无限",
                            )
                            textInputRow(
                                label = getString(R.string.alarm_vibration_effect),
                                value = vibrate,
                                onChange = { vibrate = it },
                                hint = "=强振动,-弱震动,_不振动",
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 闪光灯设置（仅 start 模式）
                    if (action == "start") {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        ) {
                            CupertinoSwitch(
                                checked = enableFlash,
                                onCheckedChange = { enableFlash = it },
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            CupertinoText(text = "启用闪光灯", style = CupertinoTheme.typography.body)
                        }
                        Spacer(modifier = Modifier.height(8.dp))

                        if (enableFlash) {
                            numberInputRow(
                                label = getString(R.string.alarm_flash_effect), // 复用字符串，实际为闪烁次数
                                value = flashTimes.toString(),
                                onChange = { flashTimes = it.toIntOrNull() ?: 5 },
                                hint = "0=无限",
                            )
                            textInputRow(
                                label = getString(R.string.alarm_flash_effect),
                                value = flash,
                                onChange = { flash = it },
                                hint = "X亮灯,O灭灯",
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // 测试按钮
                    CupertinoButton(
                        onClick = {
                            testAlarm()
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
                                saveAlarm()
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
    private fun numberInputRow(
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
            CupertinoText(
                text = hint,
                style = CupertinoTheme.typography.caption1,
                color = CupertinoTheme.colorScheme.secondaryLabel,
            )
        }
    }

    @Composable
    private fun textInputRow(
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
            CupertinoText(
                text = hint,
                style = CupertinoTheme.typography.caption1,
                color = CupertinoTheme.colorScheme.secondaryLabel,
            )
        }
    }

    private fun testAlarm() {
        val permissions = arrayListOf<String>()
        permissions.add(Manifest.permission.WRITE_SETTINGS)
        if (uiState.enableFlash) {
            permissions.add(Manifest.permission.CAMERA)
        }

        // 简化：直接检查设置并执行测试，不弹权限对话框
        try {
            val settingVo = checkSetting()
            if (settingVo.playTimes < 0 && settingVo.repeatTimes < 0 && settingVo.flashTimes < 0) {
                XToastUtils.error(getString(R.string.alarm_settings_error))
                return
            }
            val taskAction = TaskSetting(TASK_ACTION_ALARM, getString(R.string.task_alarm), settingVo.description, Gson().toJson(settingVo), 0)
            val taskActionsJson = Gson().toJson(arrayListOf(taskAction))
            val msgInfo = MsgInfo("task", getString(R.string.task_alarm), settingVo.description, Date(), getString(R.string.task_alarm))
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
            Log.e(TAG, "onClick error: ${e.message}")
            XToastUtils.error(e.message.toString(), 30000)
        }
    }

    private fun saveAlarm() {
        try {
            val settingVo = checkSetting()
            if (settingVo.playTimes < 0 && settingVo.repeatTimes < 0 && settingVo.flashTimes < 0) {
                XToastUtils.error(getString(R.string.alarm_settings_error))
                return
            }
            val intent = Intent()
            intent.putExtra(KEY_BACK_DESCRIPTION_ACTION, settingVo.description)
            intent.putExtra(KEY_BACK_DATA_ACTION, Gson().toJson(settingVo))
            setFragmentResult(TASK_ACTION_ALARM, intent)
            popToBack()
        } catch (e: Exception) {
            XToastUtils.error(e.message.toString(), 30000)
        }
    }

    private fun checkSetting(): AlarmSetting {
        val enableMusic = uiState.enableMusic
        val enableVibrate = uiState.enableVibrate
        val enableFlash = uiState.enableFlash

        var playTimes = uiState.playTimes
        var repeatTimes = uiState.repeatTimes
        var flashTimes = uiState.flashTimes

        val description = StringBuilder()
        val action = uiState.action
        if (action == "start") {
            description.append(getString(R.string.start_alarm))
            if (enableMusic) {
                description.append(", ").append(getString(R.string.alarm_volume)).append(":").append(uiState.volume).append("%")
                description.append(", ").append(getString(R.string.alarm_play_times)).append(":").append(playTimes)
                if (uiState.music.isNotEmpty()) {
                    description.append(", ").append(getString(R.string.alarm_music)).append(":").append(uiState.music)
                }
            } else {
                playTimes = -1
            }
            if (enableVibrate) {
                description.append(", ").append(getString(R.string.alarm_vibration_effect)).append(":").append(uiState.vibrate)
                description.append(", ").append(getString(R.string.alarm_repeat_times)).append(":").append(repeatTimes)
            } else {
                repeatTimes = -1
            }
            if (enableFlash) {
                var flashEffect = uiState.flash.uppercase()
                flashEffect = flashEffect.replace("1", "X").replace("0", "O")
                description.append(", ").append(getString(R.string.alarm_flash_effect)).append(":").append(flashEffect)
                description.append(", ").append(getString(R.string.alarm_repeat_times)).append(":").append(flashTimes)
            } else {
                flashTimes = -1
            }
        } else {
            description.append(getString(R.string.stop_alarm))
        }

        return AlarmSetting(
            description = description.toString(),
            action = action,
            volume = uiState.volume,
            playTimes = playTimes,
            music = uiState.music,
            repeatTimes = repeatTimes,
            vibrate = uiState.vibrate,
            flashTimes = flashTimes,
            flash = uiState.flash,
        )
    }

    private class AlarmUiState {
        var action by mutableStateOf("stop")
        var enableMusic by mutableStateOf(false)
        var volume by mutableStateOf(80)
        var playTimes by mutableStateOf(1)
        var music by mutableStateOf("")
        var enableVibrate by mutableStateOf(false)
        var repeatTimes by mutableStateOf(5)
        var vibrate by mutableStateOf("---___===___")
        var enableFlash by mutableStateOf(false)
        var flashTimes by mutableStateOf(5)
        var flash by mutableStateOf("XXOOXXOO")
    }
}
