package cn.ppps.forwarder.entity.condition

import android.os.BatteryManager
import cn.ppps.forwarder.R
import com.xuexiang.xutil.resource.ResUtils.getString
import java.io.Serializable

data class BatterySetting(
    var description: String = "", //描述
    var status: Int = BatteryManager.BATTERY_STATUS_CHARGING, //状态
    var levelMin: Int = 1, //电量下限
    var levelMax: Int = 100, //电量上限
    var keepReminding: Boolean = false, //持续提醒
) : Serializable {

    constructor(status: Int, levelMin: Int, levelMax: Int, keepReminding: Boolean) : this() {
        this.status = status
        this.levelMin = levelMin
        this.levelMax = levelMax
        this.keepReminding = keepReminding
        description = when (status) {
            BatteryManager.BATTERY_STATUS_DISCHARGING -> {
                if (keepReminding) {
                    String.format(getString(R.string.battery_discharged_below), levelMin)
                } else {
                    String.format(getString(R.string.battery_discharged_to), levelMin)
                }
            }
            else -> {
                if (keepReminding) {
                    String.format(getString(R.string.battery_charged_above), levelMax)
                } else {
                    String.format(getString(R.string.battery_charged_to), levelMax)
                }
            }
        }
    }

    fun getMsg(statusNew: Int, levelNew: Int, levelOld: Int, batteryInfo: String): String {

        when (statusNew) {
            BatteryManager.BATTERY_STATUS_CHARGING, BatteryManager.BATTERY_STATUS_FULL -> { //充电中
                if (status != BatteryManager.BATTERY_STATUS_CHARGING) return ""
                if (keepReminding && levelOld < levelNew && levelNew >= levelMax) {
                    return String.format(getString(R.string.over_level_max), batteryInfo)
                } else if (!keepReminding && levelOld < levelNew && levelNew == levelMax) {
                    return String.format(getString(R.string.reach_level_max), batteryInfo)
                }
            }

            BatteryManager.BATTERY_STATUS_DISCHARGING, BatteryManager.BATTERY_STATUS_NOT_CHARGING -> { //放电中
                if (status != BatteryManager.BATTERY_STATUS_DISCHARGING) return ""
                if (keepReminding && levelOld > levelNew && levelNew <= levelMin) {
                    return String.format(getString(R.string.below_level_min), batteryInfo)
                } else if (!keepReminding && levelOld > levelNew && levelNew == levelMin) {
                    return String.format(getString(R.string.reach_level_min), batteryInfo)
                }
            }
        }

        return ""
    }
}
