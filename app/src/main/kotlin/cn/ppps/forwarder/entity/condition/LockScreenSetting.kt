package cn.ppps.forwarder.entity.condition

import android.content.Intent
import cn.ppps.forwarder.R
import com.xuexiang.xutil.resource.ResUtils.getString
import java.io.Serializable

data class LockScreenSetting(
    var description: String = "", //描述
    var action: String = Intent.ACTION_SCREEN_OFF, //事件
    var timeAfterScreenOff: Int = 5, //熄屏后时间
    var timeAfterScreenOn: Int = 5, //开锁后时间
    var timeAfterScreenLocked: Int = 5, //锁屏后时间
    var timeAfterScreenUnlocked: Int = 5, //解锁后时间
    var checkAgain: Boolean = false, //是否再次校验
) : Serializable {

    constructor(action: String, timeAfterOff: Int, timeAfterOn: Int, timeAfterLocked: Int, timeAfterUnlocked: Int, checkAgain: Boolean = false) : this() {
        this.action = action
        this.timeAfterScreenOff = timeAfterOff
        this.timeAfterScreenOn = timeAfterOn
        this.timeAfterScreenLocked = timeAfterLocked
        this.timeAfterScreenUnlocked = timeAfterUnlocked
        this.checkAgain = checkAgain

        val duration = when (action) {
            Intent.ACTION_SCREEN_ON -> timeAfterOn
            Intent.ACTION_USER_PRESENT -> timeAfterUnlocked
            Intent.ACTION_SCREEN_OFF + "_LOCKED" -> timeAfterLocked
            else -> timeAfterOff
        }

        val durationStr = if (duration > 0) String.format(getString(R.string.duration_minute), duration.toString()) else ""
        description = when (action) {
            Intent.ACTION_SCREEN_ON -> String.format(getString(R.string.time_after_screen_on_description), durationStr)
            Intent.ACTION_USER_PRESENT -> String.format(getString(R.string.time_after_screen_unlocked_description), durationStr)
            Intent.ACTION_SCREEN_OFF + "_LOCKED" -> String.format(getString(R.string.time_after_screen_locked_description), durationStr)
            else -> String.format(getString(R.string.time_after_screen_off_description), durationStr)
        }

        if (checkAgain && duration > 0) {
            description += ", " + getString(R.string.task_condition_check_again)
        }
    }
}
