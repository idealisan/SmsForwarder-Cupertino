package cn.ppps.forwarder.fragment.condition

import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import cn.ppps.forwarder.databinding.FragmentTasksConditionNetworkBinding
import cn.ppps.forwarder.entity.condition.NetworkSetting
import cn.ppps.forwarder.utils.KEY_BACK_DATA_CONDITION
import cn.ppps.forwarder.utils.KEY_BACK_DESCRIPTION_CONDITION
import cn.ppps.forwarder.utils.KEY_EVENT_DATA_CONDITION
import cn.ppps.forwarder.utils.Log
import cn.ppps.forwarder.utils.TASK_CONDITION_NETWORK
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

@Page(name = "Network")
class NetworkFragment : BaseFragment<FragmentTasksConditionNetworkBinding?>() {

    private val TAG: String = NetworkFragment::class.java.simpleName

    @JvmField
    @AutoWired(name = KEY_EVENT_DATA_CONDITION)
    var eventData: String? = null

    override fun initArgs() {
        XRouter.getInstance().inject(this)
    }

    override fun viewBindingInflate(
        inflater: LayoutInflater,
        container: ViewGroup,
    ): FragmentTasksConditionNetworkBinding {
        return FragmentTasksConditionNetworkBinding.inflate(inflater, container, false)
    }

    override fun initTitle(): TitleBar? {
        val titleBar = super.initTitle()!!.setImmersive(false)
        titleBar.setTitle(R.string.task_network)
        return titleBar
    }

    override fun initViews() {
        binding!!.composeNetwork.setContent {
            NetworkContent()
        }
    }

    @OptIn(ExperimentalCupertinoApi::class)
    @Composable
    private fun NetworkContent() {
        // networkState: 0=无网络, 1=移动网络, 2=WiFi, 3=以太网, 4=未知
        var networkState by remember { mutableStateOf(0) }
        var dataSimSlot by remember { mutableStateOf(0) } // 0=不限, 1=SIM1, 2=SIM2
        var wifiSsid by remember { mutableStateOf("") }

        // 从 eventData 恢复设置
        var restored by remember { mutableStateOf(false) }
        if (!restored && eventData != null) {
            restored = true
            try {
                val settingVo = Gson().fromJson(eventData, NetworkSetting::class.java)
                networkState = settingVo.networkState
                dataSimSlot = settingVo.dataSimSlot
                wifiSsid = settingVo.wifiSsid
            } catch (e: Exception) {
                Log.d(TAG, "restore eventData error: ${e.message}")
            }
        }

        // 计算描述
        val description = String.format(
            getString(R.string.network_state),
            when (networkState) {
                0 -> getString(R.string.no_network)
                1 -> getString(R.string.net_mobile)
                2 -> getString(R.string.net_wifi)
                3 -> getString(R.string.net_ethernet)
                else -> getString(R.string.net_unknown)
            }
        ) + when {
            networkState == 1 && dataSimSlot != 0 -> ", ${getString(R.string.data_sim_index)}: SIM-$dataSimSlot"
            networkState == 2 && wifiSsid.isNotEmpty() -> ", ${getString(R.string.wifi_ssid)}: $wifiSsid"
            else -> ""
        }

        val showSimSlot = networkState == 1
        val showWifiSsid = networkState == 2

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
                            text = getString(R.string.task_network),
                            style = CupertinoTheme.typography.headline,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        CupertinoText(
                            text = getString(R.string.task_network_tips),
                            style = CupertinoTheme.typography.caption1,
                            color = CupertinoTheme.colorScheme.secondaryLabel,
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 网络状态单选
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            val states = listOf(
                                Pair(0, R.string.no_network),
                                Pair(1, R.string.net_mobile),
                                Pair(2, R.string.net_wifi),
                                Pair(3, R.string.net_ethernet),
                                Pair(4, R.string.net_unknown),
                            )
                            states.forEach { (state, strRes) ->
                                val isSelected = networkState == state
                                CupertinoButton(
                                    onClick = { networkState = state },
                                    size = CupertinoButtonSize.Small,
                                    colors = if (isSelected) {
                                        io.github.robinpcrd.cupertino.CupertinoButtonDefaults.filledButtonColors()
                                    } else {
                                        io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors()
                                    },
                                ) {
                                    CupertinoText(text = getString(strRes))
                                }
                            }
                        }
                    }

                    // 移动网络数据卡槽
                    if (showSimSlot) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                        ) {
                            CupertinoText(
                                text = getString(R.string.data_sim_index),
                                style = CupertinoTheme.typography.body,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
                            ) {
                                val simOptions = listOf(
                                    Pair(0, R.string.sim_any),
                                    Pair(1, R.string.sim_1),
                                    Pair(2, R.string.sim_2),
                                )
                                simOptions.forEach { (slot, strRes) ->
                                    val isSelected = dataSimSlot == slot
                                    CupertinoButton(
                                        onClick = { dataSimSlot = slot },
                                        size = CupertinoButtonSize.Small,
                                        colors = if (isSelected) {
                                            io.github.robinpcrd.cupertino.CupertinoButtonDefaults.filledButtonColors()
                                        } else {
                                            io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors()
                                        },
                                    ) {
                                        CupertinoText(text = getString(strRes))
                                    }
                                }
                            }
                        }
                    }

                    // WiFi SSID
                    if (showWifiSsid) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                        ) {
                            CupertinoText(
                                text = getString(R.string.wifi_ssid),
                                style = CupertinoTheme.typography.body,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            // 使用 Material 文本输入框（Cupertino 暂无原生文本输入，保留原生 EditText 通过 ComposeView 嵌入较复杂，此处用简单文本展示+占位）
                            // 为保持 iOS 风格，先用普通文本输入占位，后续可替换为 Compose 文本输入
                            androidx.compose.material3.TextField(
                                value = wifiSsid,
                                onValueChange = { wifiSsid = it },
                                label = { CupertinoText(text = getString(R.string.wifi_ssid_hint)) },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                            )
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
                                val settingVo = NetworkSetting(networkState, dataSimSlot, wifiSsid)
                                val intent = Intent()
                                intent.putExtra(KEY_BACK_DESCRIPTION_CONDITION, settingVo.description)
                                intent.putExtra(KEY_BACK_DATA_CONDITION, Gson().toJson(settingVo))
                                setFragmentResult(TASK_CONDITION_NETWORK, intent)
                                popToBack()
                            },
                            size = CupertinoButtonSize.Small,
                            colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors(),
                        ) {
                            CupertinoText(text = getString(R.string.submit))
                        }
                    }
                }
            }
        }
    }
}
