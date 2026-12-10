package cn.ppps.forwarder.fragment

import android.content.Intent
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import cn.ppps.forwarder.App
import cn.ppps.forwarder.R
import cn.ppps.forwarder.core.BaseFragment
import cn.ppps.forwarder.core.Core
import cn.ppps.forwarder.databinding.FragmentServerBinding
import cn.ppps.forwarder.service.ForegroundService
import cn.ppps.forwarder.service.HttpServerService
import cn.ppps.forwarder.service.LocationService
import cn.ppps.forwarder.utils.ACTION_RESTART
import cn.ppps.forwarder.utils.ACTION_UPDATE_NOTIFICATION
import cn.ppps.forwarder.utils.HttpServerUtils
import cn.ppps.forwarder.utils.Log
import cn.ppps.forwarder.utils.SM4Crypt
import cn.ppps.forwarder.utils.SettingUtils
import cn.ppps.forwarder.utils.XToastUtils
import com.hjq.permissions.OnPermissionCallback
import com.hjq.permissions.XXPermissions
import com.hjq.permissions.permission.PermissionLists
import com.hjq.permissions.permission.base.IPermission
import com.xuexiang.xpage.annotation.Page
import com.xuexiang.xui.widget.actionbar.TitleBar
import com.xuexiang.xutil.app.ServiceUtils
import com.xuexiang.xutil.net.NetworkUtils
import com.xuexiang.xutil.system.ClipboardUtils
import io.github.robinpcrd.cupertino.CupertinoButton
import io.github.robinpcrd.cupertino.CupertinoButtonSize
import io.github.robinpcrd.cupertino.CupertinoSurface
import io.github.robinpcrd.cupertino.CupertinoSwitch
import io.github.robinpcrd.cupertino.CupertinoText
import io.github.robinpcrd.cupertino.ExperimentalCupertinoApi
import io.github.robinpcrd.cupertino.theme.CupertinoTheme
import java.security.KeyPairGenerator
import java.util.Base64

@Page(name = "主动控制·服务端")
class ServerFragment : BaseFragment<FragmentServerBinding?>() {

    private var appContext: App? = null

    override fun initArgs() {}

    override fun viewBindingInflate(
        inflater: LayoutInflater,
        container: ViewGroup,
    ): FragmentServerBinding {
        return FragmentServerBinding.inflate(inflater, container, false)
    }

    override fun initTitle(): TitleBar? {
        val titleBar = super.initTitle()!!.setImmersive(false)
        titleBar.setTitle(R.string.menu_server)
        return titleBar
    }

    override fun initViews() {
        appContext = requireActivity().application as App

        binding!!.composeServer.setContent {
            ServerContent()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
    }

    @OptIn(ExperimentalCupertinoApi::class)
    @Composable
    private fun ServerContent() {
        var serverPort by remember { mutableStateOf(HttpServerUtils.serverPort.toString()) }
        var isLocalIpOnly by remember { mutableStateOf(HttpServerUtils.serverLocalIpOnly) }
        var isAutoRun by remember { mutableStateOf(HttpServerUtils.enableServerAutorun) }

        var safetyMeasures by remember { mutableStateOf(HttpServerUtils.safetyMeasures) }
        var signKey by remember { mutableStateOf(HttpServerUtils.serverSignKey) }
        var timeTolerance by remember { mutableStateOf(HttpServerUtils.timeTolerance.toString()) }
        var privateKey by remember { mutableStateOf(HttpServerUtils.serverPrivateKey) }
        var publicKey by remember { mutableStateOf(HttpServerUtils.serverPublicKey) }
        var sm4Key by remember { mutableStateOf(HttpServerUtils.serverSm4Key) }
        var webPath by remember { mutableStateOf(HttpServerUtils.serverWebPath) }

        var isApiClone by remember { mutableStateOf(HttpServerUtils.enableApiClone) }
        var isApiSmsQuery by remember { mutableStateOf(HttpServerUtils.enableApiSmsQuery) }
        var isApiSmsSend by remember { mutableStateOf(HttpServerUtils.enableApiSmsSend) }
        var isApiCallQuery by remember { mutableStateOf(HttpServerUtils.enableApiCallQuery) }
        var isApiContactQuery by remember { mutableStateOf(HttpServerUtils.enableApiContactQuery) }
        var isApiContactAdd by remember { mutableStateOf(HttpServerUtils.enableApiContactAdd) }
        var isApiWol by remember { mutableStateOf(HttpServerUtils.enableApiWol) }
        var isApiLocation by remember { mutableStateOf(HttpServerUtils.enableApiLocation) }
        var isApiConfigQuery by remember { mutableStateOf(HttpServerUtils.enableApiConfigQuery) }
        var isApiBatteryQuery by remember { mutableStateOf(HttpServerUtils.enableApiBatteryQuery) }

        CupertinoTheme {
            CupertinoSurface(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // 服务端设置标题
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CupertinoText(
                                text = getString(R.string.server_settings),
                                style = CupertinoTheme.typography.body,
                                modifier = Modifier.weight(1f),
                            )
                            CupertinoText(
                                text = getString(R.string.server_settings_tips),
                                style = CupertinoTheme.typography.caption1,
                                color = CupertinoTheme.colorScheme.secondaryLabel,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // HttpServer 部分
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CupertinoText(
                                text = getString(R.string.http_server),
                                style = CupertinoTheme.typography.body,
                                modifier = Modifier.weight(1f),
                            )
                            CupertinoText(
                                text = getString(R.string.server_safety_measures_tips),
                                style = CupertinoTheme.typography.caption1,
                                color = CupertinoTheme.colorScheme.secondaryLabel,
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CupertinoText(
                                text = getString(R.string.port),
                                style = CupertinoTheme.typography.body,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            BasicTextField(
                                value = serverPort,
                                onValueChange = { serverPort = it },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                CupertinoSwitch(
                                    checked = isLocalIpOnly,
                                    onCheckedChange = { isLocalIpOnly = it },
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                CupertinoText(
                                    text = getString(R.string.local_ip_only),
                                    style = CupertinoTheme.typography.caption1,
                                )
                                Spacer(modifier = Modifier.width(16.dp))
                                CupertinoSwitch(
                                    checked = isAutoRun,
                                    onCheckedChange = { isAutoRun = it },
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                CupertinoText(
                                    text = getString(R.string.auto_startup),
                                    style = CupertinoTheme.typography.caption1,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val isRunning = ServiceUtils.isServiceRunning(
                                "cn.ppps.forwarder.service.HttpServerService",
                            )
                            CupertinoButton(
                                onClick = {
                                    if (safetyMeasures == 1 && !HttpServerUtils.isSignKeyConfigured()) {
                                        XToastUtils.error(R.string.sign_key_required)
                                        return@CupertinoButton
                                    }
                                    checkSendSmsPermission()
                                    checkReadSmsPermission()
                                    checkCallPermission()
                                    checkContactsPermission()
                                    checkLocationPermission()
                                    val intent = Intent(appContext, HttpServerService::class.java).also {
                                        if (isRunning) {
                                            appContext?.stopService(it)
                                        } else {
                                            appContext?.startService(it)
                                        }
                                    }
                                },
                                size = CupertinoButtonSize.Small,
                                colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors(),
                            ) {
                                CupertinoText(
                                    text = if (isRunning) getString(R.string.stop_server) else getString(R.string.start_server),
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(
                                modifier = Modifier.weight(1f),
                            ) {
                                CupertinoText(
                                    text = if (isRunning) {
                                        getString(
                                            R.string.http_server_running,
                                            displayListenIp(isLocalIpOnly),
                                            HttpServerUtils.serverPort,
                                        )
                                    } else {
                                        getString(R.string.http_server_stopped)
                                    },
                                    style = CupertinoTheme.typography.caption1,
                                    color = CupertinoTheme.colorScheme.secondaryLabel,
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            CupertinoButton(
                                onClick = {
                                    val hostAddress = displayListenIp(isLocalIpOnly)
                                    val formatted = if (hostAddress.indexOf(':', 0, false) > 0) "[$hostAddress]" else hostAddress
                                    val url = "http://$formatted:${HttpServerUtils.serverPort}"
                                    ClipboardUtils.copyText(url)
                                    XToastUtils.info(String.format(getString(R.string.copied_to_clipboard), url))
                                },
                                size = CupertinoButtonSize.Small,
                                colors = if (isRunning) {
                                    io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors()
                                } else {
                                    io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors()
                                },
                            ) {
                                CupertinoText(text = getString(R.string.copy))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // 安全措施
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CupertinoText(
                                text = getString(R.string.safety_measures),
                                style = CupertinoTheme.typography.body,
                                modifier = Modifier.weight(1f),
                            )
                            CupertinoText(
                                text = getString(R.string.safety_measures_tips),
                                style = CupertinoTheme.typography.caption1,
                                color = CupertinoTheme.colorScheme.secondaryLabel,
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
                        ) {
                            val measures = listOf(
                                Pair(0, getString(R.string.safety_measures_none)),
                                Pair(1, getString(R.string.safety_measures_sign)),
                                Pair(2, getString(R.string.safety_measures_rsa)),
                                Pair(3, getString(R.string.safety_measures_sm4)),
                            )
                            measures.forEach { (value, label) ->
                                val selected = safetyMeasures == value
                                CupertinoButton(
                                    onClick = {
                                        safetyMeasures = value
                                        applySafetyMeasures(value)
                                    },
                                    size = CupertinoButtonSize.Small,
                                    colors = if (selected) {
                                        io.github.robinpcrd.cupertino.CupertinoButtonDefaults.filledButtonColors()
                                    } else {
                                        io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors()
                                    },
                                ) {
                                    CupertinoText(text = label)
                                }
                            }
                        }
                    }

                    // 签名密钥
                    if (safetyMeasures == 1) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                CupertinoText(
                                    text = getString(R.string.sign_key),
                                    style = CupertinoTheme.typography.body,
                                    modifier = Modifier.weight(1f),
                                )
                                CupertinoButton(
                                    onClick = {
                                        val key = HttpServerUtils.generateServerSignKey()
                                        ClipboardUtils.copyText(key)
                                        signKey = key
                                        XToastUtils.info(getString(R.string.sign_key_tips))
                                    },
                                    size = CupertinoButtonSize.Small,
                                    colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors(),
                                ) {
                                    CupertinoText(text = getString(R.string.random))
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            BasicTextField(
                                value = signKey,
                                onValueChange = { signKey = it },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                            )
                        }
                    }

                    // 时间容差
                    if (safetyMeasures == 1) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                CupertinoText(
                                    text = getString(R.string.time_tolerance),
                                    style = CupertinoTheme.typography.body,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                BasicTextField(
                                    value = timeTolerance,
                                    onValueChange = { timeTolerance = it },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                CupertinoText(
                                    text = getString(R.string.seconds),
                                    style = CupertinoTheme.typography.caption1,
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            CupertinoText(
                                text = getString(R.string.time_tolerance_tips),
                                style = CupertinoTheme.typography.caption1,
                                color = CupertinoTheme.colorScheme.secondaryLabel,
                            )
                        }
                    }

                    // RSA 私钥/公钥
                    if (safetyMeasures == 2) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        ) {
                            CupertinoText(
                                text = getString(R.string.private_key),
                                style = CupertinoTheme.typography.body,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            BasicTextField(
                                value = privateKey,
                                onValueChange = { privateKey = it },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = false,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
                            ) {
                                CupertinoButton(
                                    onClick = {
                                        val generator = KeyPairGenerator.getInstance("RSA")
                                        generator.initialize(2048)
                                        val keyPair = generator.genKeyPair()
                                        val pubEncoded = Base64.getEncoder().encodeToString(keyPair.public.encoded)
                                        val priEncoded = Base64.getEncoder().encodeToString(keyPair.private.encoded)
                                        publicKey = pubEncoded
                                        privateKey = priEncoded
                                        ClipboardUtils.copyText(pubEncoded)
                                        XToastUtils.info(getString(R.string.rsa_key_tips))
                                    },
                                    size = CupertinoButtonSize.Small,
                                    colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors(),
                                ) {
                                    CupertinoText(text = getString(R.string.generate_key))
                                }
                                CupertinoButton(
                                    onClick = {
                                        ClipboardUtils.copyText(publicKey)
                                        XToastUtils.info(getString(R.string.rsa_key_tips2))
                                    },
                                    size = CupertinoButtonSize.Small,
                                    colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors(),
                                ) {
                                    CupertinoText(text = getString(R.string.copy_public_key))
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        ) {
                            CupertinoText(
                                text = getString(R.string.public_key),
                                style = CupertinoTheme.typography.body,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            BasicTextField(
                                value = publicKey,
                                onValueChange = { publicKey = it },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = false,
                            )
                        }
                    }

                    // SM4 密钥
                    if (safetyMeasures == 3) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        ) {
                            CupertinoText(
                                text = getString(R.string.sm4_key),
                                style = CupertinoTheme.typography.body,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                BasicTextField(
                                    value = sm4Key,
                                    onValueChange = { sm4Key = it },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                CupertinoButton(
                                    onClick = {
                                        val key = SM4Crypt.createSM4Key()
                                        val hex = key.joinToString("") { "%02x".format(it) }
                                        ClipboardUtils.copyText(hex)
                                        sm4Key = hex
                                        XToastUtils.info(getString(R.string.sign_key_tips))
                                    },
                                    size = CupertinoButtonSize.Small,
                                    colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors(),
                                ) {
                                    CupertinoText(text = getString(R.string.generate_key))
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Web 客户端
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CupertinoText(
                                text = getString(R.string.web_client),
                                style = CupertinoTheme.typography.body,
                                modifier = Modifier.weight(1f),
                            )
                            CupertinoText(
                                text = getString(R.string.web_path_tips),
                                style = CupertinoTheme.typography.caption1,
                                color = CupertinoTheme.colorScheme.secondaryLabel,
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            BasicTextField(
                                value = webPath,
                                onValueChange = { webPath = it },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            CupertinoButton(
                                onClick = {
                                    pickWebDirectory()
                                },
                                size = CupertinoButtonSize.Small,
                                colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors(),
                            ) {
                                CupertinoText(text = getString(R.string.select_directory))
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        CupertinoText(
                            text = getString(R.string.server_settings_tips),
                            style = CupertinoTheme.typography.caption1,
                            color = CupertinoTheme.colorScheme.secondaryLabel,
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // 启用功能标题
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CupertinoText(
                                text = getString(R.string.enable_function),
                                style = CupertinoTheme.typography.body,
                                modifier = Modifier.weight(1f),
                            )
                            CupertinoText(
                                text = getString(R.string.enable_function_tips),
                                style = CupertinoTheme.typography.caption1,
                                color = CupertinoTheme.colorScheme.secondaryLabel,
                            )
                        }
                    }

                    // 各 API 开关
                    apiSwitchRow(
                        label = getString(R.string.api_clone),
                        tips = getString(R.string.api_clone_tips),
                        checked = isApiClone,
                        onCheckedChange = { isApiClone = it },
                        requireEncryption = true,
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                    apiSwitchRow(
                        label = getString(R.string.api_sms_query),
                        tips = getString(R.string.api_sms_query_tips),
                        checked = isApiSmsQuery,
                        onCheckedChange = { isApiSmsQuery = it; if (it) checkReadSmsPermission() },
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                    apiSwitchRow(
                        label = getString(R.string.api_sms_send),
                        tips = getString(R.string.api_sms_send_tips),
                        checked = isApiSmsSend,
                        onCheckedChange = { isApiSmsSend = it; if (it) checkSendSmsPermission() },
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                    apiSwitchRow(
                        label = getString(R.string.api_call_query),
                        tips = getString(R.string.api_call_query_tips),
                        checked = isApiCallQuery,
                        onCheckedChange = { isApiCallQuery = it; if (it) checkCallPermission() },
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                    apiSwitchRow(
                        label = getString(R.string.api_contact_query),
                        tips = getString(R.string.api_contact_query_tips),
                        checked = isApiContactQuery,
                        onCheckedChange = { isApiContactQuery = it; if (it) checkContactsPermission() },
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                    apiSwitchRow(
                        label = getString(R.string.api_contact_add),
                        tips = getString(R.string.api_contact_add_tips),
                        checked = isApiContactAdd,
                        onCheckedChange = { isApiContactAdd = it; if (it) checkContactsPermission() },
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                    apiSwitchRow(
                        label = getString(R.string.api_wol),
                        tips = getString(R.string.api_wol_tips),
                        checked = isApiWol,
                        onCheckedChange = { isApiWol = it },
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                    apiSwitchRow(
                        label = getString(R.string.api_location),
                        tips = getString(R.string.api_location_tips),
                        checked = isApiLocation,
                        onCheckedChange = { isApiLocation = it; if (it) {
                            if (!SettingUtils.enableLocation) {
                                XToastUtils.error(getString(R.string.api_location_permission_tips))
                                isApiLocation = false
                            } else {
                                checkLocationPermission()
                                restartLocationService()
                            }
                        } },
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                    apiSwitchRow(
                        label = getString(R.string.api_config_query),
                        tips = getString(R.string.api_config_query_tips),
                        checked = isApiConfigQuery,
                        onCheckedChange = { isApiConfigQuery = it },
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                    apiSwitchRow(
                        label = getString(R.string.api_battery_query),
                        tips = getString(R.string.api_battery_query_tips),
                        checked = isApiBatteryQuery,
                        onCheckedChange = { isApiBatteryQuery = it },
                    )

                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }

    private fun applySafetyMeasures(value: Int) {
        HttpServerUtils.safetyMeasures = value
        if (value == 1 && !HttpServerUtils.isSignKeyConfigured()) {
            HttpServerUtils.serverSignKey = HttpServerUtils.generateServerSignKey()
            XToastUtils.info(getString(R.string.sign_key_required_tips))
        }
        if (!HttpServerUtils.isCloneEncryptionEnabled()) {
            HttpServerUtils.enableApiClone = false
        }
        refreshForegroundNotification()
        restartHttpServerIfRunning()
    }

    private fun displayListenIp(localIpOnly: Boolean): String {
        if (localIpOnly) return "127.0.0.1"
        return try {
            NetworkUtils.getLocalInetAddress().hostAddress ?: "127.0.0.1"
        } catch (e: Exception) {
            Log.e("ServerFragment", "Unable to get local IP address: ${e.message}")
            "127.0.0.1"
        }
    }

    private fun restartHttpServerIfRunning() {
        if (!ServiceUtils.isServiceRunning("cn.ppps.forwarder.service.HttpServerService")) return
        Intent(appContext, HttpServerService::class.java).also {
            appContext?.stopService(it)
            appContext?.startService(it)
        }
    }

    private fun refreshForegroundNotification() {
        Intent(appContext, ForegroundService::class.java).also {
            it.action = ACTION_UPDATE_NOTIFICATION
            appContext?.startService(it)
        }
    }

    private fun pickWebDirectory() {
        XXPermissions.with(this)
            .permission(PermissionLists.getManageExternalStoragePermission())
            .request(object : OnPermissionCallback {
                override fun onResult(grantedList: MutableList<IPermission>, deniedList: MutableList<IPermission>) {
                    val allGranted = deniedList.isEmpty()
                    if (!allGranted) {
                        val doNotAskAgain = XXPermissions.isDoNotAskAgainPermissions(requireActivity(), deniedList)
                        if (doNotAskAgain) {
                            XToastUtils.error(R.string.toast_denied_never)
                            XXPermissions.startPermissionActivity(requireContext(), deniedList)
                        }
                        XToastUtils.error(R.string.toast_denied)
                        return
                    }
                    val downloadPath = android.os.Environment.getExternalStoragePublicDirectory(
                        android.os.Environment.DIRECTORY_DOWNLOADS,
                    ).path
                    val dirList = listSubDir(downloadPath)
                    if (dirList.isEmpty()) {
                        XToastUtils.error(String.format(getString(R.string.download_first), downloadPath))
                        return
                    }
                    com.xuexiang.xui.widget.dialog.materialdialog.MaterialDialog.Builder(requireContext())
                        .title(getString(R.string.select_web_client_directory))
                        .content(String.format(getString(R.string.root_directory), downloadPath))
                        .items(dirList)
                        .itemsCallbackSingleChoice(0) { _, _, _, text ->
                            val webPath = "$downloadPath/$text"
                            HttpServerUtils.serverWebPath = webPath
                            XToastUtils.info(getString(R.string.restarting_httpserver))
                            Intent(appContext, HttpServerService::class.java).also {
                                if (ServiceUtils.isServiceRunning("cn.ppps.forwarder.service.HttpServerService")) {
                                    appContext?.stopService(it)
                                    Thread.sleep(500)
                                    appContext?.startService(it)
                                } else {
                                    appContext?.startService(it)
                                }
                            }
                            true
                        }
                        .positiveText(R.string.select)
                        .negativeText(R.string.cancel)
                        .show()
                }
            })
    }

    private fun checkSendSmsPermission() {
        XXPermissions.with(this)
            .permission(PermissionLists.getSendSmsPermission())
            .request(object : OnPermissionCallback {
                override fun onResult(grantedList: MutableList<IPermission>, deniedList: MutableList<IPermission>) {
                    val allGranted = deniedList.isEmpty()
                    if (!allGranted) {
                        val doNotAskAgain = XXPermissions.isDoNotAskAgainPermissions(requireActivity(), deniedList)
                        if (doNotAskAgain) {
                            XToastUtils.error(R.string.toast_denied_never)
                            XXPermissions.startPermissionActivity(requireContext(), deniedList)
                        }
                        XToastUtils.error(R.string.toast_denied)
                        HttpServerUtils.enableApiSmsSend = false
                        return
                    }
                }
            })
    }

    private fun checkReadSmsPermission() {
        XXPermissions.with(this)
            .permission(PermissionLists.getReceiveSmsPermission())
            .permission(PermissionLists.getSendSmsPermission())
            .permission(PermissionLists.getReadSmsPermission())
            .request(object : OnPermissionCallback {
                override fun onResult(grantedList: MutableList<IPermission>, deniedList: MutableList<IPermission>) {
                    val allGranted = deniedList.isEmpty()
                    if (!allGranted) {
                        val doNotAskAgain = XXPermissions.isDoNotAskAgainPermissions(requireActivity(), deniedList)
                        if (doNotAskAgain) {
                            XToastUtils.error(R.string.toast_denied_never)
                            XXPermissions.startPermissionActivity(requireContext(), deniedList)
                        }
                        XToastUtils.error(R.string.toast_denied)
                        HttpServerUtils.enableApiSmsQuery = false
                        return
                    }
                }
            })
    }

    private fun checkCallPermission() {
        XXPermissions.with(this)
            .permission(PermissionLists.getReadPhoneStatePermission())
            .permission(PermissionLists.getReadPhoneNumbersPermission())
            .permission(PermissionLists.getReadCallLogPermission())
            .request(object : OnPermissionCallback {
                override fun onResult(grantedList: MutableList<IPermission>, deniedList: MutableList<IPermission>) {
                    val allGranted = deniedList.isEmpty()
                    if (!allGranted) {
                        val doNotAskAgain = XXPermissions.isDoNotAskAgainPermissions(requireActivity(), deniedList)
                        if (doNotAskAgain) {
                            XToastUtils.error(R.string.toast_denied_never)
                            XXPermissions.startPermissionActivity(requireContext(), deniedList)
                        }
                        XToastUtils.error(R.string.toast_denied)
                        HttpServerUtils.enableApiCallQuery = false
                        return
                    }
                }
            })
    }

    private fun checkContactsPermission() {
        XXPermissions.with(this)
            .permission(PermissionLists.getReadContactsPermission())
            .permission(PermissionLists.getWriteContactsPermission())
            .request(object : OnPermissionCallback {
                override fun onResult(grantedList: MutableList<IPermission>, deniedList: MutableList<IPermission>) {
                    val allGranted = deniedList.isEmpty()
                    if (!allGranted) {
                        val doNotAskAgain = XXPermissions.isDoNotAskAgainPermissions(requireActivity(), deniedList)
                        if (doNotAskAgain) {
                            XToastUtils.error(R.string.toast_denied_never)
                            XXPermissions.startPermissionActivity(requireContext(), deniedList)
                        }
                        XToastUtils.error(R.string.toast_denied)
                        HttpServerUtils.enableApiContactQuery = false
                        return
                    }
                }
            })
    }

    private fun checkLocationPermission() {
        XXPermissions.with(this)
            .permission(PermissionLists.getAccessCoarseLocationPermission())
            .permission(PermissionLists.getAccessFineLocationPermission())
            .permission(PermissionLists.getAccessBackgroundLocationPermission())
            .permission(PermissionLists.getReadPhoneStatePermission())
            .request(object : OnPermissionCallback {
                override fun onResult(grantedList: MutableList<IPermission>, deniedList: MutableList<IPermission>) {
                    val allGranted = deniedList.isEmpty()
                    if (!allGranted) {
                        val doNotAskAgain = XXPermissions.isDoNotAskAgainPermissions(requireActivity(), deniedList)
                        if (doNotAskAgain) {
                            XToastUtils.error(R.string.toast_denied_never)
                            XXPermissions.startPermissionActivity(requireContext(), deniedList)
                        }
                        XToastUtils.error(R.string.toast_denied)
                        HttpServerUtils.enableApiLocation = false
                        return
                    }
                }
            })
    }

    private fun restartLocationService() {
        val serviceIntent = Intent(requireContext(), LocationService::class.java)
        serviceIntent.action = ACTION_RESTART
        requireContext().startService(serviceIntent)
    }

    private fun listSubDir(downloadPath: String): List<String> {
        val dirList = mutableListOf<String>()
        val downloadDir = java.io.File(downloadPath)
        val files = downloadDir.listFiles() ?: return dirList
        for (file in files) {
            if (file.isDirectory && !file.name.startsWith(".") && !file.name.startsWith("leakcanary-")) {
                dirList.add(file.name)
            }
        }
        return dirList
    }

    @Composable
    private fun apiSwitchRow(
        label: String,
        tips: String,
        checked: Boolean,
        onCheckedChange: (Boolean) -> Unit,
        requireEncryption: Boolean = false,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CupertinoText(
                    text = label,
                    style = CupertinoTheme.typography.body,
                    modifier = Modifier.weight(1f),
                )
                if (requireEncryption && !HttpServerUtils.isCloneEncryptionEnabled()) {
                    CupertinoText(
                        text = getString(R.string.clone_encryption_required),
                        style = CupertinoTheme.typography.caption1,
                        color = Color.Red,
                    )
                }
                CupertinoSwitch(
                    checked = checked,
                    onCheckedChange = { isChecked ->
                        if (requireEncryption && isChecked && !HttpServerUtils.isCloneEncryptionEnabled()) {
                            XToastUtils.error(R.string.clone_encryption_required)
                            return@CupertinoSwitch
                        }
                        onCheckedChange(isChecked)
                    },
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            CupertinoText(
                text = tips,
                style = CupertinoTheme.typography.caption1,
                color = CupertinoTheme.colorScheme.secondaryLabel,
            )
        }
    }
}
