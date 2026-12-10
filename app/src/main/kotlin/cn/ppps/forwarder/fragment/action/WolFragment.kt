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
import androidx.compose.foundation.layout.width
import androidx.compose.material3.TextField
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
import cn.ppps.forwarder.databinding.FragmentTasksActionWolBinding
import cn.ppps.forwarder.entity.MsgInfo
import cn.ppps.forwarder.entity.TaskSetting
import cn.ppps.forwarder.entity.action.WolSetting
import cn.ppps.forwarder.utils.KEY_BACK_DATA_ACTION
import cn.ppps.forwarder.utils.KEY_BACK_DESCRIPTION_ACTION
import cn.ppps.forwarder.utils.KEY_EVENT_DATA_ACTION
import cn.ppps.forwarder.utils.Log
import cn.ppps.forwarder.utils.TASK_ACTION_WOL
import cn.ppps.forwarder.utils.TaskWorker
import cn.ppps.forwarder.utils.XToastUtils
import com.google.gson.Gson
import com.xuexiang.xpage.annotation.Page
import com.xuexiang.xrouter.annotation.AutoWired
import com.xuexiang.xrouter.launcher.XRouter
import com.xuexiang.xui.widget.actionbar.TitleBar
import io.github.robinpcrd.cupertino.CupertinoButton
import io.github.robinpcrd.cupertino.CupertinoButtonSize
import io.github.robinpcrd.cupertino.CupertinoSurface
import io.github.robinpcrd.cupertino.CupertinoText
import io.github.robinpcrd.cupertino.ExperimentalCupertinoApi
import io.github.robinpcrd.cupertino.theme.CupertinoTheme
import java.util.Date

@Page(name = "Wol")
class WolFragment : BaseFragment<FragmentTasksActionWolBinding?>() {

    private val TAG: String = WolFragment::class.java.simpleName

    @JvmField
    @AutoWired(name = KEY_EVENT_DATA_ACTION)
    var eventData: String? = null

    override fun initArgs() {
        XRouter.getInstance().inject(this)
    }

    override fun viewBindingInflate(
        inflater: LayoutInflater,
        container: ViewGroup,
    ): FragmentTasksActionWolBinding {
        return FragmentTasksActionWolBinding.inflate(inflater, container, false)
    }

    override fun initTitle(): TitleBar? {
        val titleBar = super.initTitle()!!.setImmersive(false)
        titleBar.setTitle(R.string.task_wol)
        return titleBar
    }

    override fun initViews() {
        binding!!.composeWol.setContent {
            WolContent()
        }
    }

    @OptIn(ExperimentalCupertinoApi::class)
    @Composable
    private fun WolContent() {
        var mac by remember { mutableStateOf("") }
        var ip by remember { mutableStateOf("") }
        var port by remember { mutableStateOf("") }
        var wakeMethod by remember { mutableStateOf(0) } // 0: API, 1: 直接

        // 从 eventData 恢复设置
        var restored by remember { mutableStateOf(false) }
        if (!restored && eventData != null) {
            restored = true
            try {
                val settingVo = Gson().fromJson(eventData, WolSetting::class.java)
                mac = settingVo.mac
                ip = settingVo.ip
                port = settingVo.port
                wakeMethod = settingVo.wakeMethod
            } catch (e: Exception) {
                Log.d(TAG, "restore eventData error: ${e.message}")
            }
        }

        // 计算描述
        val description = if (mac.isNotBlank()) getString(R.string.wol_description, mac) else ""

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
                            text = getString(R.string.task_wol),
                            style = CupertinoTheme.typography.headline,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        CupertinoText(
                            text = getString(R.string.task_wol_tips),
                            style = CupertinoTheme.typography.caption1,
                            color = CupertinoTheme.colorScheme.secondaryLabel,
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // MAC 地址输入
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        CupertinoText(
                            text = "MAC 地址",
                            style = CupertinoTheme.typography.body,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        TextField(
                            value = mac,
                            onValueChange = { mac = it },
                            label = { CupertinoText(text = "AA:BB:CC:DD:EE:FF") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // IP 地址输入
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        CupertinoText(
                            text = "IP 地址",
                            style = CupertinoTheme.typography.body,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        TextField(
                            value = ip,
                            onValueChange = { ip = it },
                            label = { CupertinoText(text = "192.168.1.100 (可选)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 端口输入
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        CupertinoText(
                            text = "端口号",
                            style = CupertinoTheme.typography.body,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        TextField(
                            value = port,
                            onValueChange = { port = it },
                            label = { CupertinoText(text = "7 或 9 (可选)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 唤醒方式单选
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        CupertinoText(
                            text = getString(R.string.wol_method),
                            style = CupertinoTheme.typography.body,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
                        ) {
                            val isApi = wakeMethod == 0
                            CupertinoButton(
                                onClick = { wakeMethod = 0 },
                                size = CupertinoButtonSize.Small,
                                colors = if (isApi) {
                                    io.github.robinpcrd.cupertino.CupertinoButtonDefaults.filledButtonColors()
                                } else {
                                    io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors()
                                },
                            ) {
                                CupertinoText(text = getString(R.string.wol_method_local_api))
                            }
                            val isDirect = wakeMethod == 1
                            CupertinoButton(
                                onClick = { wakeMethod = 1 },
                                size = CupertinoButtonSize.Small,
                                colors = if (isDirect) {
                                    io.github.robinpcrd.cupertino.CupertinoButtonDefaults.filledButtonColors()
                                } else {
                                    io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors()
                                },
                            ) {
                                CupertinoText(text = getString(R.string.wol_method_magic_packet))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // 描述
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        CupertinoText(
                            text = description,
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
                                val macVal = mac.trim()
                                val macRegex = getString(R.string.mac_regex).toRegex()
                                if (!macRegex.matches(macVal)) {
                                    XToastUtils.error(getString(R.string.mac_error))
                                    return@CupertinoButton
                                }

                                val ipVal = ip.trim()
                                if (ipVal.isNotBlank()) {
                                    val ipRegex = getString(R.string.ip_regex).toRegex()
                                    if (!ipRegex.matches(ipVal)) {
                                        XToastUtils.error(getString(R.string.ip_error))
                                        return@CupertinoButton
                                    }
                                }

                                val portVal = port.trim()
                                if (portVal.isNotBlank()) {
                                    val portRegex = getString(R.string.wol_port_regex).toRegex()
                                    if (!portRegex.matches(portVal)) {
                                        XToastUtils.error(getString(R.string.wol_port_error))
                                        return@CupertinoButton
                                    }
                                }

                                val settingVo = WolSetting(description, macVal, ipVal, portVal, wakeMethod)
                                val intent = Intent()
                                intent.putExtra(KEY_BACK_DESCRIPTION_ACTION, settingVo.description)
                                intent.putExtra(KEY_BACK_DATA_ACTION, Gson().toJson(settingVo))
                                setFragmentResult(TASK_ACTION_WOL, intent)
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
                                XToastUtils.info("Wol 测试: $mac")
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
}
