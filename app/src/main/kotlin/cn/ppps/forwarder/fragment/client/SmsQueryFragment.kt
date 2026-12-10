package cn.ppps.forwarder.fragment.client

import android.text.TextUtils
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import cn.ppps.forwarder.R
import cn.ppps.forwarder.core.BaseFragment
import cn.ppps.forwarder.databinding.FragmentClientSmsQueryBinding
import cn.ppps.forwarder.entity.SmsInfo
import cn.ppps.forwarder.server.model.BaseResponse
import cn.ppps.forwarder.server.model.SmsQueryData
import cn.ppps.forwarder.utils.Base64
import cn.ppps.forwarder.utils.DataProvider.emptySmsInfo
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
import com.xuexiang.xpage.base.XPageActivity
import com.xuexiang.xpage.core.PageOption
import com.xuexiang.xrouter.utils.TextUtils as XRouterTextUtils
import com.xuexiang.xutil.data.ConvertTools
import com.xuexiang.xutil.data.DateUtils
import com.xuexiang.xui.widget.actionbar.TitleBar
import io.github.robinpcrd.cupertino.CupertinoButton
import io.github.robinpcrd.cupertino.CupertinoButtonSize
import io.github.robinpcrd.cupertino.CupertinoSurface
import io.github.robinpcrd.cupertino.CupertinoText
import io.github.robinpcrd.cupertino.ExperimentalCupertinoApi
import io.github.robinpcrd.cupertino.theme.CupertinoTheme

@Suppress("PrivatePropertyName")
@Page(name = "远程查短信")
class SmsQueryFragment : BaseFragment<FragmentClientSmsQueryBinding?>() {

    private val TAG: String = SmsQueryFragment::class.java.simpleName

    // UI 状态持有器，供 Fragment 与 Compose 之间共享
    private val uiState = SmsQueryUiState()

    override fun viewBindingInflate(
        inflater: LayoutInflater,
        container: ViewGroup,
    ): FragmentClientSmsQueryBinding {
        return FragmentClientSmsQueryBinding.inflate(inflater, container, false)
    }

    override fun initTitle(): TitleBar? {
        val titleBar = super.initTitle()!!.setImmersive(false)
        titleBar.setTitle(R.string.api_sms_query)
        return titleBar
    }

    override fun initViews() {
        binding!!.composeSmsQuery.setContent {
            SmsQueryContent(uiState)
        }
    }

    @OptIn(ExperimentalCupertinoApi::class)
    @Composable
    private fun SmsQueryContent(uiState: SmsQueryUiState) {
        val smsType = remember { mutableStateOf(uiState.smsType.value) }
        val keyword = remember { mutableStateOf(uiState.keyword.value) }
        val smsList = remember { mutableStateOf(uiState.smsList.value) }
        val isLoading = remember { mutableStateOf(false) }

        // 同步 uiState 变化到本地状态
        androidx.compose.runtime.LaunchedEffect(uiState) {
            smsType.value = uiState.smsType.value
            keyword.value = uiState.keyword.value
            smsList.value = uiState.smsList.value
        }

        val context = LocalContext.current
        val smsTypeOptions = arrayOf(getString(R.string.sms_type_option_receive), getString(R.string.sms_type_option_send))

        CupertinoTheme {
            CupertinoSurface(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // 短信类型选择（两个按钮）
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CupertinoButton(
                            onClick = {
                                smsType.value = 1
                                uiState.smsType.value = 1
                            },
                            size = CupertinoButtonSize.Small,
                            colors = if (smsType.value == 1)
                                io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors()
                            else
                                io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors(),
                        ) {
                            CupertinoText(text = smsTypeOptions[0])
                        }
                        CupertinoButton(
                            onClick = {
                                smsType.value = 2
                                uiState.smsType.value = 2
                            },
                            size = CupertinoButtonSize.Small,
                            colors = if (smsType.value == 2)
                                io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors()
                            else
                                io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors(),
                        ) {
                            CupertinoText(text = smsTypeOptions[1])
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 搜索框
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    ) {
                        CupertinoText(
                            text = getString(R.string.search_keyword),
                            style = CupertinoTheme.typography.body,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        BasicTextField(
                            value = keyword.value,
                            onValueChange = { newValue: String ->
                                keyword.value = newValue
                                uiState.keyword.value = newValue
                            },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    // 查询按钮
                    CupertinoButton(
                        onClick = {
                            isLoading.value = true
                            uiState.pageNum.value = 1
                            loadRemoteData(refresh = true, uiState, isLoading)
                        },
                        size = CupertinoButtonSize.Small,
                        colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors(),
                    ) {
                        CupertinoText(text = getString(R.string.query))
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    if (isLoading.value) {
                        CupertinoText(
                            text = getString(R.string.loading),
                            style = CupertinoTheme.typography.body,
                        )
                    } else if (smsList.value.isEmpty()) {
                        CupertinoText(
                            text = getString(R.string.no_data),
                            style = CupertinoTheme.typography.body,
                            color = CupertinoTheme.colorScheme.secondaryLabel,
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            itemsIndexed(smsList.value) { index, sms ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        CupertinoText(
                                            text = sms.number,
                                            style = CupertinoTheme.typography.body,
                                        )
                                        CupertinoText(
                                            text = DateUtils.getFriendlyTimeSpanByNow(sms.date),
                                            style = CupertinoTheme.typography.caption1,
                                            color = CupertinoTheme.colorScheme.secondaryLabel,
                                        )
                                        CupertinoText(
                                            text = sms.content,
                                            style = CupertinoTheme.typography.body,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(16.dp))
                                    // 回复（发短信）
                                    IconButton(
                                        onClick = {
                                            XToastUtils.info(getString(R.string.remote_sms) + sms.number)
                                            LiveEventBus.get<Int>(EVENT_KEY_SIM_SLOT).post(sms.simId)
                                            LiveEventBus.get<String>(EVENT_KEY_PHONE_NUMBERS).post(sms.number)
                                            val activity = context as? XPageActivity
                                            if (activity != null) {
                                                PageOption.to(SmsSendFragment::class.java)
                                                    .setNewActivity(true)
                                                    .open(activity)
                                            }
                                        },
                                    ) {
                                        CupertinoText(text = getString(R.string.reply))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun loadRemoteData(refresh: Boolean, uiState: SmsQueryUiState, isLoading: androidx.compose.runtime.MutableState<Boolean>) {
        if (refresh) uiState.pageNum.value = 1

        val requestUrl: String = HttpServerUtils.serverAddress + "/sms/query"
        Log.i(TAG, "requestUrl:$requestUrl")

        val msgMap: MutableMap<String, Any> = mutableMapOf()
        val timestamp = System.currentTimeMillis()
        msgMap["timestamp"] = timestamp
        val clientSignKey = HttpServerUtils.clientSignKey
        if (!TextUtils.isEmpty(clientSignKey)) {
            msgMap["sign"] = HttpServerUtils.calcSign(timestamp.toString(), clientSignKey)
        }

        msgMap["data"] = SmsQueryData(uiState.smsType.value, uiState.pageNum.value, 20, uiState.keyword.value)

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
                    isLoading.value = false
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
                    isLoading.value = false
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
                isLoading.value = false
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
                    val resp: BaseResponse<List<SmsInfo>?> = Gson().fromJson(json, object : TypeToken<BaseResponse<List<SmsInfo>?>>() {}.type)
                    if (resp.code == 200) {
                        uiState.pageNum.value++
                        val list = resp.data ?: emptyList()
                        if (refresh) {
                            uiState.smsList.value = list
                        } else {
                            uiState.smsList.value = uiState.smsList.value + list
                        }
                        XToastUtils.success(getString(R.string.request_succeeded))
                    } else {
                        XToastUtils.error(getString(R.string.request_failed) + resp.msg)
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                    Log.e(TAG, e.toString())
                    XToastUtils.error(getString(R.string.request_failed) + response)
                } finally {
                    isLoading.value = false
                }
            }
        })
    }

    private class SmsQueryUiState {
        val smsType = mutableStateOf(1)
        val keyword = mutableStateOf("")
        val smsList = mutableStateOf(emptyList<SmsInfo>())
        val pageNum = mutableStateOf(1)
    }
}
