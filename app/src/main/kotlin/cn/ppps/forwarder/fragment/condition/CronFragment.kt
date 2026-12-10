package cn.ppps.forwarder.fragment.condition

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
import cn.ppps.forwarder.core.CupertinoUi
import cn.ppps.forwarder.databinding.FragmentTasksConditionCronBinding
import cn.ppps.forwarder.entity.condition.CronSetting
import cn.ppps.forwarder.utils.KEY_BACK_DATA_CONDITION
import cn.ppps.forwarder.utils.KEY_BACK_DESCRIPTION_CONDITION
import cn.ppps.forwarder.utils.KEY_EVENT_DATA_CONDITION
import cn.ppps.forwarder.utils.KEY_TEST_CONDITION
import cn.ppps.forwarder.utils.Log
import cn.ppps.forwarder.utils.TASK_CONDITION_CRON
import cn.ppps.forwarder.utils.XToastUtils
import com.google.gson.Gson
import com.jeremyliao.liveeventbus.LiveEventBus
import com.xuexiang.xpage.annotation.Page
import com.xuexiang.xrouter.annotation.AutoWired
import com.xuexiang.xrouter.launcher.XRouter
import com.xuexiang.xui.widget.actionbar.TitleBar
import gatewayapps.crondroid.CronExpression
import io.github.robinpcrd.cupertino.CupertinoButton
import io.github.robinpcrd.cupertino.CupertinoButtonSize
import io.github.robinpcrd.cupertino.CupertinoSurface
import io.github.robinpcrd.cupertino.CupertinoText
import io.github.robinpcrd.cupertino.ExperimentalCupertinoApi
import io.github.robinpcrd.cupertino.theme.CupertinoTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Page(name = "Cron")
@Suppress("PrivatePropertyName")
class CronFragment : BaseFragment<FragmentTasksConditionCronBinding?>() {

    private val TAG: String = CronFragment::class.java.simpleName

    @JvmField
    @AutoWired(name = KEY_EVENT_DATA_CONDITION)
    var eventData: String? = null

    // UI 状态
    private val uiState = CronUiState()

    override fun initArgs() {
        XRouter.getInstance().inject(this)
    }

    override fun viewBindingInflate(
        inflater: LayoutInflater,
        container: ViewGroup,
    ): FragmentTasksConditionCronBinding {
        return FragmentTasksConditionCronBinding.inflate(inflater, container, false)
    }

    override fun initTitle(): TitleBar? {
        val titleBar = super.initTitle()!!.setImmersive(false).setTitle(R.string.task_cron)
        return titleBar
    }

    override fun initViews() {
        // 恢复设置
        if (eventData != null) {
            val settingVo = Gson().fromJson(eventData, CronSetting::class.java)
            Log.d(TAG, "initViews settingVo:$settingVo")
            uiState.description = settingVo.description
            uiState.expression = settingVo.expression
            val fields = settingVo.expression.split(" ")
            uiState.second = fields.getOrNull(0) ?: "*"
            uiState.minute = fields.getOrNull(1) ?: "*"
            uiState.hour = fields.getOrNull(2) ?: "*"
            uiState.day = fields.getOrNull(3) ?: "*"
            uiState.month = fields.getOrNull(4) ?: "*"
            uiState.week = fields.getOrNull(5) ?: "?"
            uiState.year = fields.getOrNull(6) ?: "*"
        }

        binding!!.composeCron.setContent {
            CronContent(uiState)
        }

        // LiveEventBus 监听测试结果
        LiveEventBus.get(KEY_TEST_CONDITION, String::class.java).observeForever { result ->
            handleTestResult(result)
        }
    }

    @OptIn(ExperimentalCupertinoApi::class)
    @Composable
    private fun CronContent(uiState: CronUiState) {
        var second by remember { mutableStateOf(uiState.second) }
        var minute by remember { mutableStateOf(uiState.minute) }
        var hour by remember { mutableStateOf(uiState.hour) }
        var day by remember { mutableStateOf(uiState.day) }
        var month by remember { mutableStateOf(uiState.month) }
        var week by remember { mutableStateOf(uiState.week) }
        var year by remember { mutableStateOf(uiState.year) }
        var description by remember { mutableStateOf(uiState.description) }
        var expression by remember { mutableStateOf(uiState.expression) }
        var nextTimeList by remember { mutableStateOf(uiState.nextTimeList) }
        var showNextTime by remember { mutableStateOf(uiState.showNextTime) }
        var testError by remember { mutableStateOf(uiState.testError) }

        // 同步 uiState 变化
        androidx.compose.runtime.LaunchedEffect(uiState) {
            second = uiState.second
            minute = uiState.minute
            hour = uiState.hour
            day = uiState.day
            month = uiState.month
            week = uiState.week
            year = uiState.year
            description = uiState.description
            expression = uiState.expression
            nextTimeList = uiState.nextTimeList
            showNextTime = uiState.showNextTime
            testError = uiState.testError
        }

        // 表达式变化时重新计算
        androidx.compose.runtime.LaunchedEffect(second, minute, hour, day, month, week, year) {
            val newExpr = "$second $minute $hour $day $month $week $year"
            expression = newExpr
            uiState.expression = newExpr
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
                        text = getString(R.string.task_cron),
                        style = CupertinoTheme.typography.body,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    CupertinoText(
                        text = getString(R.string.task_cron_tips),
                        style = CupertinoTheme.typography.caption1,
                        color = CupertinoTheme.colorScheme.secondaryLabel,
                    )
                    Spacer(modifier = Modifier.height(16.dp))

                    // Cron 表达式字段（7列）
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp),
                    ) {
                        cronField(label = getString(R.string.second), value = second, onChange = { second = it }, modifier = Modifier.weight(1f))
                        cronField(label = getString(R.string.minute), value = minute, onChange = { minute = it }, modifier = Modifier.weight(1f))
                        cronField(label = getString(R.string.hour), value = hour, onChange = { hour = it }, modifier = Modifier.weight(1f))
                        cronField(label = getString(R.string.day), value = day, onChange = { day = it }, modifier = Modifier.weight(1f))
                        cronField(label = getString(R.string.month), value = month, onChange = { month = it }, modifier = Modifier.weight(1f))
                        cronField(label = getString(R.string.week), value = week, onChange = { week = it }, modifier = Modifier.weight(1f))
                        cronField(label = getString(R.string.year), value = year, onChange = { year = it }, modifier = Modifier.weight(1f))
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 完整表达式显示
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    ) {
                        CupertinoText(
                            text = expression,
                            style = CupertinoTheme.typography.body,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        CupertinoText(
                            text = description,
                            style = CupertinoTheme.typography.caption1,
                            color = CupertinoTheme.colorScheme.secondaryLabel,
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 测试错误提示
                    if (testError.isNotEmpty()) {
                        CupertinoText(
                            text = testError,
                            style = CupertinoTheme.typography.caption1,
                            color = androidx.compose.ui.graphics.Color.Red,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    // 测试按钮
                    CupertinoButton(
                        onClick = {
                            testCron()
                        },
                        size = CupertinoButtonSize.Small,
                        colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors(),
                    ) {
                        CupertinoText(text = getString(R.string.test))
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 最近执行时间
                    if (showNextTime && nextTimeList.isNotEmpty()) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        ) {
                            CupertinoText(
                                text = String.format(getString(R.string.next_execution_times), nextTimeList.size, nextTimeList.joinToString("\n")),
                                style = CupertinoTheme.typography.body,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // 底部按钮
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(16.dp),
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
                                saveCron()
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
    private fun cronField(
        label: String,
        value: String,
        onChange: (String) -> Unit,
        modifier: Modifier = Modifier,
    ) {
        Column(
            modifier = modifier,
        ) {
            CupertinoText(
                text = label,
                style = CupertinoTheme.typography.caption1,
                color = CupertinoTheme.colorScheme.secondaryLabel,
            )
            Spacer(modifier = Modifier.height(4.dp))
            BasicTextField(
                value = value,
                onValueChange = onChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
        }
    }

    private fun testCron() {
        val expr = uiState.expression
        val thread = Thread {
            try {
                CronExpression.validateExpression(expr)
                // 生成最近10次运行时间
                val nextTimeList = mutableListOf<String>()
                val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                val cronExpression = CronExpression(expr)
                var nextDate = Date()
                var times = 0
                for (i in 0 until 10) {
                    nextDate = cronExpression.getNextValidTimeAfter(nextDate) ?: break
                    nextTimeList.add(dateFormat.format(nextDate))
                    times++
                }
                uiState.nextTimeList = nextTimeList
                uiState.showNextTime = true
                uiState.testError = ""
                LiveEventBus.get(KEY_TEST_CONDITION, String::class.java).post("success")
            } catch (e: Exception) {
                Log.e(TAG, "testCron error:$e")
                uiState.showNextTime = false
                uiState.testError = e.message ?: getString(R.string.invalid_cron_expression)
                LiveEventBus.get(KEY_TEST_CONDITION, String::class.java).post(e.message ?: "")
            }
        }
        thread.start()
    }

    private fun handleTestResult(result: String) {
        if (result == "success") {
            // 测试成功，描述使用表达式本身
            uiState.description = uiState.expression
        } else {
            XToastUtils.error(String.format(getString(R.string.invalid_cron_expression), result), 30000)
        }
    }

    private fun saveCron() {
        val settingVo = CronSetting()
        settingVo.expression = uiState.expression
        settingVo.description = uiState.description
        val intent = Intent()
        intent.putExtra(KEY_BACK_DESCRIPTION_CONDITION, uiState.description)
        intent.putExtra(KEY_BACK_DATA_CONDITION, Gson().toJson(settingVo))
        setFragmentResult(TASK_CONDITION_CRON, intent)
        popToBack()
    }

    override fun onDestroyView() {
        super.onDestroyView()
    }

    private class CronUiState {
        var second by mutableStateOf("*")
        var minute by mutableStateOf("*")
        var hour by mutableStateOf("*")
        var day by mutableStateOf("*")
        var month by mutableStateOf("*")
        var week by mutableStateOf("?")
        var year by mutableStateOf("*")
        var description by mutableStateOf("")
        var expression by mutableStateOf("* * * * * ? *")
        var nextTimeList by mutableStateOf(emptyList<String>())
        var showNextTime by mutableStateOf(false)
        var testError by mutableStateOf("")
    }
}
