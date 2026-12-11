package cn.ppps.forwarder.fragment.client

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.ppps.forwarder.R
import cn.ppps.forwarder.core.BaseFragment
import cn.ppps.forwarder.databinding.FragmentClientCallQueryBinding
import cn.ppps.forwarder.entity.CallInfo
import cn.ppps.forwarder.server.model.BaseResponse
import cn.ppps.forwarder.server.model.CallQueryData
import cn.ppps.forwarder.utils.Base64
import cn.ppps.forwarder.utils.DataProvider.emptyCallInfo
import cn.ppps.forwarder.utils.EVENT_KEY_PHONE_NUMBERS
import cn.ppps.forwarder.utils.EVENT_KEY_SIM_SLOT
import cn.ppps.forwarder.utils.HttpServerUtils
import cn.ppps.forwarder.utils.Log
import cn.ppps.forwarder.utils.PhoneUtils
import cn.ppps.forwarder.utils.RSACrypt
import cn.ppps.forwarder.utils.SM4Crypt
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
import com.xuexiang.xutil.system.ClipboardUtils
import io.github.robinpcrd.cupertino.CupertinoButton
import io.github.robinpcrd.cupertino.CupertinoButtonSize
import io.github.robinpcrd.cupertino.CupertinoSurface
import io.github.robinpcrd.cupertino.CupertinoText
import io.github.robinpcrd.cupertino.ExperimentalCupertinoApi
import io.github.robinpcrd.cupertino.theme.CupertinoTheme

@Suppress("PrivatePropertyName")
@Page(name = "远程查通话")
class CallQueryFragment : BaseFragment<FragmentClientCallQueryBinding?>() {

    private val TAG: String = CallQueryFragment::class.java.simpleName

    // UI 状态持有器，供 Fragment 与 Compose 之间共享
    private val uiState = CallQueryUiState()

    override fun viewBindingInflate(
        inflater: LayoutInflater,
        container: ViewGroup,
    ): FragmentClientCallQueryBinding {
        return FragmentClientCallQueryBinding.inflate(inflater, container, false)
    }

    override fun initTitle(): TitleBar? {
        val titleBar = super.initTitle()!!.setImmersive(false)
        titleBar.setTitle(R.string.api_call_query)
        return titleBar
    }

    override fun initViews() {
        binding!!.composeCallQuery.setContent {
            CallQueryContent(uiState)
        }
    }

    @OptIn(ExperimentalCupertinoApi::class)
    @Composable
    private fun CallQueryContent(uiState: CallQueryUiState) {
        val callType = remember { mutableStateOf(uiState.callType.value) }
        val keyword = remember { mutableStateOf(uiState.keyword.value) }
        val callList = remember { mutableStateOf(uiState.callList.value) }
        val isLoading = remember { mutableStateOf(false) }

        // 同步 uiState 变化到本地状态
        androidx.compose.runtime.LaunchedEffect(uiState) {
            callType.value = uiState.callType.value
            keyword.value = uiState.keyword.value
            callList.value = uiState.callList.value
        }

        val context = LocalContext.current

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
                            text = "📞",
                            style = TextStyle(fontSize = 40.sp),
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        CupertinoText(
                            text = getString(R.string.api_call_query),
                            style = TextStyle(
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        CupertinoText(
                            text = getString(R.string.api_call_query_tips),
                            style = CupertinoTheme.typography.caption1,
                            color = CupertinoTheme.colorScheme.secondaryLabel,
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // 通话类型选择（分段控制器，三个按钮）
                    CallTypeSegment(
                        selected = callType.value,
                        onSelect = { typeValue ->
                            callType.value = typeValue
                            uiState.callType.value = typeValue
                        },
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    // 搜索框
                    SearchField(
                        value = keyword.value,
                        onChange = { newValue ->
                            keyword.value = newValue
                            uiState.keyword.value = newValue
                        },
                    )

                    Spacer(modifier = Modifier.height(20.dp))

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

                    Spacer(modifier = Modifier.height(20.dp))

                    // 结果列表 / 空状态 / 加载中
                    if (isLoading.value) {
                        LoadingState()
                    } else if (callList.value.isEmpty()) {
                        EmptyState()
                    } else {
                        CallList(
                            items = callList.value,
                            onCopy = { from ->
                                XToastUtils.info(
                                    String.format(getString(R.string.copied_to_clipboard), from),
                                )
                                ClipboardUtils.copyText(from)
                            },
                            onDial = { number ->
                                XToastUtils.info(getString(R.string.local_call) + number)
                                PhoneUtils.dial(number)
                            },
                            onReply = { number, simId ->
                                XToastUtils.info(getString(R.string.remote_sms) + number)
                                LiveEventBus.get<Int>(EVENT_KEY_SIM_SLOT).post(simId)
                                LiveEventBus.get<String>(EVENT_KEY_PHONE_NUMBERS).post(number)
                                val activity = context as? XPageActivity
                                if (activity != null) {
                                    PageOption.to(SmsSendFragment::class.java)
                                        .setNewActivity(true)
                                        .open(activity)
                                }
                            },
                        )
                    }
                }
            }
        }
    }

    @Composable
    private fun CallTypeSegment(
        selected: Int,
        onSelect: (Int) -> Unit,
    ) {
        val options = listOf(
            Pair(3, getString(R.string.call_type_option_missed)),
            Pair(2, getString(R.string.call_type_option_call_out)),
            Pair(1, getString(R.string.call_type_option_received)),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            options.forEachIndexed { index, (typeValue, label) ->
                val isSelected = selected == typeValue
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onSelect(typeValue) },
                ) {
                    CupertinoButton(
                        onClick = { onSelect(typeValue) },
                        size = CupertinoButtonSize.Small,
                        colors = if (isSelected)
                            io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors()
                        else
                            io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors(),
                    ) {
                        CupertinoText(text = label)
                    }
                }
            }
        }
    }

    @Composable
    private fun SearchField(
        value: String,
        onChange: (String) -> Unit,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        ) {
            CupertinoText(
                text = getString(R.string.search_keyword),
                style = CupertinoTheme.typography.body,
            )
            Spacer(modifier = Modifier.height(8.dp))
            androidx.compose.foundation.text.BasicTextField(
                value = value,
                onValueChange = onChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
        }
    }

    @Composable
    private fun LoadingState() {
        CupertinoText(
            text = getString(R.string.loading),
            style = CupertinoTheme.typography.body,
        )
    }

    @Composable
    private fun EmptyState() {
        CupertinoText(
            text = getString(R.string.no_data),
            style = CupertinoTheme.typography.body,
            color = CupertinoTheme.colorScheme.secondaryLabel,
        )
    }

    @Composable
    private fun CallList(
        items: List<CallInfo>,
        onCopy: (String) -> Unit,
        onDial: (String) -> Unit,
        onReply: (String, Int) -> Unit,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
        ) {
            itemsIndexed(items) { index, call ->
                val from = if (call.name.isEmpty()) call.number else call.number + " | " + call.name
                CallItem(
                    from = from,
                    date = DateUtils.getFriendlyTimeSpanByNow(call.dateLong),
                    duration = getString(R.string.call_duration) + call.duration + getString(R.string.seconds),
                    onCopy = { onCopy(from) },
                    onDial = { onDial(call.number) },
                    onReply = { onReply(call.number, call.simId) },
                )
                if (index < items.size - 1) {
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }

    @Composable
    private fun CallItem(
        from: String,
        date: String,
        duration: String,
        onCopy: () -> Unit,
        onDial: () -> Unit,
        onReply: () -> Unit,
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
                .padding(vertical = 14.dp, horizontal = 16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                ) {
                    CupertinoText(
                        text = from,
                        style = CupertinoTheme.typography.body,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    CupertinoText(
                        text = date,
                        style = CupertinoTheme.typography.caption1,
                        color = CupertinoTheme.colorScheme.secondaryLabel,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    CupertinoText(
                        text = duration,
                        style = CupertinoTheme.typography.body,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                // 复制
                CupertinoButton(
                    onClick = onCopy,
                    size = CupertinoButtonSize.Small,
                    colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors(),
                ) {
                    CupertinoText(text = getString(R.string.copy))
                }
                // 拨打
                CupertinoButton(
                    onClick = onDial,
                    size = CupertinoButtonSize.Small,
                    colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors(),
                ) {
                    CupertinoText(text = getString(R.string.call))
                }
                // 回复（发短信）
                CupertinoButton(
                    onClick = onReply,
                    size = CupertinoButtonSize.Small,
                    colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors(),
                ) {
                    CupertinoText(text = getString(R.string.reply))
                }
            }
        }
    }

    private fun loadRemoteData(refresh: Boolean, uiState: CallQueryUiState, isLoading: androidx.compose.runtime.MutableState<Boolean>) {
        if (refresh) uiState.pageNum.value = 1

        val requestUrl: String = HttpServerUtils.serverAddress + "/call/query"
        Log.i(TAG, "requestUrl:$requestUrl")

        val msgMap: MutableMap<String, Any> = mutableMapOf()
        val timestamp = System.currentTimeMillis()
        msgMap["timestamp"] = timestamp
        val clientSignKey = HttpServerUtils.clientSignKey
        if (!XRouterTextUtils.isEmpty(clientSignKey)) {
            msgMap["sign"] = HttpServerUtils.calcSign(timestamp.toString(), clientSignKey)
        }

        msgMap["data"] = CallQueryData(uiState.callType.value, uiState.pageNum.value, 20, uiState.keyword.value)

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
                    val resp: BaseResponse<List<CallInfo>?> = Gson().fromJson(json, object : TypeToken<BaseResponse<List<CallInfo>?>>() {}.type)
                    if (resp.code == 200) {
                        uiState.pageNum.value++
                        val list = resp.data ?: emptyList()
                        if (refresh) {
                            uiState.callList.value = list
                        } else {
                            uiState.callList.value = uiState.callList.value + list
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

    private class CallQueryUiState {
        val callType = mutableStateOf(3)
        val keyword = mutableStateOf("")
        val callList = mutableStateOf(emptyList<CallInfo>())
        val pageNum = mutableStateOf(1)
    }
}
