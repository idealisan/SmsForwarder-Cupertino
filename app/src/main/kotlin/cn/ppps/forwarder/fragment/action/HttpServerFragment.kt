package cn.ppps.forwarder.fragment.action

import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import cn.ppps.forwarder.databinding.FragmentTasksActionHttpServerBinding
import cn.ppps.forwarder.entity.action.HttpServerSetting
import cn.ppps.forwarder.utils.KEY_BACK_DATA_ACTION
import cn.ppps.forwarder.utils.KEY_BACK_DESCRIPTION_ACTION
import cn.ppps.forwarder.utils.KEY_EVENT_DATA_ACTION
import cn.ppps.forwarder.utils.Log
import cn.ppps.forwarder.utils.TASK_ACTION_HTTPSERVER
import cn.ppps.forwarder.utils.XToastUtils
import com.google.gson.Gson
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

@Page(name = "HttpServer")
class HttpServerFragment : BaseFragment<FragmentTasksActionHttpServerBinding?>() {

    private val TAG: String = HttpServerFragment::class.java.simpleName

    @JvmField
    @AutoWired(name = KEY_EVENT_DATA_ACTION)
    var eventData: String? = null

    override fun initArgs() {
        XRouter.getInstance().inject(this)
    }

    override fun viewBindingInflate(
        inflater: LayoutInflater,
        container: ViewGroup,
    ): FragmentTasksActionHttpServerBinding {
        return FragmentTasksActionHttpServerBinding.inflate(inflater, container, false)
    }

    override fun initTitle(): TitleBar? {
        val titleBar = super.initTitle()!!.setImmersive(false)
        titleBar.setTitle(R.string.task_http_server)
        return titleBar
    }

    override fun initViews() {
        binding!!.composeHttpServer.setContent {
            HttpServerContent()
        }
    }

    @OptIn(ExperimentalCupertinoApi::class)
    @Composable
    private fun HttpServerContent() {
        // action: "start" 或 "stop"
        var isStartServer by remember { mutableStateOf(true) }

        // API 功能开关
        var enableApiClone by remember { mutableStateOf(false) }
        var enableApiSmsSend by remember { mutableStateOf(false) }
        var enableApiSmsQuery by remember { mutableStateOf(false) }
        var enableApiCallQuery by remember { mutableStateOf(false) }
        var enableApiContactQuery by remember { mutableStateOf(false) }
        var enableApiContactAdd by remember { mutableStateOf(false) }
        var enableApiWol by remember { mutableStateOf(false) }
        var enableApiLocation by remember { mutableStateOf(false) }
        var enableApiBatteryQuery by remember { mutableStateOf(false) }

        // 从 eventData 恢复设置
        var restored by remember { mutableStateOf(false) }
        if (!restored && eventData != null) {
            restored = true
            try {
                val settingVo = Gson().fromJson(eventData, HttpServerSetting::class.java)
                isStartServer = settingVo.action == "start"
                enableApiClone = settingVo.enableApiClone
                enableApiSmsSend = settingVo.enableApiSmsSend
                enableApiSmsQuery = settingVo.enableApiSmsQuery
                enableApiCallQuery = settingVo.enableApiCallQuery
                enableApiContactQuery = settingVo.enableApiContactQuery
                enableApiContactAdd = settingVo.enableApiContactAdd
                enableApiWol = settingVo.enableApiWol
                enableApiLocation = settingVo.enableApiLocation
                enableApiBatteryQuery = settingVo.enableApiBatteryQuery
            } catch (e: Exception) {
                Log.d(TAG, "restore eventData error: ${e.message}")
            }
        }

        // 计算描述
        val enableList = mutableListOf<String>()
        if (enableApiClone) enableList.add(getString(R.string.api_clone))
        if (enableApiSmsSend) enableList.add(getString(R.string.api_sms_send))
        if (enableApiSmsQuery) enableList.add(getString(R.string.api_sms_query))
        if (enableApiCallQuery) enableList.add(getString(R.string.api_call_query))
        if (enableApiContactQuery) enableList.add(getString(R.string.api_contact_query))
        if (enableApiContactAdd) enableList.add(getString(R.string.api_contact_add))
        if (enableApiWol) enableList.add(getString(R.string.api_wol))
        if (enableApiLocation) enableList.add(getString(R.string.api_location))
        if (enableApiBatteryQuery) enableList.add(getString(R.string.api_battery_query))

        val description = StringBuilder()
        if (isStartServer) {
            description.append(getString(R.string.start_server))
            if (enableList.isNotEmpty()) {
                description.append(", ").append(getString(R.string.enable_function)).append(": ").append(enableList.joinToString(","))
            }
        } else {
            description.append(getString(R.string.stop_server))
        }

        CupertinoTheme {
            CupertinoSurface(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // 标题区域
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        CupertinoText(
                            text = getString(R.string.task_http_server),
                            style = CupertinoTheme.typography.headline,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        CupertinoText(
                            text = getString(R.string.task_http_server_tips),
                            style = CupertinoTheme.typography.caption1,
                            color = CupertinoTheme.colorScheme.secondaryLabel,
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 服务状态单选
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
                        ) {
                            CupertinoButton(
                                onClick = { isStartServer = true },
                                size = CupertinoButtonSize.Small,
                                colors = if (isStartServer) {
                                    io.github.robinpcrd.cupertino.CupertinoButtonDefaults.filledButtonColors()
                                } else {
                                    io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors()
                                },
                            ) {
                                CupertinoText(text = getString(R.string.start_server))
                            }
                            CupertinoButton(
                                onClick = { isStartServer = false },
                                size = CupertinoButtonSize.Small,
                                colors = if (!isStartServer) {
                                    io.github.robinpcrd.cupertino.CupertinoButtonDefaults.filledButtonColors()
                                } else {
                                    io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors()
                                },
                            ) {
                                CupertinoText(text = getString(R.string.stop_server))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 启用功能说明
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        CupertinoText(
                            text = getString(R.string.enable_function),
                            style = CupertinoTheme.typography.body,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        CupertinoText(
                            text = getString(R.string.enable_function_tips),
                            style = CupertinoTheme.typography.caption1,
                            color = CupertinoTheme.colorScheme.secondaryLabel,
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // API 开关列表
                    apiSwitchRow(R.string.api_clone, R.string.api_clone_tips, enableApiClone) { enableApiClone = it }
                    apiSwitchRow(R.string.api_sms_query, R.string.api_sms_query_tips, enableApiSmsQuery) { enableApiSmsQuery = it; if (it) XToastUtils.info(getString(R.string.api_location_permission_tips)) }
                    apiSwitchRow(R.string.api_sms_send, R.string.api_sms_send_tips, enableApiSmsSend) { enableApiSmsSend = it; if (it) XToastUtils.info(getString(R.string.api_location_permission_tips)) }
                    apiSwitchRow(R.string.api_call_query, R.string.api_call_query_tips, enableApiCallQuery) { enableApiCallQuery = it; if (it) XToastUtils.info(getString(R.string.api_location_permission_tips)) }
                    apiSwitchRow(R.string.api_contact_query, R.string.api_contact_query_tips, enableApiContactQuery) { enableApiContactQuery = it; if (it) XToastUtils.info(getString(R.string.api_location_permission_tips)) }
                    apiSwitchRow(R.string.api_contact_add, R.string.api_contact_add_tips, enableApiContactAdd) { enableApiContactAdd = it; if (it) XToastUtils.info(getString(R.string.api_location_permission_tips)) }
                    apiSwitchRow(R.string.api_wol, R.string.api_wol_tips, enableApiWol) { enableApiWol = it }
                    apiSwitchRow(R.string.api_location, R.string.api_location_tips, enableApiLocation) { enableApiLocation = it; if (it) XToastUtils.info(getString(R.string.api_location_permission_tips)) }
                    apiSwitchRow(R.string.api_battery_query, R.string.api_battery_query_tips, enableApiBatteryQuery) { enableApiBatteryQuery = it }

                    Spacer(modifier = Modifier.height(24.dp))

                    // 描述
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        CupertinoText(
                            text = description.toString(),
                            style = CupertinoTheme.typography.caption1,
                            color = CupertinoTheme.colorScheme.secondaryLabel,
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // 底部按钮
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
                    ) {
                        CupertinoButton(
                            onClick = {
                                // 删除 - 返回上一页
                                popToBack()
                            },
                            size = CupertinoButtonSize.Small,
                            colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.filledButtonColors(),
                        ) {
                            CupertinoText(text = getString(R.string.discard))
                        }

                        CupertinoButton(
                            onClick = {
                                // 保存
                                val settingVo = HttpServerSetting(
                                    description = description.toString(),
                                    action = if (isStartServer) "start" else "stop",
                                    enableApiClone = enableApiClone,
                                    enableApiSmsSend = enableApiSmsSend,
                                    enableApiSmsQuery = enableApiSmsQuery,
                                    enableApiCallQuery = enableApiCallQuery,
                                    enableApiContactQuery = enableApiContactQuery,
                                    enableApiContactAdd = enableApiContactAdd,
                                    enableApiWol = enableApiWol,
                                    enableApiLocation = enableApiLocation,
                                    enableApiBatteryQuery = enableApiBatteryQuery,
                                )
                                val intent = Intent()
                                intent.putExtra(KEY_BACK_DESCRIPTION_ACTION, settingVo.description)
                                intent.putExtra(KEY_BACK_DATA_ACTION, Gson().toJson(settingVo))
                                setFragmentResult(TASK_ACTION_HTTPSERVER, intent)
                                popToBack()
                            },
                            size = CupertinoButtonSize.Small,
                            colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors(),
                        ) {
                            CupertinoText(text = getString(R.string.submit))
                        }

                        CupertinoButton(
                            onClick = {
                                // 测试
                                XToastUtils.info("HttpServer 测试")
                            },
                            size = CupertinoButtonSize.Small,
                            colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors(),
                        ) {
                            CupertinoText(text = getString(R.string.test))
                        }
                    }
                }
            }
        }
    }

    // API 开关行
    @Composable
    private fun apiSwitchRow(titleRes: Int, tipsRes: Int, checked: Boolean, onChange: (Boolean) -> Unit) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CupertinoText(
                    text = getString(titleRes),
                    style = CupertinoTheme.typography.body,
                )
                Spacer(modifier = Modifier.width(8.dp))
                CupertinoSwitch(
                    checked = checked,
                    onCheckedChange = onChange,
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            CupertinoText(
                text = getString(tipsRes),
                style = CupertinoTheme.typography.caption1,
                color = CupertinoTheme.colorScheme.secondaryLabel,
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
    }
}
