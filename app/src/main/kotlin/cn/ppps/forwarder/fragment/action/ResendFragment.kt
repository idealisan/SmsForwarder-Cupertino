package cn.ppps.forwarder.fragment.action

import android.annotation.SuppressLint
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
import cn.ppps.forwarder.databinding.FragmentTasksActionResendBinding
import cn.ppps.forwarder.entity.TaskSetting
import cn.ppps.forwarder.entity.action.ResendSetting
import cn.ppps.forwarder.utils.KEY_BACK_DATA_ACTION
import cn.ppps.forwarder.utils.KEY_BACK_DESCRIPTION_ACTION
import cn.ppps.forwarder.utils.KEY_EVENT_DATA_ACTION
import cn.ppps.forwarder.utils.Log
import cn.ppps.forwarder.utils.TASK_ACTION_RESEND
import cn.ppps.forwarder.utils.TaskWorker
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
import java.util.Date

@Page(name = "Resend")
class ResendFragment : BaseFragment<FragmentTasksActionResendBinding?>() {

    private val TAG: String = ResendFragment::class.java.simpleName

    @JvmField
    @AutoWired(name = KEY_EVENT_DATA_ACTION)
    var eventData: String? = null

    override fun initArgs() {
        XRouter.getInstance().inject(this)
    }

    override fun viewBindingInflate(
        inflater: LayoutInflater,
        container: ViewGroup,
    ): FragmentTasksActionResendBinding {
        return FragmentTasksActionResendBinding.inflate(inflater, container, false)
    }

    override fun initTitle(): TitleBar? {
        val titleBar = super.initTitle()!!.setImmersive(false)
        titleBar.setTitle(R.string.task_resend)
        return titleBar
    }

    override fun initViews() {
        binding!!.composeResend.setContent {
            ResendContent()
        }
    }

    @OptIn(ExperimentalCupertinoApi::class)
    @Composable
    private fun ResendContent() {
        var hours by remember { mutableStateOf(1) }
        var failed by remember { mutableStateOf(true) }
        var processing by remember { mutableStateOf(false) }
        var success by remember { mutableStateOf(false) }

        // 从 eventData 恢复设置
        var restored by remember { mutableStateOf(false) }
        if (!restored && eventData != null) {
            restored = true
            try {
                val settingVo = Gson().fromJson(eventData, ResendSetting::class.java)
                hours = settingVo.hours
                failed = settingVo.statusList.contains(0)
                processing = settingVo.statusList.contains(1)
                success = settingVo.statusList.contains(2)
            } catch (e: Exception) {
                Log.d(TAG, "restore eventData error: ${e.message}")
            }
        }

        // 实时计算描述
        val statusList = mutableListOf<Int>()
        val statusStrList = mutableListOf<String>()
        if (failed) {
            statusList.add(0)
            statusStrList.add(getString(R.string.failed))
        }
        if (processing) {
            statusList.add(1)
            statusStrList.add(getString(R.string.processing))
        }
        if (success) {
            statusList.add(2)
            statusStrList.add(getString(R.string.success))
        }
        val description = if (statusStrList.isNotEmpty()) {
            getString(R.string.task_resend_desc, hours, statusStrList.joinToString("/"))
        } else {
            getString(R.string.task_resend_desc, hours, "")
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
                            text = getString(R.string.task_resend),
                            style = CupertinoTheme.typography.headline,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        CupertinoText(
                            text = getString(R.string.task_resend_tips),
                            style = CupertinoTheme.typography.caption1,
                            color = CupertinoTheme.colorScheme.secondaryLabel,
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 小时滑块
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        CupertinoText(
                            text = "重发间隔: $hours 小时",
                            style = CupertinoTheme.typography.body,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Slider(
                            value = hours.toFloat(),
                            onValueChange = { newValue -> hours = newValue.toInt().coerceIn(0, 50) },
                            valueRange = 0f..50f,
                            steps = 50,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        CupertinoText(
                            text = description,
                            style = CupertinoTheme.typography.caption1,
                            color = CupertinoTheme.colorScheme.secondaryLabel,
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 原转发状态复选框
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        CupertinoText(
                            text = getString(R.string.original_result),
                            style = CupertinoTheme.typography.body,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(16.dp),
                        ) {
                            CupertinoSwitch(
                                checked = failed,
                                onCheckedChange = { failed = it },
                            )
                            CupertinoText(text = getString(R.string.failed))
                            CupertinoSwitch(
                                checked = processing,
                                onCheckedChange = { processing = it },
                            )
                            CupertinoText(text = getString(R.string.processing))
                            CupertinoSwitch(
                                checked = success,
                                onCheckedChange = { success = it },
                            )
                            CupertinoText(text = getString(R.string.success))
                        }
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
                                if (statusList.isEmpty()) {
                                    XToastUtils.error(getString(R.string.task_resend_error))
                                    return@CupertinoButton
                                }
                                val settingVo = ResendSetting(description, hours, statusList)
                                val intent = Intent()
                                intent.putExtra(KEY_BACK_DESCRIPTION_ACTION, settingVo.description)
                                intent.putExtra(KEY_BACK_DATA_ACTION, Gson().toJson(settingVo))
                                setFragmentResult(TASK_ACTION_RESEND, intent)
                                popToBack()
                            },
                            size = CupertinoButtonSize.Small,
                            colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors(),
                        ) {
                            CupertinoText(text = getString(R.string.submit))
                        }

                        CupertinoButton(
                            onClick = {
                                // 测试
                                XToastUtils.info("Resend 测试: $hours 小时")
                            },
                            size = CupertinoButtonSize.Small,
                            colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors(),
                        ) {
                            CupertinoText(text = getString(R.string.test))
                        }
                    }
                }
            }
        }
    }
}
