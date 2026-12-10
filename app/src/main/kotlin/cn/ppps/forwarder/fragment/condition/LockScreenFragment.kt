package cn.ppps.forwarder.fragment.condition

import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Slider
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
import cn.ppps.forwarder.databinding.FragmentTasksConditionLockScreenBinding
import cn.ppps.forwarder.entity.condition.LockScreenSetting
import cn.ppps.forwarder.utils.KEY_BACK_DATA_CONDITION
import cn.ppps.forwarder.utils.KEY_BACK_DESCRIPTION_CONDITION
import cn.ppps.forwarder.utils.KEY_EVENT_DATA_CONDITION
import cn.ppps.forwarder.utils.Log
import cn.ppps.forwarder.utils.TASK_CONDITION_LOCK_SCREEN
import cn.ppps.forwarder.utils.XToastUtils
import com.google.gson.Gson
import com.xuexiang.xpage.annotation.Page
import com.xuexiang.xrouter.annotation.AutoWired
import com.xuexiang.xrouter.launcher.XRouter
import com.xuexiang.xui.widget.actionbar.TitleBar
import io.github.robinpcrd.cupertino.CupertinoButton
import io.github.robinpcrd.cupertino.CupertinoButtonSize
import io.github.robinpcrd.cupertino.CupertinoSurface
import io.github.robinpcrd.cupertino.CupertinoSwitch
import io.github.robinpcrd.cupertino.CupertinoText
import io.github.robinpcrd.cupertino.ExperimentalCupertinoApi
import io.github.robinpcrd.cupertino.theme.CupertinoTheme

@Page(name = "LockScreen")
class LockScreenFragment : BaseFragment<FragmentTasksConditionLockScreenBinding?>() {

    private val TAG: String = LockScreenFragment::class.java.simpleName

    @JvmField
    @AutoWired(name = KEY_EVENT_DATA_CONDITION)
    var eventData: String? = null

    override fun initArgs() {
        XRouter.getInstance().inject(this)
    }

    override fun viewBindingInflate(
        inflater: LayoutInflater,
        container: ViewGroup,
    ): FragmentTasksConditionLockScreenBinding {
        return FragmentTasksConditionLockScreenBinding.inflate(inflater, container, false)
    }

    override fun initTitle(): TitleBar? {
        val titleBar = super.initTitle()!!.setImmersive(false)
        titleBar.setTitle(R.string.task_lock_screen)
        return titleBar
    }

    override fun initViews() {
        binding!!.composeLockScreen.setContent {
            LockScreenContent()
        }
    }

    @OptIn(ExperimentalCupertinoApi::class)
    @Composable
    private fun LockScreenContent() {
        // action: Intent.ACTION_SCREEN_OFF / ACTION_SCREEN_ON / ACTION_USER_PRESENT / ACTION_SCREEN_OFF + "_LOCKED"
        var action by remember { mutableStateOf(Intent.ACTION_SCREEN_OFF) }
        var timeAfterScreenOff by remember { mutableStateOf(5) }
        var timeAfterScreenOn by remember { mutableStateOf(5) }
        var timeAfterScreenLocked by remember { mutableStateOf(5) }
        var timeAfterScreenUnlocked by remember { mutableStateOf(5) }
        var checkAgain by remember { mutableStateOf(false) }

        // 从 eventData 恢复设置
        var restored by remember { mutableStateOf(false) }
        if (!restored && eventData != null) {
            restored = true
            try {
                val settingVo = Gson().fromJson(eventData, LockScreenSetting::class.java)
                action = settingVo.action
                timeAfterScreenOff = settingVo.timeAfterScreenOff
                timeAfterScreenOn = settingVo.timeAfterScreenOn
                timeAfterScreenLocked = settingVo.timeAfterScreenLocked
                timeAfterScreenUnlocked = settingVo.timeAfterScreenUnlocked
                checkAgain = settingVo.checkAgain
            } catch (e: Exception) {
                Log.d(TAG, "restore eventData error: ${e.message}")
            }
        }

        // 当前选中的时间值
        val currentTime = when (action) {
            Intent.ACTION_SCREEN_ON -> timeAfterScreenOn
            Intent.ACTION_USER_PRESENT -> timeAfterScreenUnlocked
            Intent.ACTION_SCREEN_OFF + "_LOCKED" -> timeAfterScreenLocked
            else -> timeAfterScreenOff
        }

        // 计算描述
        val durationStr = if (currentTime > 0) getString(R.string.duration_minute, currentTime) else ""
        val descBase = when (action) {
            Intent.ACTION_SCREEN_ON -> getString(R.string.time_after_screen_on_description, durationStr)
            Intent.ACTION_USER_PRESENT -> getString(R.string.time_after_screen_unlocked_description, durationStr)
            Intent.ACTION_SCREEN_OFF + "_LOCKED" -> getString(R.string.time_after_screen_locked_description, durationStr)
            else -> getString(R.string.time_after_screen_off_description, durationStr)
        }
        val description = if (checkAgain && currentTime > 0) "$descBase, ${getString(R.string.task_condition_check_again)}" else descBase

        val actionLabels = mapOf(
            Intent.ACTION_SCREEN_OFF to R.string.time_after_screen_off,
            Intent.ACTION_SCREEN_OFF + "_LOCKED" to R.string.time_after_screen_locked,
            Intent.ACTION_SCREEN_ON to R.string.time_after_screen_on,
            Intent.ACTION_USER_PRESENT to R.string.time_after_screen_unlocked,
        )

        CupertinoTheme {
            CupertinoSurface(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // 标题区域
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        CupertinoText(
                            text = getString(R.string.task_lock_screen),
                            style = CupertinoTheme.typography.headline,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        CupertinoText(
                            text = getString(R.string.task_lock_screen_tips),
                            style = CupertinoTheme.typography.caption1,
                            color = CupertinoTheme.colorScheme.secondaryLabel,
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 动作单选
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            actionLabels.entries.forEach { (act, strRes) ->
                                val isSelected = action == act
                                CupertinoButton(
                                    onClick = { action = act },
                                    size = CupertinoButtonSize.Small,
                                    colors = if (isSelected) {
                                        io.github.robinpcrd.cupertino.CupertinoButtonDefaults.filledButtonColors()
                                    } else {
                                        io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors()
                                    },
                                ) {
                                    CupertinoText(text = getString(strRes))
                                }
                            }
                        }
                    }

                    // 对应的时间滑块（只显示当前选中动作的）
                    Spacer(modifier = Modifier.height(16.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        val timeLabel = when (action) {
                            Intent.ACTION_SCREEN_ON -> getString(R.string.time_after_screen_on)
                            Intent.ACTION_USER_PRESENT -> getString(R.string.time_after_screen_unlocked)
                            Intent.ACTION_SCREEN_OFF + "_LOCKED" -> getString(R.string.time_after_screen_locked)
                            else -> getString(R.string.time_after_screen_off)
                        }
                        CupertinoText(
                            text = "$timeLabel: $currentTime 分钟",
                            style = CupertinoTheme.typography.body,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        val timeValue = when (action) {
                            Intent.ACTION_SCREEN_ON -> timeAfterScreenOn
                            Intent.ACTION_USER_PRESENT -> timeAfterScreenUnlocked
                            Intent.ACTION_SCREEN_OFF + "_LOCKED" -> timeAfterScreenLocked
                            else -> timeAfterScreenOff
                        }
                        Slider(
                            value = timeValue.toFloat(),
                            onValueChange = {
                                val newVal = it.toInt().coerceIn(0, 30)
                                when (action) {
                                    Intent.ACTION_SCREEN_ON -> timeAfterScreenOn = newVal
                                    Intent.ACTION_USER_PRESENT -> timeAfterScreenUnlocked = newVal
                                    Intent.ACTION_SCREEN_OFF + "_LOCKED" -> timeAfterScreenLocked = newVal
                                    else -> timeAfterScreenOff = newVal
                                }
                            },
                            valueRange = 0f..30f,
                            steps = 30,
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 再次校验开关
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CupertinoSwitch(
                            checked = checkAgain,
                            onCheckedChange = { checkAgain = it },
                        )
                        CupertinoText(
                            text = getString(R.string.task_condition_check_again),
                            style = CupertinoTheme.typography.body,
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // 描述
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        CupertinoText(
                            text = description,
                            style = CupertinoTheme.typography.caption1,
                            color = CupertinoTheme.colorScheme.secondaryLabel,
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // 底部按钮
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
                    ) {
                        CupertinoButton(
                            onClick = {
                                // 删除 - 返回上一页
                                popToBack()
                            },
                            size = CupertinoButtonSize.Small,
                            colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.filledButtonColors(),
                        ) {
                            CupertinoText(text = getString(R.string.discard))
                        }

                        CupertinoButton(
                            onClick = {
                                // 保存
                                val settingVo = LockScreenSetting(action, timeAfterScreenOff, timeAfterScreenOn, timeAfterScreenLocked, timeAfterScreenUnlocked, checkAgain)
                                val intent = Intent()
                                intent.putExtra(KEY_BACK_DESCRIPTION_CONDITION, settingVo.description)
                                intent.putExtra(KEY_BACK_DATA_CONDITION, Gson().toJson(settingVo))
                                setFragmentResult(TASK_CONDITION_LOCK_SCREEN, intent)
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
}
