package cn.ppps.forwarder.fragment.action

import android.content.Intent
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
import androidx.compose.foundation.layout.width
import androidx.compose.material3.TextField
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
import cn.ppps.forwarder.databinding.FragmentTasksActionSendSmsBinding
import cn.ppps.forwarder.entity.action.SmsSetting
import cn.ppps.forwarder.utils.KEY_BACK_DATA_ACTION
import cn.ppps.forwarder.utils.KEY_BACK_DESCRIPTION_ACTION
import cn.ppps.forwarder.utils.KEY_EVENT_DATA_ACTION
import cn.ppps.forwarder.utils.Log
import cn.ppps.forwarder.utils.TASK_ACTION_SENDSMS
import cn.ppps.forwarder.utils.XToastUtils
import com.google.gson.Gson
import com.xuexiang.xpage.annotation.Page
import com.xuexiang.xrouter.annotation.AutoWired
import com.xuexiang.xrouter.launcher.XRouter
import com.xuexiang.xui.widget.actionbar.TitleBar
import io.github.robinpcrd.cupertino.CupertinoButton
import io.github.robinpcrd.cupertino.CupertinoButtonSize
import io.github.robinpcrd.cupertino.CupertinoSurface
import io.github.robinpcrd.cupertino.CupertinoText
import io.github.robinpcrd.cupertino.ExperimentalCupertinoApi
import io.github.robinpcrd.cupertino.theme.CupertinoTheme

@Page(name = "SendSms")
class SendSmsFragment : BaseFragment<FragmentTasksActionSendSmsBinding?>() {

    private val TAG: String = SendSmsFragment::class.java.simpleName

    @JvmField
    @AutoWired(name = KEY_EVENT_DATA_ACTION)
    var eventData: String? = null

    override fun initArgs() {
        XRouter.getInstance().inject(this)
    }

    override fun viewBindingInflate(
        inflater: LayoutInflater,
        container: ViewGroup,
    ): FragmentTasksActionSendSmsBinding {
        return FragmentTasksActionSendSmsBinding.inflate(inflater, container, false)
    }

    override fun initTitle(): TitleBar? {
        val titleBar = super.initTitle()!!.setImmersive(false)
        titleBar.setTitle(R.string.task_sendsms)
        return titleBar
    }

    override fun initViews() {
        binding!!.composeSendSms.setContent {
            SendSmsContent()
        }
    }

    @OptIn(ExperimentalCupertinoApi::class)
    @Composable
    private fun SendSmsContent() {
        // simSlot: 1=SIM1, 2=SIM2
        var simSlot by remember { mutableStateOf(1) }
        var phoneNumbers by remember { mutableStateOf("") }
        var msgContent by remember { mutableStateOf("") }

        // 从 eventData 恢复设置
        var restored by remember { mutableStateOf(false) }
        if (!restored && eventData != null) {
            restored = true
            try {
                val settingVo = Gson().fromJson(eventData, SmsSetting::class.java)
                simSlot = settingVo.simSlot
                phoneNumbers = settingVo.phoneNumbers
                msgContent = settingVo.msgContent
            } catch (e: Exception) {
                Log.d(TAG, "restore eventData error: ${e.message}")
            }
        }

        // 计算描述
        val description = getString(R.string.send_sms_to, simSlot, phoneNumbers)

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
                            text = getString(R.string.task_sendsms),
                            style = CupertinoTheme.typography.headline,
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // SIM 卡槽单选
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        CupertinoText(
                            text = getString(R.string.sim_slot),
                            style = CupertinoTheme.typography.body,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
                        ) {
                            val isSim1 = simSlot == 1
                            CupertinoButton(
                                onClick = { simSlot = 1 },
                                size = CupertinoButtonSize.Small,
                                colors = if (isSim1) {
                                    io.github.robinpcrd.cupertino.CupertinoButtonDefaults.filledButtonColors()
                                } else {
                                    io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors()
                                },
                            ) {
                                CupertinoText(text = getString(R.string.sim1))
                            }
                            val isSim2 = simSlot == 2
                            CupertinoButton(
                                onClick = { simSlot = 2 },
                                size = CupertinoButtonSize.Small,
                                colors = if (isSim2) {
                                    io.github.robinpcrd.cupertino.CupertinoButtonDefaults.filledButtonColors()
                                } else {
                                    io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors()
                                },
                            ) {
                                CupertinoText(text = getString(R.string.sim2))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 手机号码输入
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        CupertinoText(
                            text = getString(R.string.phone_numbers),
                            style = CupertinoTheme.typography.body,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        TextField(
                            value = phoneNumbers,
                            onValueChange = { phoneNumbers = it },
                            label = { CupertinoText(text = getString(R.string.phone_numbers_with_tag_hint)) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 短信内容输入
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        CupertinoText(
                            text = getString(R.string.msg_content),
                            style = CupertinoTheme.typography.body,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        TextField(
                            value = msgContent,
                            onValueChange = { msgContent = it },
                            label = { CupertinoText(text = getString(R.string.msg_content_hint)) },
                            modifier = Modifier.fillMaxWidth(),
                            maxLines = 5,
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
                                val phoneNums = phoneNumbers.trim()
                                if (!getString(R.string.phone_numbers_with_tag_regex).toRegex().matches(phoneNums)) {
                                    XToastUtils.error(getString(R.string.phone_numbers_with_tag_error))
                                    return@CupertinoButton
                                }
                                val content = msgContent.trim()
                                if (!getString(R.string.msg_content_regex).toRegex().matches(content)) {
                                    XToastUtils.error(getString(R.string.msg_content_error))
                                    return@CupertinoButton
                                }
                                val settingVo = SmsSetting(description, simSlot, phoneNums, content)
                                val intent = Intent()
                                intent.putExtra(KEY_BACK_DESCRIPTION_ACTION, settingVo.description)
                                intent.putExtra(KEY_BACK_DATA_ACTION, Gson().toJson(settingVo))
                                setFragmentResult(TASK_ACTION_SENDSMS, intent)
                                popToBack()
                            },
                            size = CupertinoButtonSize.Small,
                            colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors(),
                        ) {
                            CupertinoText(text = getString(R.string.submit))
                        }

                        CupertinoButton(
                            onClick = {
                                // 测试（权限检查简化）
                                XToastUtils.info("SendSms 测试")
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
