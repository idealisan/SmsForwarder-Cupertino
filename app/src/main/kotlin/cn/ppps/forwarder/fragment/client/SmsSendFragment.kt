package cn.ppps.forwarder.fragment.client

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.ppps.forwarder.R
import cn.ppps.forwarder.core.BaseFragment
import cn.ppps.forwarder.databinding.FragmentClientSmsSendBinding
import cn.ppps.forwarder.server.model.BaseResponse
import cn.ppps.forwarder.server.model.ConfigData
import cn.ppps.forwarder.utils.Base64
import cn.ppps.forwarder.utils.EVENT_KEY_PHONE_NUMBERS
import cn.ppps.forwarder.utils.EVENT_KEY_SIM_SLOT
import cn.ppps.forwarder.utils.HttpServerUtils
import cn.ppps.forwarder.utils.Log
import cn.ppps.forwarder.utils.RSACrypt
import cn.ppps.forwarder.utils.SM4Crypt
import cn.ppps.forwarder.utils.SettingUtils
import cn.ppps.forwarder.utils.XToastUtils
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.jeremyliao.liveeventbus.LiveEventBus
import com.xuexiang.xhttp2.XHttp
import com.xuexiang.xhttp2.callback.SimpleCallBack
import com.xuexiang.xhttp2.exception.ApiException
import com.xuexiang.xpage.annotation.Page
import com.xuexiang.xrouter.utils.TextUtils as XRouterTextUtils
import com.xuexiang.xui.widget.actionbar.TitleBar
import com.xuexiang.xutil.data.ConvertTools
import io.github.robinpcrd.cupertino.CupertinoButton
import io.github.robinpcrd.cupertino.CupertinoButtonSize
import io.github.robinpcrd.cupertino.CupertinoSurface
import io.github.robinpcrd.cupertino.CupertinoSwitch
import io.github.robinpcrd.cupertino.CupertinoText
import io.github.robinpcrd.cupertino.ExperimentalCupertinoApi
import io.github.robinpcrd.cupertino.theme.CupertinoTheme

@Suppress("PrivatePropertyName")
@Page(name = "远程发短信")
class SmsSendFragment : BaseFragment<FragmentClientSmsSendBinding?>() {

    private val TAG: String = SmsSendFragment::class.java.simpleName

    // UI 状态持有器，供 Fragment 与 Compose 之间共享
    private val uiState = SmsSendUiState()

    override fun viewBindingInflate(
        inflater: LayoutInflater,
        container: ViewGroup,
    ): FragmentClientSmsSendBinding {
        return FragmentClientSmsSendBinding.inflate(inflater, container, false)
    }

    override fun initTitle(): TitleBar? {
        val titleBar = super.initTitle()!!.setImmersive(false)
        titleBar.setTitle(R.string.api_sms_send)
        return titleBar
    }

    override fun initViews() {
        // 卡槽信息
        val serverConfigStr = HttpServerUtils.serverConfig
        if (!XRouterTextUtils.isEmpty(serverConfigStr)) {
            val serverConfig: ConfigData = Gson().fromJson(serverConfigStr, object : TypeToken<ConfigData>() {}.type)
            uiState.sim1Label.value = "SIM1：${serverConfig.extraSim1}"
            uiState.sim2Label.value = "SIM2：${serverConfig.extraSim2}"
        }

        // LiveEventBus 监听：SIM 卡槽
        LiveEventBus.get(EVENT_KEY_SIM_SLOT, Int::class.java).observeForever { value: Int ->
            uiState.simSlot.value = value
        }

        // LiveEventBus 监听：手机号码
        LiveEventBus.get(EVENT_KEY_PHONE_NUMBERS, String::class.java).observeForever { value: String ->
            uiState.phoneNumbers.value = value
        }

        binding!!.composeSmsSend.setContent {
            SmsContent(uiState)
        }
    }

    @OptIn(ExperimentalCupertinoApi::class)
    @Composable
    private fun SmsContent(uiState: SmsSendUiState) {
        var simSlot by remember { mutableStateOf<Int>(uiState.simSlot.value) }
        var phoneNumbers by remember { mutableStateOf<String>(uiState.phoneNumbers.value) }
        var msgContent by remember { mutableStateOf<String>(uiState.msgContent.value) }
        var countDownSeconds by remember { mutableStateOf(0) }

        // 同步 uiState 变化到本地状态
        androidx.compose.runtime.LaunchedEffect(uiState) {
            simSlot = uiState.simSlot.value
            phoneNumbers = uiState.phoneNumbers.value
            msgContent = uiState.msgContent.value
        }

        // 倒计时
        androidx.compose.runtime.LaunchedEffect(Unit) {
            if (countDownSeconds > 0) {
                var remaining = countDownSeconds
                while (remaining > 0) {
                    Thread.sleep(1000)
                    remaining--
                    countDownSeconds = remaining
                }
            }
        }

        CupertinoTheme {
            CupertinoSurface(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // 标题区域
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        CupertinoText(
                            text = "📱",
                            style = TextStyle(fontSize = 40.sp),
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        CupertinoText(
                            text = getString(R.string.api_sms_send),
                            style = TextStyle(
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        CupertinoText(
                            text = getString(R.string.api_sms_send_tips),
                            style = CupertinoTheme.typography.caption1,
                            color = CupertinoTheme.colorScheme.secondaryLabel,
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // 输入表单卡片
                    InputCard(
                        simSlot = simSlot,
                        onSimSlotChange = { simSlot = it; uiState.simSlot.value = it },
                        sim1Label = uiState.sim1Label.value,
                        sim2Label = uiState.sim2Label.value,
                        phoneNumbers = phoneNumbers,
                        onPhoneNumbersChange = { phoneNumbers = it },
                        msgContent = msgContent,
                        onMsgContentChange = { msgContent = it },
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    // 发送按钮
                    CupertinoButton(
                        onClick = {
                            val phoneNumbersVal = phoneNumbers.trim()
                            val phoneRegex = getString(R.string.phone_numbers_regex).toRegex()
                            if (!phoneRegex.matches(phoneNumbersVal)) {
                                XToastUtils.error(getString(R.string.phone_numbers_error))
                                return@CupertinoButton
                            }

                            val msgContentVal = msgContent.trim()
                            val msgRegex = getString(R.string.msg_content_regex).toRegex()
                            if (!msgRegex.matches(msgContentVal)) {
                                XToastUtils.error(getString(R.string.msg_content_error))
                                return@CupertinoButton
                            }

                            countDownSeconds = SettingUtils.requestTimeout
                            sendSms(simSlot, phoneNumbersVal, msgContentVal)
                        },
                        size = CupertinoButtonSize.Small,
                        colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors(),
                    ) {
                        CupertinoText(
                            text = if (countDownSeconds > 0) getString(R.string.seconds_n, countDownSeconds) else getString(R.string.send),
                        )
                    }
                }
            }
        }
    }

    @Composable
    private fun InputCard(
        simSlot: Int,
        onSimSlotChange: (Int) -> Unit,
        sim1Label: String,
        sim2Label: String,
        phoneNumbers: String,
        onPhoneNumbersChange: (String) -> Unit,
        msgContent: String,
        onMsgContentChange: (String) -> Unit,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    color = Color(0xFFFFFFFF),
                    shape = RoundedCornerShape(16.dp),
                )
                .border(
                    width = 1.dp,
                    color = Color(0xFFE5E5EA),
                    shape = RoundedCornerShape(16.dp),
                )
                .padding(vertical = 16.dp, horizontal = 16.dp),
        ) {
            // SIM 卡槽选择
            Column(
                modifier = Modifier.fillMaxWidth(),
            ) {
                CupertinoText(
                    text = getString(R.string.sim_slot),
                    style = CupertinoTheme.typography.body,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CupertinoSwitch(
                        checked = simSlot == 1,
                        onCheckedChange = { onSimSlotChange(1) },
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    CupertinoText(
                        text = sim1Label,
                        style = CupertinoTheme.typography.body,
                    )
                    Spacer(modifier = Modifier.width(24.dp))
                    CupertinoSwitch(
                        checked = simSlot == 2,
                        onCheckedChange = { onSimSlotChange(2) },
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    CupertinoText(
                        text = sim2Label,
                        style = CupertinoTheme.typography.body,
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 手机号码
            InputRow(
                label = getString(R.string.phone_numbers),
                value = phoneNumbers,
                onChange = onPhoneNumbersChange,
                hint = getString(R.string.phone_numbers_hint),
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 短信内容
            Column(
                modifier = Modifier.fillMaxWidth(),
            ) {
                CupertinoText(
                    text = getString(R.string.msg_content),
                    style = CupertinoTheme.typography.body,
                )
                Spacer(modifier = Modifier.height(8.dp))
                BasicTextField(
                    value = msgContent,
                    onValueChange = { newValue: String -> onMsgContentChange(newValue) },
                    modifier = Modifier.fillMaxWidth().height(120.dp),
                    singleLine = false,
                )
                Spacer(modifier = Modifier.height(4.dp))
                CupertinoText(
                    text = getString(R.string.msg_content_hint),
                    style = CupertinoTheme.typography.caption1,
                    color = CupertinoTheme.colorScheme.secondaryLabel,
                )
            }
        }
    }

    @Composable
    private fun InputRow(
        label: String,
        value: String,
        onChange: (String) -> Unit,
        hint: String,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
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
            Spacer(modifier = Modifier.height(4.dp))
            CupertinoText(
                text = hint,
                style = CupertinoTheme.typography.caption1,
                color = CupertinoTheme.colorScheme.secondaryLabel,
            )
        }
    }

    private fun sendSms(simSlot: Int, phoneNumbers: String, msgContent: String) {
        val requestUrl: String = HttpServerUtils.serverAddress + "/sms/send"
        Log.i(TAG, "requestUrl:$requestUrl")

        val msgMap: MutableMap<String, Any> = mutableMapOf()
        val timestamp = System.currentTimeMillis()
        msgMap["timestamp"] = timestamp
        val clientSignKey = HttpServerUtils.clientSignKey
        if (!XRouterTextUtils.isEmpty(clientSignKey)) {
            msgMap["sign"] = HttpServerUtils.calcSign(timestamp.toString(), clientSignKey)
        }

        val dataMap: MutableMap<String, Any> = mutableMapOf()
        dataMap["sim_slot"] = simSlot
        dataMap["phone_numbers"] = phoneNumbers
        dataMap["msg_content"] = msgContent
        msgMap["data"] = dataMap

        var requestMsg: String = Gson().toJson(msgMap)
        Log.i(TAG, "requestMsg:$requestMsg")

        val postRequest = XHttp.post(requestUrl).keepJson(true).timeStamp(true)

        when (HttpServerUtils.clientSafetyMeasures) {
            2 -> {
                try {
                    val publicKey = RSACrypt.getPublicKey(HttpServerUtils.clientSignKey)
                    requestMsg = Base64.encode(requestMsg.toByteArray())
                    requestMsg = RSACrypt.encryptByPublicKey(requestMsg, publicKey)
                    Log.i(TAG, "requestMsg: $requestMsg")
                } catch (e: Exception) {
                    XToastUtils.error(getString(R.string.request_failed) + e.message)
                    e.printStackTrace()
                    Log.e(TAG, e.toString())
                    return
                }
                postRequest.upString(requestMsg)
            }

            3 -> {
                try {
                    val sm4Key = ConvertTools.hexStringToByteArray(HttpServerUtils.clientSignKey)
                    val encryptCBC = SM4Crypt.encrypt(requestMsg.toByteArray(), sm4Key)
                    requestMsg = ConvertTools.bytes2HexString(encryptCBC)
                    Log.i(TAG, "requestMsg: $requestMsg")
                } catch (e: Exception) {
                    XToastUtils.error(getString(R.string.request_failed) + e.message)
                    e.printStackTrace()
                    Log.e(TAG, e.toString())
                    return
                }
                postRequest.upString(requestMsg)
            }

            else -> {
                postRequest.upJson(requestMsg)
            }
        }

        postRequest.execute(object : SimpleCallBack<String>() {
            override fun onError(e: ApiException) {
                XToastUtils.error(e.displayMessage)
            }

            override fun onSuccess(response: String) {
                Log.i(TAG, response)
                try {
                    var json = response
                    if (HttpServerUtils.clientSafetyMeasures == 2) {
                        val publicKey = RSACrypt.getPublicKey(HttpServerUtils.clientSignKey)
                        json = RSACrypt.decryptByPublicKey(json, publicKey)
                        json = String(Base64.decode(json))
                    } else if (HttpServerUtils.clientSafetyMeasures == 3) {
                        val sm4Key = ConvertTools.hexStringToByteArray(HttpServerUtils.clientSignKey)
                        val encryptCBC = ConvertTools.hexStringToByteArray(json)
                        val decryptCBC = SM4Crypt.decrypt(encryptCBC, sm4Key)
                        json = String(decryptCBC)
                    }
                    val resp: BaseResponse<String> = Gson().fromJson(json, object : TypeToken<BaseResponse<String>>() {}.type)
                    if (resp.code == 200) {
                        XToastUtils.success(getString(R.string.request_succeeded))
                    } else {
                        XToastUtils.error(getString(R.string.request_failed) + resp.msg)
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                    Log.e(TAG, e.toString())
                    XToastUtils.error(getString(R.string.request_failed) + response)
                }
            }
        })
    }

    private class SmsSendUiState {
        val simSlot = mutableStateOf(1)
        val sim1Label = mutableStateOf("SIM1")
        val sim2Label = mutableStateOf("SIM2")
        val phoneNumbers = mutableStateOf("")
        val msgContent = mutableStateOf("")
    }
}
