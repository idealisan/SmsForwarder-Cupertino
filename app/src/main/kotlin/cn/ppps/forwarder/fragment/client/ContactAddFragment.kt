package cn.ppps.forwarder.fragment.client

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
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
import cn.ppps.forwarder.databinding.FragmentClientContactAddBinding
import cn.ppps.forwarder.server.model.BaseResponse
import cn.ppps.forwarder.utils.Base64
import cn.ppps.forwarder.utils.EVENT_KEY_PHONE_NUMBERS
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
import com.xuexiang.xutil.data.ConvertTools
import com.xuexiang.xui.widget.actionbar.TitleBar
import io.github.robinpcrd.cupertino.CupertinoButton
import io.github.robinpcrd.cupertino.CupertinoButtonSize
import io.github.robinpcrd.cupertino.CupertinoSurface
import io.github.robinpcrd.cupertino.CupertinoText
import io.github.robinpcrd.cupertino.ExperimentalCupertinoApi
import io.github.robinpcrd.cupertino.theme.CupertinoTheme

@Suppress("PrivatePropertyName")
@Page(name = "远程加话簿")
class ContactAddFragment : BaseFragment<FragmentClientContactAddBinding?>() {

    private val TAG: String = ContactAddFragment::class.java.simpleName

    // UI 状态持有器，供 Fragment 与 Compose 之间共享
    private val uiState = ContactAddUiState()

    override fun viewBindingInflate(
        inflater: LayoutInflater,
        container: ViewGroup,
    ): FragmentClientContactAddBinding {
        return FragmentClientContactAddBinding.inflate(inflater, container, false)
    }

    override fun initTitle(): TitleBar? {
        return super.initTitle()!!.setImmersive(false).setTitle(R.string.api_contact_add)
    }

    override fun initViews() {
        // LiveEventBus 粘性观察：手机号码（从查话簿页回传）
        LiveEventBus.get(EVENT_KEY_PHONE_NUMBERS, String::class.java).observeSticky(this) { value: String ->
            uiState.phoneNumbers = value
        }

        binding!!.composeContactAdd.setContent {
            ContactAddContent(uiState)
        }
    }

    @OptIn(ExperimentalCupertinoApi::class)
    @Composable
    private fun ContactAddContent(uiState: ContactAddUiState) {
        var phoneNumbers by remember { mutableStateOf(uiState.phoneNumbers) }
        var name by remember { mutableStateOf(uiState.name) }
        var countDownSeconds by remember { mutableStateOf(0) }

        // 同步 uiState 变化到本地状态
        androidx.compose.runtime.LaunchedEffect(uiState) {
            phoneNumbers = uiState.phoneNumbers
            name = uiState.name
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
                            text = "📇",
                            style = TextStyle(fontSize = 40.sp),
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        CupertinoText(
                            text = getString(R.string.api_contact_add),
                            style = TextStyle(
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        CupertinoText(
                            text = getString(R.string.api_contact_add_tips),
                            style = CupertinoTheme.typography.caption1,
                            color = CupertinoTheme.colorScheme.secondaryLabel,
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // 输入表单卡片
                    InputCard(
                        phoneNumbers = phoneNumbers,
                        onPhoneNumbersChange = { phoneNumbers = it },
                        name = name,
                        onNameChange = { name = it },
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    // 提交按钮
                    CupertinoButton(
                        onClick = {
                            val phoneNumbersVal = phoneNumbers.trim()
                            val phoneRegex = getString(R.string.phone_numbers_regex).toRegex()
                            if (!phoneRegex.matches(phoneNumbersVal)) {
                                XToastUtils.error(getString(R.string.phone_numbers_error))
                                return@CupertinoButton
                            }

                            countDownSeconds = SettingUtils.requestTimeout
                            addContact(phoneNumbersVal, name.trim())
                        },
                        size = CupertinoButtonSize.Small,
                        colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors(),
                    ) {
                        CupertinoText(
                            text = if (countDownSeconds > 0) getString(R.string.seconds_n, countDownSeconds) else getString(R.string.submit),
                        )
                    }
                }
            }
        }
    }

    @Composable
    private fun InputCard(
        phoneNumbers: String,
        onPhoneNumbersChange: (String) -> Unit,
        name: String,
        onNameChange: (String) -> Unit,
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
            InputRow(
                label = getString(R.string.phone_numbers),
                value = phoneNumbers,
                onChange = onPhoneNumbersChange,
                hint = getString(R.string.phone_numbers_hint),
            )
            Spacer(modifier = Modifier.height(16.dp))
            InputRow(
                label = getString(R.string.display_name),
                value = name,
                onChange = onNameChange,
                hint = getString(R.string.display_name_hint),
            )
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

    private fun addContact(phoneNumbers: String, name: String) {
        val requestUrl: String = HttpServerUtils.serverAddress + "/contact/add"
        Log.i(TAG, "requestUrl:$requestUrl")

        val msgMap: MutableMap<String, Any> = mutableMapOf()
        val timestamp = System.currentTimeMillis()
        msgMap["timestamp"] = timestamp
        val clientSignKey = HttpServerUtils.clientSignKey
        if (!android.text.TextUtils.isEmpty(clientSignKey)) {
            msgMap["sign"] = HttpServerUtils.calcSign(timestamp.toString(), clientSignKey)
        }

        val dataMap: MutableMap<String, Any> = mutableMapOf()
        dataMap["phone_number"] = phoneNumbers
        dataMap["name"] = name
        msgMap["data"] = dataMap

        var requestMsg: String = Gson().toJson(msgMap)
        Log.i(TAG, "requestMsg:$requestMsg")

        val postRequest = XHttp.post(requestUrl).keepJson(true).timeStamp(true)

        when (HttpServerUtils.clientSafetyMeasures) {
            2 -> {
                val publicKey = RSACrypt.getPublicKey(HttpServerUtils.clientSignKey)
                try {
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

    private class ContactAddUiState {
        var phoneNumbers by mutableStateOf<String>("")
        var name by mutableStateOf<String>("")
    }
}
