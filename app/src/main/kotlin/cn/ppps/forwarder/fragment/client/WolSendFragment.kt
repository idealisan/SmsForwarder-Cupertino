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
import cn.ppps.forwarder.databinding.FragmentClientWolSendBinding
import cn.ppps.forwarder.server.model.BaseResponse
import cn.ppps.forwarder.utils.Base64
import cn.ppps.forwarder.utils.HttpServerUtils
import cn.ppps.forwarder.utils.Log
import cn.ppps.forwarder.utils.RSACrypt
import cn.ppps.forwarder.utils.SM4Crypt
import cn.ppps.forwarder.utils.SettingUtils
import cn.ppps.forwarder.utils.XToastUtils
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.xuexiang.xhttp2.XHttp
import com.xuexiang.xhttp2.callback.SimpleCallBack
import com.xuexiang.xhttp2.exception.ApiException
import com.xuexiang.xpage.annotation.Page
import com.xuexiang.xrouter.utils.TextUtils
import com.xuexiang.xui.widget.actionbar.TitleBar
import com.xuexiang.xutil.data.ConvertTools
import io.github.robinpcrd.cupertino.CupertinoButton
import io.github.robinpcrd.cupertino.CupertinoButtonSize
import io.github.robinpcrd.cupertino.CupertinoSurface
import io.github.robinpcrd.cupertino.CupertinoText
import io.github.robinpcrd.cupertino.ExperimentalCupertinoApi
import io.github.robinpcrd.cupertino.theme.CupertinoTheme

@Suppress("PrivatePropertyName")
@Page(name = "远程WOL")
class WolSendFragment : BaseFragment<FragmentClientWolSendBinding?>() {

    private val TAG: String = WolSendFragment::class.java.simpleName

    override fun viewBindingInflate(
        inflater: LayoutInflater,
        container: ViewGroup,
    ): FragmentClientWolSendBinding {
        return FragmentClientWolSendBinding.inflate(inflater, container, false)
    }

    override fun initTitle(): TitleBar? {
        val titleBar = super.initTitle()!!.setImmersive(false)
        titleBar.setTitle(R.string.api_wol)
        return titleBar
    }

    override fun initViews() {
        binding!!.composeWolSend.setContent {
            WolContent()
        }
    }

    @OptIn(ExperimentalCupertinoApi::class)
    @Composable
    private fun WolContent() {
        var mac by remember { mutableStateOf("") }
        var ip by remember { mutableStateOf("") }
        var port by remember { mutableStateOf("") }
        var countDownSeconds by remember { mutableStateOf(0) }
        var showHistory by remember { mutableStateOf(false) }

        // 读取历史
        var wolHistory by remember {
            mutableStateOf(
                HttpServerUtils.wolHistory.takeIf { it.isNotEmpty() }
                    ?.let { Gson().fromJson(it, object : TypeToken<MutableMap<String, String>>() {}.type) }
                    ?: mutableMapOf<String, String>()
            )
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
                            text = "💻",
                            style = TextStyle(fontSize = 40.sp),
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        CupertinoText(
                            text = getString(R.string.api_wol),
                            style = TextStyle(
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        CupertinoText(
                            text = getString(R.string.api_wol_tips),
                            style = CupertinoTheme.typography.caption1,
                            color = CupertinoTheme.colorScheme.secondaryLabel,
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // 输入表单卡片
                    InputCard(
                        mac = mac,
                        onMacChange = { mac = it },
                        ip = ip,
                        onIpChange = { ip = it },
                        port = port,
                        onPortChange = { port = it },
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    // 历史记录按钮 + 发送按钮
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
                    ) {
                        CupertinoButton(
                            onClick = {
                                if (wolHistory.isEmpty()) {
                                    XToastUtils.warning(getString(R.string.no_server_history))
                                } else {
                                    showHistory = true
                                }
                            },
                            size = CupertinoButtonSize.Small,
                            colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors(),
                        ) {
                            CupertinoText(text = getString(R.string.server_history))
                        }

                        CupertinoButton(
                            onClick = {
                                val macVal = mac.trim()
                                val macRegex = getString(R.string.mac_regex).toRegex()
                                if (!macRegex.matches(macVal)) {
                                    XToastUtils.error(getString(R.string.mac_error))
                                    return@CupertinoButton
                                }

                                val ipVal = ip.trim()
                                if (ipVal.isNotEmpty()) {
                                    val ipRegex = getString(R.string.ip_regex).toRegex()
                                    if (!ipRegex.matches(ipVal)) {
                                        XToastUtils.error(getString(R.string.ip_error))
                                        return@CupertinoButton
                                    }
                                }

                                val portVal = port.trim()
                                if (portVal.isNotEmpty()) {
                                    val portRegex = getString(R.string.wol_port_regex).toRegex()
                                    if (!portRegex.matches(portVal)) {
                                        XToastUtils.error(getString(R.string.wol_port_error))
                                        return@CupertinoButton
                                    }
                                }

                                countDownSeconds = SettingUtils.requestTimeout
                                sendWol(macVal, ipVal, portVal)
                            },
                            size = CupertinoButtonSize.Small,
                            colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors(),
                        ) {
                            CupertinoText(
                                text = if (countDownSeconds > 0) getString(R.string.seconds_n, countDownSeconds) else getString(R.string.send),
                            )
                        }
                    }

                    // 历史记录面板
                    if (showHistory && wolHistory.isNotEmpty()) {
                        HistoryPanel(
                            entries = wolHistory.entries.toList(),
                            onSelect = { key, value ->
                                mac = key
                                ip = value
                                showHistory = false
                            },
                            onClear = {
                                wolHistory.clear()
                                HttpServerUtils.wolHistory = ""
                                showHistory = false
                                XToastUtils.success(getString(R.string.clear_history))
                            },
                        )
                    }
                }
            }
        }
    }

    @Composable
    private fun InputCard(
        mac: String,
        onMacChange: (String) -> Unit,
        ip: String,
        onIpChange: (String) -> Unit,
        port: String,
        onPortChange: (String) -> Unit,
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
                label = getString(R.string.mac),
                value = mac,
                onChange = onMacChange,
                hint = getString(R.string.mac_hint),
            )
            Spacer(modifier = Modifier.height(16.dp))
            InputRow(
                label = getString(R.string.broadcast_address),
                value = ip,
                onChange = onIpChange,
                hint = getString(R.string.ip_hint),
            )
            Spacer(modifier = Modifier.height(16.dp))
            InputRow(
                label = getString(R.string.port),
                value = port,
                onChange = onPortChange,
                hint = getString(R.string.wol_port_hint),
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

    @Composable
    private fun HistoryPanel(
        entries: List<Map.Entry<String, String>>,
        onSelect: (String, String) -> Unit,
        onClear: () -> Unit,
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
            CupertinoText(
                text = getString(R.string.server_history),
                style = CupertinoTheme.typography.body,
            )
            Spacer(modifier = Modifier.height(8.dp))
            entries.forEachIndexed { index, entry ->
                val (key, value) = entry
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CupertinoText(
                        text = key,
                        style = CupertinoTheme.typography.body,
                        modifier = Modifier.weight(1f),
                    )
                    CupertinoText(
                        text = value,
                        style = CupertinoTheme.typography.caption1,
                        color = CupertinoTheme.colorScheme.secondaryLabel,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    CupertinoButton(
                        onClick = { onSelect(key, value) },
                        size = CupertinoButtonSize.Small,
                        colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors(),
                    ) {
                        CupertinoText(text = getString(R.string.select))
                    }
                }
                if (index < entries.size - 1) {
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            CupertinoButton(
                onClick = onClear,
                size = CupertinoButtonSize.Small,
                colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors(),
            ) {
                CupertinoText(text = getString(R.string.clear_history))
            }
        }
    }

    private fun sendWol(mac: String, ip: String, port: String) {
        val requestUrl: String = HttpServerUtils.serverAddress + "/wol/send"
        Log.i(TAG, "requestUrl:$requestUrl")

        val msgMap: MutableMap<String, Any> = mutableMapOf()
        val timestamp = System.currentTimeMillis()
        msgMap["timestamp"] = timestamp
        val clientSignKey = HttpServerUtils.clientSignKey
        if (!TextUtils.isEmpty(clientSignKey)) {
            msgMap["sign"] = HttpServerUtils.calcSign(timestamp.toString(), clientSignKey)
        }

        val dataMap: MutableMap<String, Any> = mutableMapOf()
        dataMap["ip"] = ip
        dataMap["mac"] = mac
        dataMap["port"] = port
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
                        // 添加到历史记录
                        val history = mutableMapOf<String, String>()
                        history[mac] = ip
                        HttpServerUtils.wolHistory = Gson().toJson(history)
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
}
