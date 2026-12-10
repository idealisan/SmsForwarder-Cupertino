package cn.ppps.forwarder.fragment.condition

import android.annotation.SuppressLint
import android.content.Intent
import android.os.BatteryManager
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
import cn.ppps.forwarder.databinding.FragmentTasksConditionBatteryBinding
import cn.ppps.forwarder.entity.condition.BatterySetting
import cn.ppps.forwarder.utils.KEY_BACK_DATA_CONDITION
import cn.ppps.forwarder.utils.KEY_BACK_DESCRIPTION_CONDITION
import cn.ppps.forwarder.utils.KEY_EVENT_DATA_CONDITION
import cn.ppps.forwarder.utils.Log
import cn.ppps.forwarder.utils.TASK_CONDITION_BATTERY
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

@Page(name = "Battery")
class BatteryFragment : BaseFragment<FragmentTasksConditionBatteryBinding?>() {

    private val TAG: String = BatteryFragment::class.java.simpleName

    @JvmField
    @AutoWired(name = KEY_EVENT_DATA_CONDITION)
    var eventData: String? = null

    override fun initArgs() {
        XRouter.getInstance().inject(this)
    }

    override fun viewBindingInflate(
        inflater: LayoutInflater,
        container: ViewGroup,
    ): FragmentTasksConditionBatteryBinding {
        return FragmentTasksConditionBatteryBinding.inflate(inflater, container, false)
    }

    override fun initTitle(): TitleBar? {
        val titleBar = super.initTitle()!!.setImmersive(false)
        titleBar.setTitle(R.string.task_battery)
        return titleBar
    }

    override fun initViews() {
        binding!!.composeBattery.setContent {
            BatteryContent()
        }
    }

    @OptIn(ExperimentalCupertinoApi::class)
    @Composable
    private fun BatteryContent() {
        // status: 2=charging, 6=discharging (BatteryManager 常量)
        var isCharging by remember { mutableStateOf(true) }
        var levelMin by remember { mutableStateOf(10) }
        var levelMax by remember { mutableStateOf(90) }
        var keepReminding by remember { mutableStateOf(false) }

        // 从 eventData 恢复设置
        var restored by remember { mutableStateOf(false) }
        if (!restored && eventData != null) {
            restored = true
            try {
                val settingVo = Gson().fromJson(eventData, BatterySetting::class.java)
                isCharging = settingVo.status == BatteryManager.BATTERY_STATUS_CHARGING
                levelMin = settingVo.levelMin
                levelMax = settingVo.levelMax
                keepReminding = settingVo.keepReminding
            } catch (e: Exception) {
                Log.d(TAG, "restore eventData error: ${e.message}")
            }
        }

        // 计算描述
        val targetLevel = if (isCharging) levelMax else levelMin
        val description = when {
            isCharging && keepReminding -> getString(R.string.battery_charged_above, targetLevel)
            isCharging -> getString(R.string.battery_charged_to, targetLevel)
            keepReminding -> getString(R.string.battery_discharged_below, targetLevel)
            else -> getString(R.string.battery_discharged_to, targetLevel)
        }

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
                            text = getString(R.string.task_battery),
                            style = CupertinoTheme.typography.headline,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        CupertinoText(
                            text = getString(R.string.task_battery_tips),
                            style = CupertinoTheme.typography.caption1,
                            color = CupertinoTheme.colorScheme.secondaryLabel,
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 充放电状态单选
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        CupertinoText(
                            text = getString(R.string.battery_status),
                            style = CupertinoTheme.typography.body,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
                        ) {
                            val isChargingSelected = isCharging
                            CupertinoButton(
                                onClick = { isCharging = true },
                                size = CupertinoButtonSize.Small,
                                colors = if (isChargingSelected) {
                                    io.github.robinpcrd.cupertino.CupertinoButtonDefaults.filledButtonColors()
                                } else {
                                    io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors()
                                },
                            ) {
                                CupertinoText(text = getString(R.string.charged_to))
                            }
                            val isDischargingSelected = !isCharging
                            CupertinoButton(
                                onClick = { isCharging = false },
                                size = CupertinoButtonSize.Small,
                                colors = if (isDischargingSelected) {
                                    io.github.robinpcrd.cupertino.CupertinoButtonDefaults.filledButtonColors()
                                } else {
                                    io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors()
                                },
                            ) {
                                CupertinoText(text = getString(R.string.discharged_to))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 电量滑块
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        val sliderLabel = if (isCharging) "充电目标电量" else "放电阈值电量"
                        CupertinoText(
                            text = "$sliderLabel: $targetLevel%",
                            style = CupertinoTheme.typography.body,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Slider(
                            value = targetLevel.toFloat(),
                            onValueChange = {
                                if (isCharging) levelMax = it.toInt().coerceIn(1, 100) else levelMin = it.toInt().coerceIn(1, 100)
                            },
                            valueRange = 1f..100f,
                            steps = 99,
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 持续提醒开关
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CupertinoSwitch(
                            checked = keepReminding,
                            onCheckedChange = { keepReminding = it },
                        )
                        CupertinoText(
                            text = getString(R.string.keep_reminding),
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
                                val status = if (isCharging) BatteryManager.BATTERY_STATUS_CHARGING else BatteryManager.BATTERY_STATUS_DISCHARGING
                                val settingVo = BatterySetting(description, status, levelMin, levelMax, keepReminding)
                                val intent = Intent()
                                intent.putExtra(KEY_BACK_DESCRIPTION_CONDITION, settingVo.description)
                                intent.putExtra(KEY_BACK_DATA_CONDITION, Gson().toJson(settingVo))
                                setFragmentResult(TASK_CONDITION_BATTERY, intent)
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
