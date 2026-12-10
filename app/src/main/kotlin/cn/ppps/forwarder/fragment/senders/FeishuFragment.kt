package cn.ppps.forwarder.fragment.senders

import android.text.TextUtils
import android.view.LayoutInflater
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
import cn.ppps.forwarder.databinding.FragmentSendersFeishuBinding
import cn.ppps.forwarder.database.entity.Sender
import cn.ppps.forwarder.entity.MsgInfo
import cn.ppps.forwarder.entity.setting.FeishuSetting
import cn.ppps.forwarder.utils.CommonUtils
import cn.ppps.forwarder.utils.EVENT_TOAST_ERROR
import cn.ppps.forwarder.utils.KEY_SENDER_TEST
import cn.ppps.forwarder.utils.Log
import cn.ppps.forwarder.utils.SettingUtils
import cn.ppps.forwarder.utils.XToastUtils
import com.google.gson.Gson
import com.google.gson.JsonParser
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

@Page(name = "飞书群机器人")
class FeishuFragment : BaseFragment<FragmentSendersFeishuBinding?>() {

    private val TAG: String = FeishuFragment::class.java.simpleName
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
    ): FragmentSendersFeishuBinding {
        return FragmentSendersFeishuBinding.inflate(inflater, container, false)
    }

    override fun initTitle(): TitleBar? {
        val titleBar = super.initTitle()!!.setImmersive(false)
        titleBar.setTitle(R.string.feishu)
        return titleBar
    }

    override fun initViews() {
        if (senderId <= 0) {
            binding!!.composeFeishu.setContent {
                FeishuContent(isNew = true, sender = null)
            }
            return
        }

        Core.sender.get(senderId).subscribe({ sender ->
            binding!!.composeFeishu.setContent {
                FeishuContent(isNew = false, sender = sender)
            }
        }, { e ->
            e.printStackTrace()
            Log.e(TAG, "onError:$e")
        })
    }

    @OptIn(ExperimentalCupertinoApi::class)
    @Composable
    private fun FeishuContent(
        isNew: Boolean,
        sender: Sender?,
    ) {
        var name by remember { mutableStateOf(if (sender != null) sender.name else "") }
        var isEnabled by remember { mutableStateOf(if (sender != null) sender.status == 1 else true) }

        var settingVo by remember {
            mutableStateOf(
                if (sender != null) {
                    Gson().fromJson(sender.jsonSetting, FeishuSetting::class.java) ?: FeishuSetting()
                } else {
                    FeishuSetting()
                }
            )
        }

        var webhook by remember { mutableStateOf(settingVo.webhook) }
        var secret by remember { mutableStateOf(settingVo.secret) }
        var atAll by remember { mutableStateOf(settingVo.atAll) }
        var atOpenIds by remember { mutableStateOf(settingVo.atOpenIds) }
        var msgType by remember { mutableStateOf(settingVo.msgType) }
        var titleTemplate by remember { mutableStateOf(settingVo.titleTemplate) }
        var messageCard by remember { mutableStateOf(settingVo.messageCard) }

        var countDownSeconds by remember { mutableStateOf(0) }
        var showDeleteConfirm by remember { mutableStateOf(false) }

        val showAtOpenIds = !atAll
        val showInteractive = msgType == "interactive"

        // 测试完成后重置倒计时
        androidx.compose.runtime.LaunchedEffect(Unit) {
            val disposable = LiveEventBus.get(KEY_SENDER_TEST, String::class.java).observeForever {
                if (it == "finish") {
                    countDownSeconds = 0
                }
            }
        }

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

                    // webhook
                    fieldRow(label = getString(R.string.feishu_webhook), value = webhook, onChange = { webhook = it })

                    Spacer(modifier = Modifier.height(16.dp))

                    // secret
                    fieldRow(label = getString(R.string.feishu_secret), value = secret, onChange = { secret = it })

                    Spacer(modifier = Modifier.height(16.dp))

                    // @所有人 + @指定人
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CupertinoText(
                            text = getString(R.string.is_at_all),
                            style = CupertinoTheme.typography.body,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        CupertinoSwitch(
                            checked = atAll,
                            onCheckedChange = {
                                atAll = it
                                if (it) atOpenIds = ""
                            },
                        )
                    }

                    if (showAtOpenIds) {
                        Spacer(modifier = Modifier.height(16.dp))
                        fieldRow(
                            label = getString(R.string.specified_member),
                            value = atOpenIds,
                            onChange = { atOpenIds = it },
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 消息类型
                    selectableGroup(
                        label = getString(R.string.feishu_msg_type),
                        entries = listOf(
                            Pair("interactive", getString(R.string.feishu_msg_type_interactive)),
                            Pair("text", getString(R.string.feishu_msg_type_text)),
                        ),
                        selected = msgType,
                        onSelect = { msgType = it },
                    )

                    if (showInteractive) {
                        Spacer(modifier = Modifier.height(16.dp))
                        // 标题模板
                        fieldRow(
                            label = getString(R.string.title_template),
                            value = titleTemplate,
                            onChange = { titleTemplate = it },
                        )

                        Spacer(modifier = Modifier.height(16.dp))
                        // 消息卡片
                        fieldRow(
                            label = getString(R.string.feishu_msg_type_interactive_message_card),
                            value = messageCard,
                            onChange = { messageCard = it },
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
                        if (senderId > 0 && !isClone && !showDeleteConfirm) {
                            CupertinoButton(
                                onClick = { showDeleteConfirm = true },
                                size = CupertinoButtonSize.Small,
                                colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.filledButtonColors(),
                            ) {
                                CupertinoText(text = getString(R.string.del))
                            }
                        } else if (showDeleteConfirm) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
                            ) {
                                CupertinoButton(
                                    onClick = {
                                        scope.launch {
                                            Core.sender.delete(senderId)
                                            XToastUtils.success(getString(R.string.delete_sender_toast))
                                            popToBack()
                                        }
                                    },
                                    size = CupertinoButtonSize.Small,
                                    colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.filledButtonColors(),
                                ) {
                                    CupertinoText(text = getString(R.string.lab_yes))
                                }
                                CupertinoButton(
                                    onClick = { showDeleteConfirm = false },
                                    size = CupertinoButtonSize.Small,
                                    colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors(),
                                ) {
                                    CupertinoText(text = getString(R.string.lab_no))
                                }
                            }
                        } else {
                            CupertinoButton(
                                onClick = { popToBack() },
                                size = CupertinoButtonSize.Small,
                                colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.filledButtonColors(),
                            ) {
                                CupertinoText(text = getString(R.string.discard))
                            }
                        }

                        CupertinoButton(
                            onClick = {
                                val nameVal = name.trim()
                                if (TextUtils.isEmpty(nameVal)) {
                                    XToastUtils.error(getString(R.string.invalid_name))
                                    return@CupertinoButton
                                }
                                val webhookVal = webhook.trim()
                                if (!CommonUtils.checkUrl(webhookVal, false)) {
                                    XToastUtils.error(getString(R.string.invalid_webhook))
                                    return@CupertinoButton
                                }
                                val atOpenIdsVal = atOpenIds.trim()
                                val titleVal = titleTemplate.trim()
                                val cardVal = messageCard.trim()
                                if (showInteractive) {
                                    try {
                                        JsonParser.parseString(cardVal)
                                    } catch (e: Exception) {
                                        XToastUtils.error(getString(R.string.invalid_message_card))
                                        return@CupertinoButton
                                    }
                                }

                                val newSetting = FeishuSetting(
                                    webhookVal, secret.trim(), msgType, titleVal, cardVal, atAll, atOpenIdsVal,
                                )
                                val status = if (isEnabled) 1 else 0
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
                                countDownSeconds = SettingUtils.requestTimeout
                                val nameVal = name.trim().takeIf { it.isNotEmpty() } ?: getString(R.string.test_sender_name)
                                val settingVo = FeishuSetting(
                                    webhook, secret, msgType, titleTemplate, messageCard, atAll, atOpenIds,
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
                                        cn.ppps.forwarder.utils.sender.FeishuUtils.sendMsg(settingVo, msgInfo)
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
                            CupertinoText(text = if (countDownSeconds > 0) getString(R.string.seconds_n, countDownSeconds) else getString(R.string.test))
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun fieldRow(
        label: String,
        value: String,
        onChange: (String) -> Unit,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        ) {
            CupertinoText(
                text = label,
                style = CupertinoTheme.typography.body,
            )
            Spacer(modifier = Modifier.height(8.dp))
            BasicTextField(
                value = value,
                onValueChange = onChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
        }
    }

    @Composable
    private fun selectableGroup(
        label: String,
        entries: List<Pair<String, String>>,
        selected: String,
        onSelect: (String) -> Unit,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        ) {
            CupertinoText(
                text = label,
                style = CupertinoTheme.typography.body,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
            ) {
                entries.forEach { (key, labelText) ->
                    val isSelected = selected == key
                    CupertinoButton(
                        onClick = { onSelect(key) },
                        size = CupertinoButtonSize.Small,
                        colors = if (isSelected) {
                            io.github.robinpcrd.cupertino.CupertinoButtonDefaults.filledButtonColors()
                        } else {
                            io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors()
                        },
                    ) {
                        CupertinoText(text = labelText)
                    }
                }
            }
        }
    }
}
