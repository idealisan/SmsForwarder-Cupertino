package cn.ppps.forwarder.fragment.client

import android.content.Intent
import android.os.Environment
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import cn.ppps.forwarder.App
import cn.ppps.forwarder.R
import cn.ppps.forwarder.activity.MainActivity
import cn.ppps.forwarder.core.BaseFragment
import cn.ppps.forwarder.databinding.FragmentClientCloneBinding
import cn.ppps.forwarder.entity.CloneInfo
import cn.ppps.forwarder.server.model.BaseResponse
import cn.ppps.forwarder.server.model.ConfigData
import cn.ppps.forwarder.utils.AppUtils
import cn.ppps.forwarder.utils.Base64
import cn.ppps.forwarder.utils.CommonUtils
import cn.ppps.forwarder.utils.HttpServerUtils
import cn.ppps.forwarder.utils.KEY_DEFAULT_SELECTION
import cn.ppps.forwarder.utils.Log
import cn.ppps.forwarder.utils.RSACrypt
import cn.ppps.forwarder.utils.SM4Crypt
import cn.ppps.forwarder.utils.SettingUtils
import cn.ppps.forwarder.utils.XToastUtils
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.JsonDeserializer
import com.google.gson.reflect.TypeToken
import com.hjq.permissions.XXPermissions
import com.hjq.permissions.permission.PermissionLists
import com.jeremyliao.liveeventbus.LiveEventBus
import com.xuexiang.xhttp2.XHttp
import com.xuexiang.xhttp2.callback.SimpleCallBack
import com.xuexiang.xhttp2.exception.ApiException
import com.xuexiang.xpage.annotation.Page
import com.xuexiang.xpage.base.XPageActivity
import com.xuexiang.xpage.core.PageOption
import com.xuexiang.xrouter.launcher.XRouter
import com.xuexiang.xrouter.annotation.AutoWired
import com.xuexiang.xutil.data.ConvertTools
import com.xuexiang.xui.widget.actionbar.TitleBar
import io.github.robinpcrd.cupertino.CupertinoButton
import io.github.robinpcrd.cupertino.CupertinoButtonSize
import io.github.robinpcrd.cupertino.CupertinoSurface
import io.github.robinpcrd.cupertino.CupertinoText
import io.github.robinpcrd.cupertino.ExperimentalCupertinoApi
import io.github.robinpcrd.cupertino.theme.CupertinoTheme

@Suppress("PrivatePropertyName")
@Page(name = "一键换新机")
class CloneFragment : BaseFragment<FragmentClientCloneBinding?>() {

    private val TAG: String = CloneFragment::class.java.simpleName

    private val backupFile = "SmsForwarder.json"

    @JvmField
    @AutoWired(name = KEY_DEFAULT_SELECTION)
    var defaultSelection: Int = 0

    // UI 状态
    private val uiState = CloneUiState()

    override fun initArgs() {
        XRouter.getInstance().inject(this)
    }

    override fun viewBindingInflate(
        inflater: LayoutInflater,
        container: ViewGroup,
    ): FragmentClientCloneBinding {
        return FragmentClientCloneBinding.inflate(inflater, container, false)
    }

    override fun initTitle(): TitleBar? {
        val titleBar = super.initTitle()!!.setImmersive(false)
        titleBar.setTitle(R.string.api_clone)
        return titleBar
    }

    override fun initViews() {
        // 申请储存权限
        XXPermissions.with(this)
            .permission(PermissionLists.getManageExternalStoragePermission())
            .request(null)

        binding!!.composeClone.setContent {
            CloneContent(uiState)
        }
    }

    @OptIn(ExperimentalCupertinoApi::class)
    @Composable
    private fun CloneContent(uiState: CloneUiState) {
        var showNetwork by remember { mutableStateOf(uiState.defaultSelection != 1) }
        var showOffline by remember { mutableStateOf(uiState.defaultSelection == 1) }
        var showTab by remember { mutableStateOf(uiState.defaultSelection != 1) }

        androidx.compose.runtime.LaunchedEffect(uiState) {
            showNetwork = uiState.defaultSelection != 1
            showOffline = uiState.defaultSelection == 1
            showTab = uiState.defaultSelection != 1
        }

        var backupPath by remember { mutableStateOf(uiState.backupPath) }
        androidx.compose.runtime.LaunchedEffect(uiState) {
            backupPath = uiState.backupPath
        }

        var pushSeconds by remember { mutableStateOf(0) }
        var pullSeconds by remember { mutableStateOf(0) }
        var exportSeconds by remember { mutableStateOf(0) }
        var importSeconds by remember { mutableStateOf(0) }

        val context = LocalContext.current
        val tabTitles = context.resources.getStringArray(R.array.clone_type_option)

        CupertinoTheme {
            CupertinoSurface(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // Tab 选择（网络/离线）
                    if (showTab) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            repeat(tabTitles.size) { index ->
                                CupertinoButton(
                                    onClick = {
                                        if (index == 1) {
                                            showNetwork = false
                                            showOffline = true
                                        } else {
                                            showNetwork = true
                                            showOffline = false
                                        }
                                    },
                                    size = CupertinoButtonSize.Small,
                                    colors = if ((index == 0 && showNetwork) || (index == 1 && showOffline))
                                        io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors()
                                    else
                                        io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors(),
                                ) {
                                    CupertinoText(text = tabTitles[index])
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    // 网络模式（推送/拉取）
                    if (showNetwork) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Spacer(modifier = Modifier.height(30.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                            ) {
                                // 推送
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    CupertinoButton(
                                        onClick = {
                                            pushSeconds = SettingUtils.requestTimeout
                                            pushData(uiState)
                                        },
                                        size = CupertinoButtonSize.Small,
                                        colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors(),
                                    ) {
                                        CupertinoText(
                                            text = if (pushSeconds > 0) getString(R.string.seconds_n, pushSeconds) else getString(R.string.push),
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    CupertinoText(text = getString(R.string.old_mobile_phone))
                                }
                                Spacer(modifier = Modifier.width(60.dp))
                                // 拉取
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    CupertinoButton(
                                        onClick = {
                                            pullSeconds = SettingUtils.requestTimeout
                                            pullData(uiState)
                                        },
                                        size = CupertinoButtonSize.Small,
                                        colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors(),
                                    ) {
                                        CupertinoText(
                                            text = if (pullSeconds > 0) getString(R.string.seconds_n, pullSeconds) else getString(R.string.pull),
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    CupertinoText(text = getString(R.string.new_mobile_phone))
                                }
                            }
                            Spacer(modifier = Modifier.height(20.dp))
                            CupertinoText(
                                text = getString(R.string.operating_instruction),
                                style = CupertinoTheme.typography.caption1,
                                color = CupertinoTheme.colorScheme.secondaryLabel,
                            )
                        }
                    }

                    // 离线模式（导出/导入）
                    if (showOffline) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Spacer(modifier = Modifier.height(30.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                            ) {
                                // 导出
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    CupertinoButton(
                                        onClick = {
                                            exportSeconds = 3
                                            exportData(backupPath)
                                        },
                                        size = CupertinoButtonSize.Small,
                                        colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors(),
                                    ) {
                                        CupertinoText(
                                            text = if (exportSeconds > 0) getString(R.string.seconds_n, exportSeconds) else getString(R.string.export),
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    CupertinoText(text = getString(R.string.old_mobile_phone))
                                }
                                Spacer(modifier = Modifier.width(60.dp))
                                // 导入
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    CupertinoButton(
                                        onClick = {
                                            importSeconds = 3
                                            importData(backupPath)
                                        },
                                        size = CupertinoButtonSize.Small,
                                        colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors(),
                                    ) {
                                        CupertinoText(
                                            text = if (importSeconds > 0) getString(R.string.seconds_n, importSeconds) else getString(R.string.imports),
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
                                    CupertinoText(text = getString(R.string.new_mobile_phone))
                                }
                            }
                            Spacer(modifier = Modifier.height(20.dp))
                            CupertinoText(
                                text = getString(R.string.tips_backup_path),
                                style = CupertinoTheme.typography.body,
                                color = CupertinoTheme.colorScheme.secondaryLabel,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            CupertinoText(
                                text = backupPath,
                                style = CupertinoTheme.typography.caption1,
                                color = CupertinoTheme.colorScheme.secondaryLabel,
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                            CupertinoText(
                                text = getString(R.string.operating_instruction_offline),
                                style = CupertinoTheme.typography.caption1,
                                color = CupertinoTheme.colorScheme.secondaryLabel,
                            )
                        }
                    }
                }
            }
        }
    }

    // ==================== 推送配置 ====================
    private fun pushData(uiState: CloneUiState) {
        verifyServerSafetyMeasures { doPushData(uiState) }
    }

    private fun doPushData(uiState: CloneUiState) {
        val requestUrl: String = HttpServerUtils.serverAddress + "/clone/push"
        Log.i(TAG, "requestUrl:$requestUrl")

        val msgMap: MutableMap<String, Any> = mutableMapOf()
        val timestamp = System.currentTimeMillis()
        msgMap["timestamp"] = timestamp
        val clientSignKey = HttpServerUtils.clientSignKey
        if (!TextUtils.isEmpty(clientSignKey)) {
            msgMap["sign"] = HttpServerUtils.calcSign(timestamp.toString(), clientSignKey)
        }
        msgMap["data"] = HttpServerUtils.exportSettings()

        var requestMsg: String = Gson().toJson(msgMap)
        Log.i(TAG, "requestMsg:$requestMsg")

        val postRequest = XHttp.post(requestUrl).keepJson(true).timeOut((SettingUtils.requestTimeout * 1000).toLong())
            .timeStamp(true)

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

    // ==================== 拉取配置 ====================
    private fun pullData(uiState: CloneUiState) {
        verifyServerSafetyMeasures { doPullData(uiState) }
    }

    private fun verifyServerSafetyMeasures(onVerified: () -> Unit) {
        if (!CommonUtils.checkUrl(HttpServerUtils.serverAddress)) {
            XToastUtils.error(getString(R.string.invalid_service_address))
            return
        }
        if (HttpServerUtils.clientSafetyMeasures != 0 && !HttpServerUtils.isClientSignKeyConfigured()) {
            XToastUtils.error(getString(R.string.client_sign_key_required))
            return
        }

        val requestUrl: String = HttpServerUtils.serverAddress + "/config/query"
        Log.i(TAG, "requestUrl:$requestUrl")

        val msgMap: MutableMap<String, Any> = mutableMapOf()
        val timestamp = System.currentTimeMillis()
        msgMap["timestamp"] = timestamp
        if (HttpServerUtils.clientSafetyMeasures == 1) {
            msgMap["sign"] = HttpServerUtils.calcSign(timestamp.toString(), HttpServerUtils.clientSignKey)
        }
        msgMap["data"] = mutableMapOf<String, Any>()

        var requestMsg: String = Gson().toJson(msgMap)
        Log.i(TAG, "requestMsg:$requestMsg")

        val postRequest = XHttp.post(requestUrl).keepJson(true).timeStamp(true)

        when (HttpServerUtils.clientSafetyMeasures) {
            2 -> {
                val publicKey = RSACrypt.getPublicKey(HttpServerUtils.clientSignKey)
                try {
                    requestMsg = Base64.encode(requestMsg.toByteArray())
                    requestMsg = RSACrypt.encryptByPublicKey(requestMsg, publicKey)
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

                    val resp: BaseResponse<ConfigData> = Gson().fromJson(json, object : TypeToken<BaseResponse<ConfigData>>() {}.type)
                    if (resp.code != 200) {
                        XToastUtils.error(getString(R.string.request_failed) + resp.msg)
                        return
                    }

                    val serverSafetyMeasures = resp.data?.safetyMeasures
                    if (serverSafetyMeasures == null) {
                        XToastUtils.error(getString(R.string.request_failed))
                        return
                    }
                    if (serverSafetyMeasures != HttpServerUtils.clientSafetyMeasures) {
                        XToastUtils.error(getString(R.string.safety_measures_mismatch))
                        return
                    }
                    if (serverSafetyMeasures != 2 && serverSafetyMeasures != 3) {
                        XToastUtils.error(getString(R.string.clone_encryption_required))
                        return
                    }
                    onVerified()
                } catch (e: Exception) {
                    e.printStackTrace()
                    Log.e(TAG, e.toString())
                    XToastUtils.error(getString(R.string.request_failed) + response)
                }
            }
        })
    }

    private fun doPullData(uiState: CloneUiState) {
        val requestUrl: String = HttpServerUtils.serverAddress + "/clone/pull"
        Log.i(TAG, "requestUrl:$requestUrl")

        val msgMap: MutableMap<String, Any> = mutableMapOf()
        val timestamp = System.currentTimeMillis()
        msgMap["timestamp"] = timestamp
        val clientSignKey = HttpServerUtils.clientSignKey
        if (!TextUtils.isEmpty(clientSignKey)) {
            msgMap["sign"] = HttpServerUtils.calcSign(timestamp.toString(), clientSignKey)
        }

        val dataMap: MutableMap<String, Any> = mutableMapOf()
        dataMap["version_code"] = AppUtils.getAppVersionCode()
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

                    val builder = GsonBuilder()
                    builder.registerTypeAdapter(java.util.Date::class.java, JsonDeserializer<Any?> { _, _, _ -> java.util.Date() })
                    val gson = builder.create()
                    val resp: BaseResponse<CloneInfo> = gson.fromJson(json, object : TypeToken<BaseResponse<CloneInfo>>() {}.type)
                    if (resp.code == 200) {
                        val cloneInfo = resp.data
                        Log.d(TAG, "cloneInfo = $cloneInfo")

                        if (cloneInfo == null) {
                            XToastUtils.error(getString(R.string.request_failed))
                            return
                        }

                        HttpServerUtils.compareVersion(cloneInfo)

                        if (HttpServerUtils.restoreSettings(cloneInfo)) {
                            XToastUtils.success(getString(R.string.import_succeeded))
                        }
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

    // ==================== 导出配置 ====================
    private fun exportData(backupPath: String) {
        try {
            val file = java.io.File(backupPath)
            if (file.exists()) file.delete()
            file.createNewFile()
            val cloneInfo = HttpServerUtils.exportSettings()
            val jsonStr = Gson().toJson(cloneInfo)
            Log.d(TAG, "jsonStr = $jsonStr")
            file.writeText(jsonStr)
            XToastUtils.success(getString(R.string.export_succeeded))
        } catch (e: Exception) {
            XToastUtils.error(String.format(getString(R.string.export_failed_tips), e.message))
        }
    }

    // ==================== 导入配置 ====================
    private fun importData(backupPath: String) {
        try {
            val file = java.io.File(backupPath)
            if (!file.exists()) {
                XToastUtils.error(getString(R.string.import_failed_file_not_exist))
                return
            }

            val jsonStr = file.readText()
            Log.d(TAG, "jsonStr = $jsonStr")
            if (TextUtils.isEmpty(jsonStr)) {
                XToastUtils.error(getString(R.string.import_failed))
                return
            }

            val builder = GsonBuilder()
            builder.registerTypeAdapter(java.util.Date::class.java, JsonDeserializer<Any?> { _, _, _ -> java.util.Date() })
            val gson = builder.create()
            val cloneInfo = gson.fromJson(jsonStr, CloneInfo::class.java)
            Log.d(TAG, "cloneInfo = $cloneInfo")

            HttpServerUtils.compareVersion(cloneInfo)

            if (HttpServerUtils.restoreSettings(cloneInfo)) {
                XToastUtils.success(getString(R.string.import_succeeded))
                val intent = Intent(App.context, MainActivity::class.java)
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                App.context.startActivity(intent)
            } else {
                XToastUtils.error(getString(R.string.import_failed))
            }
        } catch (e: Exception) {
            XToastUtils.error(String.format(getString(R.string.import_failed_tips), e.message))
        }
    }

    private class CloneUiState {
        var defaultSelection by mutableStateOf(0)
        var backupPath by mutableStateOf("")
    }
}
