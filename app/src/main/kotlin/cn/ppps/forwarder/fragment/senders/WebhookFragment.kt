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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cn.ppps.forwarder.R
import cn.ppps.forwarder.core.BaseFragment
import cn.ppps.forwarder.core.Core
import cn.ppps.forwarder.databinding.FragmentSendersWebhookBinding
import cn.ppps.forwarder.database.entity.Sender
import cn.ppps.forwarder.entity.MsgInfo
import cn.ppps.forwarder.entity.setting.WebhookSetting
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
import java.net.Proxy
import java.util.Date

@Page(name = "Webhook")
class WebhookFragment : BaseFragment<FragmentSendersWebhookBinding?>() {

    private val TAG: String = WebhookFragment::class.java.simpleName
    private val scope = CoroutineScope(Dispatchers.Main)

    private data class HeaderItem(var key: String, var value: String)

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
    ): FragmentSendersWebhookBinding {
        return FragmentSendersWebhookBinding.inflate(inflater, container, false)
    }

    override fun initTitle(): TitleBar? {
        val titleBar = super.initTitle()!!.setImmersive(false)
        titleBar.setTitle(R.string.webhook)
        return titleBar
    }

    override fun initViews() {
        if (senderId <= 0) {
            binding!!.composeWebhook.setContent {
                WebhookContent(isNew = true, sender = null)
            }
            return
        }

        Core.sender.get(senderId).subscribe({ sender ->
            binding!!.composeWebhook.setContent {
                WebhookContent(isNew = false, sender = sender)
            }
        }, { e ->
            e.printStackTrace()
            Log.e(TAG, "onError:$e")
        })
    }

    @OptIn(ExperimentalCupertinoApi::class)
    @Composable
    private fun WebhookContent(
        isNew: Boolean,
        sender: Sender?,
    ) {
        var name by remember { mutableStateOf(if (sender != null) sender.name else "") }
        var isEnabled by remember { mutableStateOf(if (sender != null) sender.status == 1 else true) }

        var settingVo by remember {
            mutableStateOf(
                if (sender != null) {
                    Gson().fromJson(sender.jsonSetting, WebhookSetting::class.java) ?: WebhookSetting()
                } else {
                    WebhookSetting()
                }
            )
        }

        var method by remember { mutableStateOf(settingVo.method) }
        var webServer by remember { mutableStateOf(settingVo.webServer) }
        var secret by remember { mutableStateOf(settingVo.secret) }
        var response by remember { mutableStateOf(settingVo.response) }
        var webParams by remember { mutableStateOf(settingVo.webParams) }
        val headers = remember {
            mutableStateListOf<HeaderItem>().apply {
                addAll(settingVo.headers.entries.map { HeaderItem(it.key, it.value) })
            }
        }
        var proxyType by remember { mutableStateOf(settingVo.proxyType) }
        var proxyHost by remember { mutableStateOf(settingVo.proxyHost) }
        var proxyPort by remember { mutableStateOf(settingVo.proxyPort) }
        var proxyAuthenticator by remember { mutableStateOf(settingVo.proxyAuthenticator) }
        var proxyUsername by remember { mutableStateOf(settingVo.proxyUsername) }
        var proxyPassword by remember { mutableStateOf(settingVo.proxyPassword) }

        var countDownSeconds by remember { mutableStateOf(0) }
        var showDeleteConfirm by remember { mutableStateOf(false) }

        val showProxy = proxyType != Proxy.Type.DIRECT
        val showProxyAuth = showProxy && proxyAuthenticator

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

                    // 请求方法
                    selectableGroup(
                        label = "请求方法",
                        entries = listOf(
                            Pair("GET", "GET"),
                            Pair("POST", "POST"),
                            Pair("PUT", "PUT"),
                            Pair("PATCH", "PATCH"),
                        ),
                        selected = method,
                        onSelect = { method = it },
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Webhook Server
                    fieldRow(label = getString(R.string.webhook_server), value = webServer, onChange = { webServer = it })

                    Spacer(modifier = Modifier.height(16.dp))

                    // Secret
                    fieldRow(label = getString(R.string.webhook_secret), value = secret, onChange = { secret = it })

                    Spacer(modifier = Modifier.height(16.dp))

                    // 响应关键字
                    fieldRow(label = "成功应答关键字", value = response, onChange = { response = it })

                    Spacer(modifier = Modifier.height(16.dp))

                    // 消息模板
                    fieldRow(label = getString(R.string.webhook_params), value = webParams, onChange = { webParams = it })

                    Spacer(modifier = Modifier.height(16.dp))

                    // Headers 动态列表
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    ) {
                        CupertinoText(
                            text = "HTTP Headers",
                            style = CupertinoTheme.typography.body,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            headers.forEachIndexed { index, item ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    BasicTextField(
                                        value = item.key,
                                        onValueChange = { item.key = it },
                                        modifier = Modifier.weight(1f),
                                        singleLine = true,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    BasicTextField(
                                        value = item.value,
                                        onValueChange = { item.value = it },
                                        modifier = Modifier.weight(1f),
                                        singleLine = true,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    CupertinoButton(
                                        onClick = { headers.removeAt(index) },
                                        size = CupertinoButtonSize.Small,
                                        colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors(),
                                    ) {
                                        CupertinoText(text = "×")
                                    }
                                }
                            }
                            CupertinoButton(
                                onClick = { headers.add(HeaderItem("", "")) },
                                size = CupertinoButtonSize.Small,
                                colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors(),
                            ) {
                                CupertinoText(text = "添加 Header")
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 代理类型
                    selectableGroup(
                        label = "代理类型",
                        entries = listOf(
                            Pair("DIRECT", "直连"),
                            Pair("HTTP", "HTTP"),
                            Pair("SOCKS", "SOCKS"),
                        ),
                        selected = proxyType.toString(),
                        onSelect = { proxyType = Proxy.Type.valueOf(it) },
                    )

                    if (showProxy) {
                        Spacer(modifier = Modifier.height(16.dp))
                        // 代理主机
                        fieldRow(label = "代理主机", value = proxyHost, onChange = { proxyHost = it })
                        Spacer(modifier = Modifier.height(16.dp))
                        // 代理端口
                        fieldRow(label = "代理端口", value = proxyPort, onChange = { proxyPort = it })

                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CupertinoText(
                                text = "代理身份验证",
                                style = CupertinoTheme.typography.body,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            CupertinoSwitch(
                                checked = proxyAuthenticator,
                                onCheckedChange = { proxyAuthenticator = it },
                            )
                        }

                        if (showProxyAuth) {
                            Spacer(modifier = Modifier.height(16.dp))
                            fieldRow(label = "用户名", value = proxyUsername, onChange = { proxyUsername = it })
                            Spacer(modifier = Modifier.height(16.dp))
                            fieldRow(label = "密码", value = proxyPassword, onChange = { proxyPassword = it })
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
                                val webServerVal = webServer.trim()
                                if (!CommonUtils.checkUrl(webServerVal, false)) {
                                    XToastUtils.error(getString(R.string.invalid_webserver))
                                    return@CupertinoButton
                                }
                                val proxyTypeVal = proxyType
                                if (proxyTypeVal != Proxy.Type.DIRECT &&
                                    (TextUtils.isEmpty(proxyHost.trim()) || TextUtils.isEmpty(proxyPort.trim()))) {
                                    XToastUtils.error(getString(R.string.invalid_host_or_port))
                                    return@CupertinoButton
                                }
                                if (proxyAuthenticator &&
                                    TextUtils.isEmpty(proxyUsername.trim()) &&
                                    TextUtils.isEmpty(proxyPassword.trim())) {
                                    XToastUtils.error(getString(R.string.invalid_username_or_password))
                                    return@CupertinoButton
                                }

                                val headerMap = headers.filter { it.key.isNotBlank() }.associate { it.key to it.value }
                                val newSetting = WebhookSetting(
                                    method, webServerVal, secret.trim(), response.trim(), webParams.trim(),
                                    headerMap, proxyTypeVal, proxyHost.trim(), proxyPort.trim(),
                                    proxyAuthenticator, proxyUsername.trim(), proxyPassword.trim(),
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
                                val headerMap = headers.filter { it.key.isNotBlank() }.associate { it.key to it.value }
                                val settingVo = WebhookSetting(
                                    method, webServer, secret, response, webParams,
                                    headerMap, proxyType, proxyHost, proxyPort,
                                    proxyAuthenticator, proxyUsername, proxyPassword,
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
                                        cn.ppps.forwarder.utils.sender.WebhookUtils.sendMsg(settingVo, msgInfo)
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
                    val isSelected = key.toString() == selected
                    CupertinoButton(
                        onClick = { onSelect(key.toString()) },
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
