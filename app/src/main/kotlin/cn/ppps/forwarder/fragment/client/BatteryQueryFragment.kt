package cn.ppps.forwarder.fragment.client

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.ppps.forwarder.R
import cn.ppps.forwarder.core.BaseFragment
import cn.ppps.forwarder.core.Core
import cn.ppps.forwarder.databinding.FragmentClientBatteryQueryBinding
import cn.ppps.forwarder.entity.BatteryInfo
import cn.ppps.forwarder.server.model.BaseResponse
import cn.ppps.forwarder.utils.Base64
import cn.ppps.forwarder.utils.HttpServerUtils
import cn.ppps.forwarder.utils.Log
import cn.ppps.forwarder.utils.RSACrypt
import cn.ppps.forwarder.utils.SM4Crypt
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
import io.github.robinpcrd.cupertino.CupertinoSurface
import io.github.robinpcrd.cupertino.CupertinoText
import io.github.robinpcrd.cupertino.ExperimentalCupertinoApi
import io.github.robinpcrd.cupertino.theme.CupertinoTheme

@Suppress("PrivatePropertyName")
@Page(name = "远程查电量")
class BatteryQueryFragment : BaseFragment<FragmentClientBatteryQueryBinding?>() {

    private val TAG: String = BatteryQueryFragment::class.java.simpleName

    override fun viewBindingInflate(
        inflater: LayoutInflater,
        container: ViewGroup,
    ): FragmentClientBatteryQueryBinding {
        return FragmentClientBatteryQueryBinding.inflate(inflater, container, false)
    }

    override fun initTitle(): TitleBar? {
        val titleBar = super.initTitle()!!.setImmersive(false)
        titleBar.setTitle(R.string.api_battery_query)
        return titleBar
    }

    override fun initViews() {
        binding!!.composeBatteryQuery.setContent {
            BatteryContent()
        }
    }

    @OptIn(ExperimentalCupertinoApi::class)
    @Composable
    private fun BatteryContent() {
        var batteryItems by remember { mutableStateOf(emptyList<String>()) }
        var isLoading by remember { mutableStateOf(false) }

        // 发送请求
        androidx.compose.runtime.LaunchedEffect(Unit) {
            isLoading = true
            sendBatteryQuery { result ->
                isLoading = false
                when (result) {
                    is Result.Success -> {
                        batteryItems = result.data
                    }
                    is Result.Failure -> {
                        XToastUtils.error(result.exception?.message ?: getString(R.string.request_failed))
                    }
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
                    // 电池图标（用文本符号代替，避免引用不可用的 drawable）
                    CupertinoText(
                        text = "🔋",
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    if (isLoading) {
                        CupertinoText(
                            text = "加载中...",
                            style = CupertinoTheme.typography.body,
                        )
                    } else if (batteryItems.isEmpty()) {
                        CupertinoText(
                            text = "暂无数据",
                            style = CupertinoTheme.typography.body,
                            color = CupertinoTheme.colorScheme.secondaryLabel,
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            items(batteryItems) { item ->
                                CupertinoText(
                                    text = item,
                                    style = CupertinoTheme.typography.body,
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    private fun sendBatteryQuery(callback: (Result) -> Unit) {
        val requestUrl: String = HttpServerUtils.serverAddress + "/battery/query"
        Log.i(TAG, "requestUrl:$requestUrl")

        val msgMap: MutableMap<String, Any> = mutableMapOf()
        val timestamp = System.currentTimeMillis()
        msgMap["timestamp"] = timestamp
        val clientSignKey = HttpServerUtils.clientSignKey
        if (!TextUtils.isEmpty(clientSignKey)) {
            msgMap["sign"] = HttpServerUtils.calcSign(timestamp.toString(), clientSignKey)
        }
        val dataMap: MutableMap<String, Any> = mutableMapOf()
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
                    callback(Result.Failure(Exception(getString(R.string.request_failed) + e.message)))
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
                    callback(Result.Failure(Exception(getString(R.string.request_failed) + e.message)))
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
                callback(Result.Failure(Exception(e.displayMessage)))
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
                    val resp: BaseResponse<BatteryInfo> = Gson().fromJson(json, object : TypeToken<BaseResponse<BatteryInfo>>() {}.type)
                    if (resp.code == 200) {
                        XToastUtils.success(getString(R.string.request_succeeded))
                        val batteryInfo = resp.data ?: return
                        val items = mutableListOf<String>()
                        items.add(String.format(getString(R.string.battery_level), batteryInfo.level))
                        if (batteryInfo.scale.isNotEmpty()) items.add(String.format(getString(R.string.battery_scale), batteryInfo.scale))
                        if (batteryInfo.voltage.isNotEmpty()) items.add(String.format(getString(R.string.battery_voltage), batteryInfo.voltage))
                        if (batteryInfo.temperature.isNotEmpty()) items.add(String.format(getString(R.string.battery_temperature), batteryInfo.temperature))
                        items.add(String.format(getString(R.string.battery_status), batteryInfo.status))
                        items.add(String.format(getString(R.string.battery_health), batteryInfo.health))
                        items.add(String.format(getString(R.string.battery_plugged), batteryInfo.plugged))
                        callback(Result.Success(items))
                    } else {
                        callback(Result.Failure(Exception(getString(R.string.request_failed) + resp.msg)))
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                    Log.e(TAG, e.toString())
                    XToastUtils.error(getString(R.string.request_failed) + response)
                    callback(Result.Failure(Exception(getString(R.string.request_failed) + response)))
                }
            }
        })
    }

    private sealed class Result {
        data class Success(val data: List<String>) : Result()
        data class Failure(val exception: Exception?) : Result()
    }
}
