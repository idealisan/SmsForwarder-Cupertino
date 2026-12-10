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
import cn.ppps.forwarder.databinding.FragmentSendersSocketBinding
import cn.ppps.forwarder.database.entity.Sender
import cn.ppps.forwarder.entity.MsgInfo
import cn.ppps.forwarder.entity.setting.SocketSetting
import cn.ppps.forwarder.utils.CommonUtils
import cn.ppps.forwarder.utils.EVENT_TOAST_ERROR
import cn.ppps.forwarder.utils.KEY_SENDER_TEST
import cn.ppps.forwarder.utils.Log
import cn.ppps.forwarder.utils.SettingUtils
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

@Page(name = "Socket")
class SocketFragment : BaseFragment<FragmentSendersSocketBinding?>() {

    private val TAG: String = SocketFragment::class.java.simpleName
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
    ): FragmentSendersSocketBinding {
        return FragmentSendersSocketBinding.inflate(inflater, container, false)
    }

    override fun initTitle(): TitleBar? {
        val titleBar = super.initTitle()!!.setImmersive(false)
        titleBar.setTitle(R.string.socket)
        return titleBar
    }

    override fun initViews() {
        if (senderId <= 0) {
            binding!!.composeSocket.setContent {
                SocketContent(isNew = true, sender = null)
            }
            return
        }

        Core.sender.get(senderId).subscribe({ sender ->
            binding!!.composeSocket.setContent {
                SocketContent(isNew = false, sender = sender)
            }
        }, { e ->
            e.printStackTrace()
            Log.e(TAG, "onError:$e")
        })
    }

    @OptIn(ExperimentalCupertinoApi::class)
    @Composable
    private fun SocketContent(
        isNew: Boolean,
        sender: Sender?,
    ) {
        var name by remember { mutableStateOf(if (sender != null) sender.name else "") }
        var isEnabled by remember { mutableStateOf(if (sender != null) sender.status == 1 else true) }

        var settingVo by remember {
            mutableStateOf(
                if (sender != null) {
                    Gson().fromJson(sender.jsonSetting, SocketSetting::class.java) ?: SocketSetting()
                } else {
                    SocketSetting()
                }
            )
        }

        var method by remember { mutableStateOf(settingVo.method) }
        var address by remember { mutableStateOf(settingVo.address) }
        var portStr by remember { mutableStateOf(settingVo.port.toString()) }
        var msgTemplate by remember { mutableStateOf(settingVo.msgTemplate) }
        var secret by remember { mutableStateOf(settingVo.secret) }
        var response by remember { mutableStateOf(settingVo.response) }
        var username by remember { mutableStateOf(settingVo.username) }
        var password by remember { mutableStateOf(settingVo.password) }
        var inCharset by remember { mutableStateOf(settingVo.inCharset) }
        var outCharset by remember { mutableStateOf(settingVo.outCharset) }
        var inMessageTopic by remember { mutableStateOf(settingVo.inMessageTopic) }
        var outMessageTopic by remember { mutableStateOf(settingVo.outMessageTopic) }
        var uriType by remember { mutableStateOf(settingVo.uriType) }
        var path by remember { mutableStateOf(settingVo.path) }
        var clientId by remember { mutableStateOf(settingVo.clientId) }
        var qos by remember { mutableStateOf(settingVo.qos.toString()) }
        var retained by remember { mutableStateOf(settingVo.retained) }

        var countDownSeconds by remember { mutableStateOf(0) }
        var showDeleteConfirm by remember { mutableStateOf(false) }

        val isMqtt = method == "MQTT"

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

                    // 通信方式
                    selectableGroup(
                        label = "通信方式",
                        entries = listOf(
                            Pair("MQTT", "MQTT"),
                            Pair("TCP", "TCP"),
                            Pair("UDP", "UDP"),
                        ),
                        selected = method,
                        onSelect = { method = it },
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // 地址
                    fieldRow(label = "地址", value = address, onChange = { address = it })

                    Spacer(modifier = Modifier.height(16.dp))

                    // 端口
                    fieldRow(label = "端口", value = portStr, onChange = { portStr = it })

                    Spacer(modifier = Modifier.height(16.dp))

                    // 消息模板
                    fieldRow(label = "消息模板", value = msgTemplate, onChange = { msgTemplate = it })

                    Spacer(modifier = Modifier.height(16.dp))

                    // 签名密钥
                    fieldRow(label = "签名密钥", value = secret, onChange = { secret = it })

                    Spacer(modifier = Modifier.height(16.dp))

                    // 应答关键字
                    fieldRow(label = "应答关键字", value = response, onChange = { response = it })

                    Spacer(modifier = Modifier.height(16.dp))

                    // 用户名
                    fieldRow(label = "用户名", value = username, onChange = { username = it })

                    Spacer(modifier = Modifier.height(16.dp))

                    // 密码
                    fieldRow(label = "密码", value = password, onChange = { password = it })

                    if (isMqtt) {
                        Spacer(modifier = Modifier.height(16.dp))
                        // 输入编码
                        fieldRow(label = "输入编码", value = inCharset, onChange = { inCharset = it })

                        Spacer(modifier = Modifier.height(16.dp))
                        // 输出编码
                        fieldRow(label = "输出编码", value = outCharset, onChange = { outCharset = it })

                        Spacer(modifier = Modifier.height(16.dp))
                        // 输入主题
                        fieldRow(label = "输入主题", value = inMessageTopic, onChange = { inMessageTopic = it })

                        Spacer(modifier = Modifier.height(16.dp))
                        // 输出主题
                        fieldRow(label = "输出主题", value = outMessageTopic, onChange = { outMessageTopic = it })

                        Spacer(modifier = Modifier.height(16.dp))
                        // URI 类型
                        selectableGroup(
                            label = "通信方式",
                            entries = listOf(
                                Pair("tcp", "tcp"),
                                Pair("ssl", "ssl"),
                            ),
                            selected = uriType,
                            onSelect = { uriType = it },
                        )

                        Spacer(modifier = Modifier.height(16.dp))
                        // 路径
                        fieldRow(label = "通信路径", value = path, onChange = { path = it })

                        Spacer(modifier = Modifier.height(16.dp))
                        // 客户端 ID
                        fieldRow(label = "客户端 ID", value = clientId, onChange = { clientId = it })

                        Spacer(modifier = Modifier.height(16.dp))
                        // QoS
                        selectableGroup(
                            label = "QoS",
                            entries = listOf(
                                Pair("0", "0"),
                                Pair("1", "1"),
                                Pair("2", "2"),
                            ),
                            selected = qos,
                            onSelect = { qos = it },
                        )

                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CupertinoText(
                                text = "保留消息",
                                style = CupertinoTheme.typography.body,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            CupertinoSwitch(
                                checked = retained,
                                onCheckedChange = { retained = it },
                            )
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
                                val addressVal = address.trim()
                                if (CommonUtils.checkIP(addressVal) == "Neither" && !CommonUtils.checkDomain(addressVal)) {
                                    XToastUtils.error(getString(R.string.invalid_ip))
                                    return@CupertinoButton
                                }
                                val portVal = portStr.trim()
                                if (!CommonUtils.checkPort(portVal)) {
                                    XToastUtils.error(getString(R.string.invalid_port))
                                    return@CupertinoButton
                                }
                                val portInt = portVal.toIntOrNull() ?: 0
                                if (isMqtt && (TextUtils.isEmpty(inMessageTopic.trim()) || TextUtils.isEmpty(outMessageTopic.trim()))) {
                                    XToastUtils.error(getString(R.string.invalid_mqtt_message_topic))
                                    return@CupertinoButton
                                }

                                val newSetting = SocketSetting(
                                    method, addressVal, portInt, msgTemplate.trim(), secret.trim(), response.trim(),
                                    username.trim(), password.trim(), inCharset.trim(), outCharset.trim(),
                                    inMessageTopic.trim(), outMessageTopic.trim(), uriType, path.trim(), clientId.trim(),
                                    qos.toIntOrNull() ?: 0, retained,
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
                                val portInt = portStr.toIntOrNull() ?: 0
                                val settingVo = SocketSetting(
                                    method, address, portInt, msgTemplate, secret, response,
                                    username, password, inCharset, outCharset,
                                    inMessageTopic, outMessageTopic, uriType, path, clientId,
                                    qos.toIntOrNull() ?: 0, retained,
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
                                        cn.ppps.forwarder.utils.sender.SocketUtils.sendMsg(settingVo, msgInfo)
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
                    val isSelected = key == selected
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
