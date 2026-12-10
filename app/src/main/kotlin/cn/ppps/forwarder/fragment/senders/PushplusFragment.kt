package cn.ppps.forwarder.fragment.senders

import android.text.TextUtils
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
import cn.ppps.forwarder.core.Core
import cn.ppps.forwarder.databinding.FragmentSendersPushplusBinding
import cn.ppps.forwarder.database.entity.Sender
import cn.ppps.forwarder.entity.MsgInfo
import cn.ppps.forwarder.entity.setting.PushplusSetting
import cn.ppps.forwarder.utils.EVENT_TOAST_ERROR
import cn.ppps.forwarder.utils.KEY_SENDER_TEST
import cn.ppps.forwarder.utils.Log
import cn.ppps.forwarder.utils.XToastUtils
import com.google.gson.Gson
import com.jeremyliao.liveeventbus.LiveEventBus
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.Date

@Page(name = "PushPlus")
class PushplusFragment : BaseFragment<FragmentSendersPushplusBinding?>() {

    private val TAG: String = PushplusFragment::class.java.simpleName
    private val scope = CoroutineScope(Dispatchers.Main)

    @JvmField
    @AutoWired(name = "sender_id")
    var senderId: Long = 0

    @JvmField
    @AutoWired(name = "sender_type")
    var senderType: Int = 0

    @JvmField
    @AutoWired(name = "sender_clone")
    var isClone: Boolean = false

    override fun initArgs() {
        XRouter.getInstance().inject(this)
    }

    override fun viewBindingInflate(
        inflater: LayoutInflater,
        container: ViewGroup,
    ): FragmentSendersPushplusBinding {
        return FragmentSendersPushplusBinding.inflate(inflater, container, false)
    }

    override fun initTitle(): TitleBar? {
        val titleBar = super.initTitle()!!.setImmersive(false)
        titleBar.setTitle(R.string.pushplus)
        return titleBar
    }

    override fun initViews() {
        if (senderId <= 0) {
            binding!!.composePushplus.setContent {
                PushplusContent(isNew = true, sender = null)
            }
            return
        }

        Core.sender.get(senderId).subscribe({ sender ->
            binding!!.composePushplus.setContent {
                PushplusContent(isNew = false, sender = sender)
            }
        }, { e ->
            e.printStackTrace()
            Log.e(TAG, "onError:$e")
        })
    }

    @OptIn(ExperimentalCupertinoApi::class)
    @Composable
    private fun PushplusContent(
        isNew: Boolean,
        sender: Sender?,
    ) {
        var name by remember { mutableStateOf(if (sender != null) sender.name else "") }
        var isEnabled by remember { mutableStateOf(if (sender != null) sender.status == 1 else true) }

        var settingVo by remember {
            mutableStateOf(
                if (sender != null) {
                    Gson().fromJson(sender.jsonSetting, PushplusSetting::class.java) ?: PushplusSetting()
                } else {
                    PushplusSetting()
                }
            )
        }

        var website by remember { mutableStateOf(settingVo.website) }
        var token by remember { mutableStateOf(settingVo.token) }
        var topic by remember { mutableStateOf(settingVo.topic) }
        var template by remember { mutableStateOf(settingVo.template) }
        var channel by remember { mutableStateOf(settingVo.channel) }
        var webhook by remember { mutableStateOf(settingVo.webhook) }
        var validTime by remember { mutableStateOf(settingVo.validTime) }
        var callbackUrl by remember { mutableStateOf(settingVo.callbackUrl) }
        var titleTemplate by remember { mutableStateOf(settingVo.titleTemplate) }

        var showPlusOptions by remember { mutableStateOf(website == getString(R.string.pushplus_plus)) }

        CupertinoTheme {
            CupertinoSurface(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // 名称 + 启用开关
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CupertinoText(
                            text = getString(R.string.sender_name_status),
                            style = CupertinoTheme.typography.body,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        BasicTextField(
                            value = name,
                            onValueChange = { newValue: String -> name = newValue },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        CupertinoSwitch(
                            checked = isEnabled,
                            onCheckedChange = { isEnabled = it },
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 网站选择
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        CupertinoText(
                            text = getString(R.string.pushplus_website),
                            style = CupertinoTheme.typography.body,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
                        ) {
                            val isPlus = website == getString(R.string.pushplus_plus)
                            CupertinoButton(
                                onClick = {
                                    website = getString(R.string.pushplus_plus)
                                    showPlusOptions = true
                                },
                                size = CupertinoButtonSize.Small,
                                colors = if (isPlus) {
                                    io.github.robinpcrd.cupertino.CupertinoButtonDefaults.filledButtonColors()
                                } else {
                                    io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors()
                                },
                            ) {
                                CupertinoText(text = getString(R.string.pushplus_plus))
                            }
                            val isHxtrip = website == getString(R.string.pushplus_hxtrip)
                            CupertinoButton(
                                onClick = {
                                    website = getString(R.string.pushplus_hxtrip)
                                    showPlusOptions = false
                                },
                                size = CupertinoButtonSize.Small,
                                colors = if (isHxtrip) {
                                    io.github.robinpcrd.cupertino.CupertinoButtonDefaults.filledButtonColors()
                                } else {
                                    io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors()
                                },
                            ) {
                                CupertinoText(text = getString(R.string.pushplus_hxtrip))
                            }
                        }
                    }

                    // Token
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        CupertinoText(
                            text = getString(R.string.pushplus_token),
                            style = CupertinoTheme.typography.body,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        BasicTextField(
                            value = token,
                            onValueChange = { newValue: String -> token = newValue },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                        )
                    }

                    // Topic 和 Template
                    if (showPlusOptions) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                            ) {
                                CupertinoText(
                                    text = getString(R.string.pushplus_topic),
                                    style = CupertinoTheme.typography.body,
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                BasicTextField(
                                    value = topic,
                                    onValueChange = { newValue: String -> topic = newValue },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                )
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(
                                modifier = Modifier.weight(1f),
                            ) {
                                CupertinoText(
                                    text = getString(R.string.pushplus_template),
                                    style = CupertinoTheme.typography.body,
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                BasicTextField(
                                    value = template,
                                    onValueChange = { newValue: String -> template = newValue },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                )
                            }
                        }
                    }

                    // Channel 和 Webhook
                    if (showPlusOptions) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                            ) {
                                CupertinoText(
                                    text = getString(R.string.pushplus_channel),
                                    style = CupertinoTheme.typography.body,
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                BasicTextField(
                                    value = channel,
                                    onValueChange = { newValue: String -> channel = newValue },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                )
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(
                                modifier = Modifier.weight(1f),
                            ) {
                                CupertinoText(
                                    text = getString(R.string.pushplus_webhook),
                                    style = CupertinoTheme.typography.body,
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                BasicTextField(
                                    value = webhook,
                                    onValueChange = { newValue: String -> webhook = newValue },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                )
                            }
                        }
                    }

                    // ValidTime 和 CallbackUrl
                    if (showPlusOptions) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                            ) {
                                CupertinoText(
                                    text = getString(R.string.pushplus_valid_time),
                                    style = CupertinoTheme.typography.body,
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                BasicTextField(
                                    value = validTime,
                                    onValueChange = { newValue: String -> validTime = newValue },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                )
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            Column(
                                modifier = Modifier.weight(1f),
                            ) {
                                CupertinoText(
                                    text = getString(R.string.pushplus_callback),
                                    style = CupertinoTheme.typography.body,
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                BasicTextField(
                                    value = callbackUrl,
                                    onValueChange = { newValue: String -> callbackUrl = newValue },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                )
                            }
                        }
                    }

                    // 标题模板
                    Spacer(modifier = Modifier.height(16.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CupertinoText(
                                text = getString(R.string.title_template),
                                style = CupertinoTheme.typography.body,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            CupertinoText(
                                text = getString(R.string.custom_template_tips),
                                style = CupertinoTheme.typography.caption1,
                                color = CupertinoTheme.colorScheme.secondaryLabel,
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        BasicTextField(
                            value = titleTemplate,
                            onValueChange = { newValue: String -> titleTemplate = newValue },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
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
                                if (senderId <= 0 || isClone) {
                                    popToBack()
                                } else {
                                    XToastUtils.info(getString(R.string.delete_sender_tips))
                                }
                            },
                            size = CupertinoButtonSize.Small,
                            colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.filledButtonColors(),
                        ) {
                            CupertinoText(text = if (senderId <= 0 || isClone) getString(R.string.discard) else getString(R.string.del))
                        }

                        CupertinoButton(
                            onClick = {
                                val nameVal = name.trim()
                                if (TextUtils.isEmpty(nameVal)) {
                                    XToastUtils.error(getString(R.string.invalid_name))
                                    return@CupertinoButton
                                }
                                val tokenVal = token.trim()
                                if (TextUtils.isEmpty(tokenVal)) {
                                    XToastUtils.error(getString(R.string.invalid_token))
                                    return@CupertinoButton
                                }

                                val status = if (isEnabled) 1 else 0
                                val newSetting = PushplusSetting(
                                    website = website,
                                    token = tokenVal,
                                    topic = topic.trim(),
                                    template = template.trim(),
                                    channel = channel.trim(),
                                    webhook = webhook.trim(),
                                    callbackUrl = callbackUrl.trim(),
                                    validTime = validTime.trim(),
                                    titleTemplate = titleTemplate.trim(),
                                )
                                val newSender = Sender(senderId, senderType, nameVal, Gson().toJson(newSetting), status)

                                scope.launch {
                                    if (isClone || senderId <= 0) {
                                        Core.sender.insert(newSender)
                                    } else {
                                        Core.sender.update(newSender)
                                    }
                                    XToastUtils.success(getString(R.string.tipSaveSuccess))
                                    popToBack()
                                }
                            },
                            size = CupertinoButtonSize.Small,
                            colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors(),
                        ) {
                            CupertinoText(text = getString(R.string.save))
                        }

                        CupertinoButton(
                            onClick = {
                                val nameVal = name.trim().takeIf { it.isNotEmpty() } ?: getString(R.string.test_sender_name)
                                val settingTest = PushplusSetting(
                                    website = website,
                                    token = token,
                                    topic = topic,
                                    template = template,
                                    channel = channel,
                                    webhook = webhook,
                                    callbackUrl = webhook,
                                    validTime = validTime,
                                    titleTemplate = titleTemplate,
                                )
                                val msgInfo = MsgInfo(
                                    "sms",
                                    getString(R.string.test_phone_num),
                                    String.format(getString(R.string.test_sender_sms), nameVal),
                                    Date(),
                                    getString(R.string.test_sim_info),
                                )
                                Thread {
                                    try {
                                        cn.ppps.forwarder.utils.sender.PushplusUtils.sendMsg(settingTest, msgInfo)
                                    } catch (e: Exception) {
                                        e.printStackTrace()
                                        Log.e(TAG, "onClick error:$e")
                                        LiveEventBus.get(EVENT_TOAST_ERROR, String::class.java).post(e.message.toString())
                                    }
                                    LiveEventBus.get(KEY_SENDER_TEST, String::class.java).post("finish")
                                }.start()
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
