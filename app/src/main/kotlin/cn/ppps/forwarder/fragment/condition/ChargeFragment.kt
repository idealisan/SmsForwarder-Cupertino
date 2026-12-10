package cn.ppps.forwarder.fragment.condition

import android.content.Intent
import android.os.BatteryManager
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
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
import cn.ppps.forwarder.databinding.FragmentTasksConditionChargeBinding
import cn.ppps.forwarder.entity.condition.ChargeSetting
import cn.ppps.forwarder.utils.KEY_BACK_DATA_CONDITION
import cn.ppps.forwarder.utils.KEY_BACK_DESCRIPTION_CONDITION
import cn.ppps.forwarder.utils.KEY_EVENT_DATA_CONDITION
import cn.ppps.forwarder.utils.Log
import cn.ppps.forwarder.utils.TASK_CONDITION_CHARGE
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

@Page(name = "Charge")
class ChargeFragment : BaseFragment<FragmentTasksConditionChargeBinding?>() {

    private val TAG: String = ChargeFragment::class.java.simpleName

    @JvmField
    @AutoWired(name = KEY_EVENT_DATA_CONDITION)
    var eventData: String? = null

    override fun initArgs() {
        XRouter.getInstance().inject(this)
    }

    override fun viewBindingInflate(
        inflater: LayoutInflater,
        container: ViewGroup,
    ): FragmentTasksConditionChargeBinding {
        return FragmentTasksConditionChargeBinding.inflate(inflater, container, false)
    }

    override fun initTitle(): TitleBar? {
        val titleBar = super.initTitle()!!.setImmersive(false)
        titleBar.setTitle(R.string.task_charge)
        return titleBar
    }

    override fun initViews() {
        binding!!.composeCharge.setContent {
            ChargeContent()
        }
    }

    @OptIn(ExperimentalCupertinoApi::class)
    @Composable
    private fun ChargeContent() {
        // 电池状态多选
        var statusCharging by remember { mutableStateOf(true) }
        var statusDischarging by remember { mutableStateOf(false) }
        var statusNotCharging by remember { mutableStateOf(false) }
        var statusFull by remember { mutableStateOf(false) }
        var statusUnknown by remember { mutableStateOf(false) }

        // 充电方式多选
        var pluggedAc by remember { mutableStateOf(false) }
        var pluggedUsb by remember { mutableStateOf(false) }
        var pluggedWireless by remember { mutableStateOf(false) }
        var pluggedUnlimited by remember { mutableStateOf(true) }

        // 健康度多选
        var healthUnlimited by remember { mutableStateOf(true) }
        var healthGood by remember { mutableStateOf(false) }
        var healthOverheat by remember { mutableStateOf(false) }
        var healthCold by remember { mutableStateOf(false) }
        var healthDead by remember { mutableStateOf(false) }
        var healthOverVoltage by remember { mutableStateOf(false) }
        var healthUnspecifiedFailure by remember { mutableStateOf(false) }
        var healthUnknown by remember { mutableStateOf(false) }

        // 电压
        var voltageUnlimited by remember { mutableStateOf(true) }
        var voltageMin by remember { mutableStateOf(3000) }
        var voltageMax by remember { mutableStateOf(4500) }

        // 温度
        var temperatureLimited by remember { mutableStateOf(false) }
        var temperatureMin by remember { mutableStateOf(0) }
        var temperatureMax by remember { mutableStateOf(45) }

        // 匹配方式
        var matchAny by remember { mutableStateOf(false) }

        // 从 eventData 恢复设置
        var restored by remember { mutableStateOf(false) }
        if (!restored && eventData != null) {
            restored = true
            try {
                val settingVo = Gson().fromJson(eventData, ChargeSetting::class.java)
                val statusList = settingVo.statusList
                statusCharging = BatteryManager.BATTERY_STATUS_CHARGING in statusList
                statusDischarging = BatteryManager.BATTERY_STATUS_DISCHARGING in statusList
                statusNotCharging = BatteryManager.BATTERY_STATUS_NOT_CHARGING in statusList
                statusFull = BatteryManager.BATTERY_STATUS_FULL in statusList
                statusUnknown = BatteryManager.BATTERY_STATUS_UNKNOWN in statusList

                val pluggedList = settingVo.pluggedList
                pluggedUnlimited = pluggedList.isEmpty()
                pluggedAc = BatteryManager.BATTERY_PLUGGED_AC in pluggedList
                pluggedUsb = BatteryManager.BATTERY_PLUGGED_USB in pluggedList
                pluggedWireless = BatteryManager.BATTERY_PLUGGED_WIRELESS in pluggedList

                val healthList = settingVo.healthList
                healthUnlimited = healthList.isEmpty()
                healthGood = BatteryManager.BATTERY_HEALTH_GOOD in healthList
                healthOverheat = BatteryManager.BATTERY_HEALTH_OVERHEAT in healthList
                healthCold = BatteryManager.BATTERY_HEALTH_COLD in healthList
                healthDead = BatteryManager.BATTERY_HEALTH_DEAD in healthList
                healthOverVoltage = BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE in healthList
                healthUnspecifiedFailure = BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE in healthList
                healthUnknown = BatteryManager.BATTERY_HEALTH_UNKNOWN in healthList

                voltageUnlimited = settingVo.voltageMax <= 0
                if (!voltageUnlimited) {
                    voltageMin = settingVo.voltageMin
                    voltageMax = settingVo.voltageMax
                }
                temperatureLimited = settingVo.temperatureLimited
                temperatureMin = settingVo.temperatureMin
                temperatureMax = settingVo.temperatureMax
                matchAny = settingVo.matchType == 1
            } catch (e: Exception) {
                Log.d(TAG, "restore eventData error: ${e.message}")
            }
        }

        // 辅助：获取选中的状态列表
        val statusList = mutableListOf<Int>()
        if (statusCharging) statusList.add(BatteryManager.BATTERY_STATUS_CHARGING)
        if (statusDischarging) statusList.add(BatteryManager.BATTERY_STATUS_DISCHARGING)
        if (statusNotCharging) statusList.add(BatteryManager.BATTERY_STATUS_NOT_CHARGING)
        if (statusFull) statusList.add(BatteryManager.BATTERY_STATUS_FULL)
        if (statusUnknown) statusList.add(BatteryManager.BATTERY_STATUS_UNKNOWN)

        val pluggedList = mutableListOf<Int>()
        if (!pluggedUnlimited) {
            if (pluggedAc) pluggedList.add(BatteryManager.BATTERY_PLUGGED_AC)
            if (pluggedUsb) pluggedList.add(BatteryManager.BATTERY_PLUGGED_USB)
            if (pluggedWireless) pluggedList.add(BatteryManager.BATTERY_PLUGGED_WIRELESS)
        }

        val healthList = mutableListOf<Int>()
        if (!healthUnlimited) {
            if (healthGood) healthList.add(BatteryManager.BATTERY_HEALTH_GOOD)
            if (healthOverheat) healthList.add(BatteryManager.BATTERY_HEALTH_OVERHEAT)
            if (healthCold) healthList.add(BatteryManager.BATTERY_HEALTH_COLD)
            if (healthDead) healthList.add(BatteryManager.BATTERY_HEALTH_DEAD)
            if (healthOverVoltage) healthList.add(BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE)
            if (healthUnspecifiedFailure) healthList.add(BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE)
            if (healthUnknown) healthList.add(BatteryManager.BATTERY_HEALTH_UNKNOWN)
        }

        val matchType = if (matchAny) 1 else 0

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
                            text = getString(R.string.task_charge),
                            style = CupertinoTheme.typography.headline,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        CupertinoText(
                            text = getString(R.string.task_charge_tips),
                            style = CupertinoTheme.typography.caption1,
                            color = CupertinoTheme.colorScheme.secondaryLabel,
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 电池状态
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        CupertinoText(
                            text = getString(R.string.battery_status_title),
                            style = CupertinoTheme.typography.body,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        statusRow(R.string.battery_charging, statusCharging) { statusCharging = it }
                        statusRow(R.string.battery_discharging, statusDischarging) { statusDischarging = it }
                        statusRow(R.string.battery_not_charging, statusNotCharging) { statusNotCharging = it }
                        statusRow(R.string.battery_full, statusFull) { statusFull = it }
                        statusRow(R.string.battery_unknown, statusUnknown) { statusUnknown = it }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 充电方式
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        CupertinoText(
                            text = getString(R.string.battery_plugged_title),
                            style = CupertinoTheme.typography.body,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        // unlimited 优先
                        pluggedRow(R.string.battery_unlimited, pluggedUnlimited) {
                            pluggedUnlimited = it
                            if (it) { pluggedAc = false; pluggedUsb = false; pluggedWireless = false }
                        }
                        pluggedRow(R.string.battery_ac, pluggedAc) { pluggedAc = it; if (it) pluggedUnlimited = false }
                        pluggedRow(R.string.battery_usb, pluggedUsb) { pluggedUsb = it; if (it) pluggedUnlimited = false }
                        pluggedRow(R.string.battery_wireless, pluggedWireless) { pluggedWireless = it; if (it) pluggedUnlimited = false }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 电压
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CupertinoSwitch(
                                checked = voltageUnlimited,
                                onCheckedChange = { voltageUnlimited = it },
                            )
                            CupertinoText(
                                text = getString(R.string.battery_unlimited),
                                style = CupertinoTheme.typography.body,
                            )
                        }
                        if (!voltageUnlimited) {
                            Spacer(modifier = Modifier.height(8.dp))
                            CupertinoText(
                                text = "电压范围: ${voltageMin}mV ~ ${voltageMax}mV",
                                style = CupertinoTheme.typography.body,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Slider(
                                value = voltageMin.toFloat(),
                                onValueChange = { voltageMin = it.toInt().coerceIn(2000, voltageMax) },
                                valueRange = 2000f..6000f,
                                steps = 40,
                            )
                            Slider(
                                value = voltageMax.toFloat(),
                                onValueChange = { voltageMax = it.toInt().coerceIn(voltageMin, 6000) },
                                valueRange = 2000f..6000f,
                                steps = 40,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 温度
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CupertinoSwitch(
                                checked = temperatureLimited,
                                onCheckedChange = { temperatureLimited = it },
                            )
                            CupertinoText(
                                text = getString(R.string.battery_temperature_title),
                                style = CupertinoTheme.typography.body,
                            )
                        }
                        if (temperatureLimited) {
                            Spacer(modifier = Modifier.height(8.dp))
                            CupertinoText(
                                text = "温度范围: ${temperatureMin}℃ ~ ${temperatureMax}℃",
                                style = CupertinoTheme.typography.body,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Slider(
                                value = temperatureMin.toFloat(),
                                onValueChange = { temperatureMin = it.toInt().coerceIn(-20, temperatureMax) },
                                valueRange = -20f..80f,
                                steps = 100,
                            )
                            Slider(
                                value = temperatureMax.toFloat(),
                                onValueChange = { temperatureMax = it.toInt().coerceIn(temperatureMin, 80) },
                                valueRange = -20f..80f,
                                steps = 100,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 健康度
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        CupertinoText(
                            text = getString(R.string.battery_health_title),
                            style = CupertinoTheme.typography.body,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        healthRow(R.string.battery_unlimited, healthUnlimited) {
                            healthUnlimited = it
                            if (it) { healthGood = false; healthOverheat = false; healthCold = false; healthDead = false; healthOverVoltage = false; healthUnspecifiedFailure = false; healthUnknown = false }
                        }
                        healthRow(R.string.battery_good, healthGood) { healthGood = it; if (it) healthUnlimited = false }
                        healthRow(R.string.battery_overheat, healthOverheat) { healthOverheat = it; if (it) healthUnlimited = false }
                        healthRow(R.string.battery_cold, healthCold) { healthCold = it; if (it) healthUnlimited = false }
                        healthRow(R.string.battery_dead, healthDead) { healthDead = it; if (it) healthUnlimited = false }
                        healthRow(R.string.battery_over_voltage, healthOverVoltage) { healthOverVoltage = it; if (it) healthUnlimited = false }
                        healthRow(R.string.battery_unspecified_failure, healthUnspecifiedFailure) { healthUnspecifiedFailure = it; if (it) healthUnlimited = false }
                        healthRow(R.string.battery_unknown, healthUnknown) { healthUnknown = it; if (it) healthUnlimited = false }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 匹配方式
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        CupertinoText(
                            text = getString(R.string.condition_match_type_title),
                            style = CupertinoTheme.typography.body,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
                        ) {
                            CupertinoButton(
                                onClick = { matchAny = false },
                                size = CupertinoButtonSize.Small,
                                colors = if (matchAny) {
                                    io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors()
                                } else {
                                    io.github.robinpcrd.cupertino.CupertinoButtonDefaults.filledButtonColors()
                                },
                            ) {
                                CupertinoText(text = getString(R.string.condition_match_all))
                            }
                            CupertinoButton(
                                onClick = { matchAny = true },
                                size = CupertinoButtonSize.Small,
                                colors = if (matchAny) {
                                    io.github.robinpcrd.cupertino.CupertinoButtonDefaults.filledButtonColors()
                                } else {
                                    io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors()
                                },
                            ) {
                                CupertinoText(text = getString(R.string.condition_match_any))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // 构造设置并获取描述
                    val settingVo = ChargeSetting(
                        statusList = statusList,
                        pluggedList = pluggedList,
                        healthList = healthList,
                        voltageMin = if (voltageUnlimited) 0 else voltageMin,
                        voltageMax = if (voltageUnlimited) 0 else voltageMax,
                        temperatureLimited = temperatureLimited,
                        temperatureMin = temperatureMin,
                        temperatureMax = temperatureMax,
                        matchType = matchType,
                    )

                    // 描述
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        CupertinoText(
                            text = settingVo.description,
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
                                // 保存：至少选一个状态
                                if (statusList.isEmpty()) {
                                    XToastUtils.error(getString(R.string.battery_status_required))
                                    return@CupertinoButton
                                }
                                val intent = Intent()
                                intent.putExtra(KEY_BACK_DESCRIPTION_CONDITION, settingVo.description)
                                intent.putExtra(KEY_BACK_DATA_CONDITION, Gson().toJson(settingVo))
                                setFragmentResult(TASK_CONDITION_CHARGE, intent)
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

    // 状态复选框行
    @Composable
    private fun statusRow(strRes: Int, checked: Boolean, onChange: (Boolean) -> Unit) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
        ) {
            CupertinoButton(
                onClick = { onChange(!checked) },
                size = CupertinoButtonSize.Small,
                colors = if (checked) {
                    io.github.robinpcrd.cupertino.CupertinoButtonDefaults.filledButtonColors()
                } else {
                    io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors()
                },
            ) {
                CupertinoText(text = getString(strRes))
            }
        }
    }

    // 充电方式复选框行
    @Composable
    private fun pluggedRow(strRes: Int, checked: Boolean, onChange: (Boolean) -> Unit) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
        ) {
            CupertinoButton(
                onClick = { onChange(!checked) },
                size = CupertinoButtonSize.Small,
                colors = if (checked) {
                    io.github.robinpcrd.cupertino.CupertinoButtonDefaults.filledButtonColors()
                } else {
                    io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors()
                },
            ) {
                CupertinoText(text = getString(strRes))
            }
        }
    }

    // 健康度复选框行
    @Composable
    private fun healthRow(strRes: Int, checked: Boolean, onChange: (Boolean) -> Unit) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
        ) {
            CupertinoButton(
                onClick = { onChange(!checked) },
                size = CupertinoButtonSize.Small,
                colors = if (checked) {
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
