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
import cn.ppps.forwarder.databinding.FragmentSendersEmailBinding
import cn.ppps.forwarder.database.entity.Sender
import cn.ppps.forwarder.entity.MsgInfo
import cn.ppps.forwarder.entity.setting.EmailSetting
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
import com.xuexiang.xutil.resource.ResUtils.getStringArray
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

@Page(name = "Email")
class EmailFragment : BaseFragment<FragmentSendersEmailBinding?>() {

    private val TAG: String = EmailFragment::class.java.simpleName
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
    ): FragmentSendersEmailBinding {
        return FragmentSendersEmailBinding.inflate(inflater, container, false)
    }

    override fun initTitle(): TitleBar? {
        val titleBar = super.initTitle()!!.setImmersive(false)
        titleBar.setTitle(R.string.email)
        return titleBar
    }

    override fun initViews() {
        if (senderId <= 0) {
            binding!!.composeEmail.setContent {
                EmailContent(isNew = true, sender = null)
            }
            return
        }

        Core.sender.get(senderId).subscribe({ sender ->
            binding!!.composeEmail.setContent {
                EmailContent(isNew = false, sender = sender)
            }
        }, { e ->
            e.printStackTrace()
            Log.e(TAG, "onError:$e")
        })
    }

    @OptIn(ExperimentalCupertinoApi::class)
    @Composable
    private fun EmailContent(
        isNew: Boolean,
        sender: Sender?,
    ) {
        var name by remember { mutableStateOf(if (sender != null) sender.name else "") }
        var isEnabled by remember { mutableStateOf(if (sender != null) sender.status == 1 else true) }

        var settingVo by remember {
            mutableStateOf(
                if (sender != null) {
                    Gson().fromJson(sender.jsonSetting, EmailSetting::class.java) ?: EmailSetting()
                } else {
                    EmailSetting()
                }
            )
        }

        var mailType by remember { mutableStateOf(settingVo.mailType) }
        var fromEmail by remember { mutableStateOf(settingVo.fromEmail) }
        var pwd by remember { mutableStateOf(settingVo.pwd) }
        var nickname by remember { mutableStateOf(settingVo.fromEmailAlias) }
        var host by remember { mutableStateOf(settingVo.host) }
        var port by remember { mutableStateOf(settingVo.port) }
        var ssl by remember { mutableStateOf(settingVo.ssl) }
        var startTls by remember { mutableStateOf(settingVo.startTls) }
        var title by remember { mutableStateOf(settingVo.title) }
        var encryptionProtocol by remember { mutableStateOf(settingVo.encryptionProtocol) }
        var senderKeystore by remember { mutableStateOf(settingVo.keystore) }
        var senderPassword by remember { mutableStateOf(settingVo.password) }
        var openKeychainSignKeyId by remember { mutableStateOf(settingVo.openKeychainSignKeyId) }
        var openKeychainSignKeyDesc by remember { mutableStateOf(settingVo.openKeychainSignKeyDesc) }

        // 收件人列表（使用 mutableStateOf 避免 MutableStateList 类型推断问题）
        var recipients by remember {
            val initial = mutableListOf<RecipientItem>()
            if (sender != null) {
                val sv = Gson().fromJson(sender.jsonSetting, EmailSetting::class.java)
                if (sv != null && sv.recipients.isNotEmpty()) {
                    initial.addAll(sv.recipients.entries.map { RecipientItem(it.key, it.value.first, it.value.second) })
                } else if (sv != null && sv.toEmail.isNotEmpty()) {
                    sv.toEmail.split(",").filter { it.isNotBlank() }.forEach {
                        initial.add(RecipientItem(it.trim(), "", ""))
                    }
                }
            }
            mutableStateOf(initial.toList())
        }

        var countDownSeconds by remember { mutableStateOf(0) }
        var showDeleteConfirm by remember { mutableStateOf(false) }

        val isOtherMailType = mailType == getString(R.string.other_mail_type)
        val showSenderKeystore = encryptionProtocol != "Plain" && encryptionProtocol != "OpenKeychain"
        val showOpenKeychain = encryptionProtocol == "OpenKeychain"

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

                    // 邮箱类型（下拉选择）
                    mailTypeDropdown(
                        label = "邮箱类型",
                        selected = mailType,
                        onSelect = { mailType = it },
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // 发件邮箱
                    fieldRow(label = getString(R.string.email_account), value = fromEmail, onChange = { fromEmail = it })

                    Spacer(modifier = Modifier.height(16.dp))

                    // 登录密码
                    fieldRow(label = "登录密码", value = pwd, onChange = { pwd = it })

                    Spacer(modifier = Modifier.height(16.dp))

                    // 发件邮箱别名
                    fieldRow(label = "发件邮箱别名", value = nickname, onChange = { nickname = it })

                    if (isOtherMailType) {
                        Spacer(modifier = Modifier.height(16.dp))
                        // SMTP 主机
                        fieldRow(label = "SMTP 主机", value = host, onChange = { host = it })

                        Spacer(modifier = Modifier.height(16.dp))
                        // SMTP 端口
                        fieldRow(label = "SMTP 端口", value = port, onChange = { port = it })

                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CupertinoText(
                                text = "SSL",
                                style = CupertinoTheme.typography.body,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            CupertinoSwitch(
                                checked = ssl,
                                onCheckedChange = { ssl = it },
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CupertinoText(
                                text = "StartTLS",
                                style = CupertinoTheme.typography.body,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            CupertinoSwitch(
                                checked = startTls,
                                onCheckedChange = { startTls = it },
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 标题模板
                    fieldRow(label = getString(R.string.title_template), value = title, onChange = { title = it })

                    Spacer(modifier = Modifier.height(16.dp))

                    // 加密协议
                    encryptionProtocolDropdown(
                        label = "加密协议",
                        selected = encryptionProtocol,
                        onSelect = { encryptionProtocol = it },
                    )

                    if (showSenderKeystore) {
                        Spacer(modifier = Modifier.height(16.dp))
                        val keystoreLabel = when (encryptionProtocol) {
                            "S/MIME" -> "发件人 S/MIME 签名私钥（可选）"
                            "OpenPGP" -> "发件人 OpenPGP 签名私钥（可选）"
                            else -> "发件人签名私钥（可选）"
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CupertinoText(
                                text = keystoreLabel,
                                style = CupertinoTheme.typography.body,
                                modifier = Modifier.weight(1f),
                            )
                            CupertinoButton(
                                onClick = {
                                    XToastUtils.info("证书选择需在原生页面中操作")
                                },
                                size = CupertinoButtonSize.Small,
                                colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors(),
                            ) {
                                CupertinoText(text = "选择证书")
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        BasicTextField(
                            value = senderKeystore,
                            onValueChange = { senderKeystore = it },
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            singleLine = true,
                        )

                        Spacer(modifier = Modifier.height(16.dp))
                        // 发件人密码
                        fieldRow(label = "发件人签名密码", value = senderPassword, onChange = { senderPassword = it })
                    }

                    if (showOpenKeychain) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CupertinoText(
                                text = "OpenKeychain 签名密钥：${if (openKeychainSignKeyId == 0L) "未选择" else openKeychainSignKeyDesc.ifEmpty { "0x${java.lang.Long.toHexString(openKeychainSignKeyId).uppercase()}" }}",
                                style = CupertinoTheme.typography.body,
                                modifier = Modifier.weight(1f),
                            )
                            CupertinoButton(
                                onClick = {
                                    XToastUtils.info("OpenKeychain 选择器需在原生页面中操作")
                                },
                                size = CupertinoButtonSize.Small,
                                colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors(),
                            ) {
                                CupertinoText(text = "选择密钥")
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 收件人列表
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    ) {
                        val recipientLabel = when (encryptionProtocol) {
                            "S/MIME" -> getString(R.string.email_to_smime)
                            "OpenPGP" -> getString(R.string.email_to_openpgp)
                            "OpenKeychain" -> getString(R.string.email_to_openkeychain)
                            else -> getString(R.string.email_to)
                        }
                        CupertinoText(
                            text = recipientLabel,
                            style = CupertinoTheme.typography.body,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        recipients.forEachIndexed { index, item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                BasicTextField(
                                    value = item.email,
                                    onValueChange = { newEmail ->
                                        recipients = recipients.toMutableList().apply {
                                            set(index, item.copy(email = newEmail))
                                        }
                                    },
                                    modifier = Modifier.weight(2f),
                                    singleLine = true,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                if (encryptionProtocol != "Plain" && encryptionProtocol != "OpenKeychain") {
                                    BasicTextField(
                                        value = item.keystore,
                                        onValueChange = { newKeystore ->
                                            recipients = recipients.toMutableList().apply {
                                                set(index, item.copy(keystore = newKeystore))
                                            }
                                        },
                                        modifier = Modifier.weight(2f),
                                        singleLine = true,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                }
                                CupertinoButton(
                                    onClick = {
                                        recipients = recipients.toMutableList().apply {
                                            removeAt(index)
                                        }
                                    },
                                    size = CupertinoButtonSize.Small,
                                    colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors(),
                                ) {
                                    CupertinoText(text = "×")
                                }
                            }
                        }
                        CupertinoButton(
                            onClick = {
                                recipients = recipients + listOf(RecipientItem("", "", ""))
                            },
                            size = CupertinoButtonSize.Small,
                            colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors(),
                        ) {
                            CupertinoText(text = "添加收件人")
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
                            onClick = saveBtn@ {
                                val nameVal = name.trim()
                                if (TextUtils.isEmpty(nameVal)) {
                                    XToastUtils.error(getString(R.string.invalid_name))
                                    return@saveBtn
                                }
                                val fromEmailVal = fromEmail.trim()
                                val pwdVal = pwd.trim()
                                val recipientList = recipients.filter { item: RecipientItem -> item.email.isNotBlank() }
                                if (TextUtils.isEmpty(fromEmailVal) || TextUtils.isEmpty(pwdVal) || recipientList.isEmpty()) {
                                    XToastUtils.error(getString(R.string.invalid_email))
                                    return@saveBtn
                                }
                                recipientList.forEach { item: RecipientItem ->
                                    if (!CommonUtils.checkEmail(item.email)) {
                                        XToastUtils.error(String.format(getString(R.string.invalid_recipient_email), item.email))
                                        return@saveBtn
                                    }
                                }
                                if (isOtherMailType && (TextUtils.isEmpty(host.trim()) || TextUtils.isEmpty(port.trim()))) {
                                    XToastUtils.error(getString(R.string.invalid_email_server))
                                    return@saveBtn
                                }

                                val recipientMap = mutableMapOf<String, Pair<String, String>>()
                                recipientList.forEach { item: RecipientItem ->
                                    recipientMap[item.email] = Pair(item.keystore, item.password)
                                }
                                val newSetting = EmailSetting(
                                    mailType, fromEmailVal, pwdVal, nickname.trim(), host.trim(), port.trim(),
                                    ssl, startTls, title.trim(), recipientMap, "", senderKeystore.trim(),
                                    senderPassword.trim(), encryptionProtocol, nickname.trim(),
                                    openKeychainSignKeyId, openKeychainSignKeyDesc,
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
                            onClick = testBtn@ {
                                countDownSeconds = SettingUtils.requestTimeout
                                val nameVal = name.trim().takeIf { it.isNotEmpty() } ?: getString(R.string.test_sender_name)
                                val recipientList = recipients.filter { item: RecipientItem -> item.email.isNotBlank() }
                                val recipientMap = mutableMapOf<String, Pair<String, String>>()
                                recipientList.forEach { item: RecipientItem ->
                                    recipientMap[item.email] = Pair(item.keystore, item.password)
                                }
                                val settingVo = EmailSetting(
                                    mailType, fromEmail, pwd, nickname, host, port, ssl, startTls, title,
                                    recipientMap, "", senderKeystore, senderPassword,
                                    encryptionProtocol, nickname, openKeychainSignKeyId, openKeychainSignKeyDesc,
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
                                        cn.ppps.forwarder.utils.sender.EmailUtils.sendMsg(settingVo, msgInfo)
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
    private fun mailTypeDropdown(
        label: String,
        selected: String,
        onSelect: (String) -> Unit,
    ) {
        var expanded by remember { mutableStateOf(false) }
        val mailTypeArray = getStringArray(R.array.MailType)

        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        ) {
            CupertinoText(
                text = label,
                style = CupertinoTheme.typography.body,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CupertinoText(
                    text = selected,
                    style = CupertinoTheme.typography.body,
                    modifier = Modifier.weight(1f),
                )
                CupertinoButton(
                    onClick = { expanded = !expanded },
                    size = CupertinoButtonSize.Small,
                    colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors(),
                ) {
                    CupertinoText(text = if (expanded) "▲" else "▼")
                }
            }
            if (expanded) {
                Spacer(modifier = Modifier.height(8.dp))
                Column {
                    mailTypeArray.forEach { mt ->
                        CupertinoButton(
                            onClick = {
                                onSelect(mt)
                                expanded = false
                            },
                            size = CupertinoButtonSize.Small,
                            colors = if (mt == selected) {
                                io.github.robinpcrd.cupertino.CupertinoButtonDefaults.filledButtonColors()
                            } else {
                                io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors()
                            },
                        ) {
                            CupertinoText(text = mt)
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun encryptionProtocolDropdown(
        label: String,
        selected: String,
        onSelect: (String) -> Unit,
    ) {
        var expanded by remember { mutableStateOf(false) }
        val protocols = listOf("Plain", "S/MIME", "OpenPGP", "OpenKeychain")

        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        ) {
            CupertinoText(
                text = label,
                style = CupertinoTheme.typography.body,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CupertinoText(
                    text = selected,
                    style = CupertinoTheme.typography.body,
                    modifier = Modifier.weight(1f),
                )
                CupertinoButton(
                    onClick = { expanded = !expanded },
                    size = CupertinoButtonSize.Small,
                    colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors(),
                ) {
                    CupertinoText(text = if (expanded) "▲" else "▼")
                }
            }
            if (expanded) {
                Spacer(modifier = Modifier.height(8.dp))
                Column {
                    protocols.forEach { p ->
                        CupertinoButton(
                            onClick = {
                                onSelect(p)
                                expanded = false
                            },
                            size = CupertinoButtonSize.Small,
                            colors = if (p == selected) {
                                io.github.robinpcrd.cupertino.CupertinoButtonDefaults.filledButtonColors()
                            } else {
                                io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors()
                            },
                        ) {
                            CupertinoText(text = p)
                        }
                    }
                }
            }
        }
    }

    private data class RecipientItem(val email: String, val keystore: String, val password: String)
}
