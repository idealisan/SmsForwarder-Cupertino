package cn.ppps.forwarder.fragment.condition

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
import cn.ppps.forwarder.databinding.FragmentTasksConditionLeaveAddressBinding
import cn.ppps.forwarder.entity.condition.LocationSetting
import cn.ppps.forwarder.utils.KEY_BACK_DATA_CONDITION
import cn.ppps.forwarder.utils.KEY_BACK_DESCRIPTION_CONDITION
import cn.ppps.forwarder.utils.KEY_EVENT_DATA_CONDITION
import cn.ppps.forwarder.utils.Log
import cn.ppps.forwarder.utils.TASK_CONDITION_LEAVE_ADDRESS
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

@Page(name = "LeaveAddress")
class LeaveAddressFragment : BaseFragment<FragmentTasksConditionLeaveAddressBinding?>() {

    private val TAG: String = LeaveAddressFragment::class.java.simpleName

    @JvmField
    @AutoWired(name = KEY_EVENT_DATA_CONDITION)
    var eventData: String? = null

    override fun initArgs() {
        XRouter.getInstance().inject(this)
    }

    override fun viewBindingInflate(
        inflater: LayoutInflater,
        container: ViewGroup,
    ): FragmentTasksConditionLeaveAddressBinding {
        return FragmentTasksConditionLeaveAddressBinding.inflate(inflater, container, false)
    }

    override fun initTitle(): TitleBar? {
        val titleBar = super.initTitle()!!.setImmersive(false)
        titleBar.setTitle(R.string.task_leave_address)
        return titleBar
    }

    override fun initViews() {
        binding!!.composeLeaveAddress.setContent {
            LeaveAddressContent()
        }
    }

    @OptIn(ExperimentalCupertinoApi::class)
    @Composable
    private fun LeaveAddressContent() {
        // calcType: "distance" 或 "address"
        var calcType by remember { mutableStateOf("distance") }
        var longitude by remember { mutableStateOf("0") }
        var latitude by remember { mutableStateOf("0") }
        var distance by remember { mutableStateOf("1") }
        var address by remember { mutableStateOf("") }

        // 从 eventData 恢复设置
        var restored by remember { mutableStateOf(false) }
        if (!restored && eventData != null) {
            restored = true
            try {
                val settingVo = Gson().fromJson(eventData, LocationSetting::class.java)
                calcType = settingVo.calcType
                longitude = settingVo.longitude.toString()
                latitude = settingVo.latitude.toString()
                distance = settingVo.distance.toString()
                address = settingVo.address
            } catch (e: Exception) {
                Log.d(TAG, "restore eventData error: ${e.message}")
            }
        }

        val showDistance = calcType == "distance"
        val showAddress = calcType == "address"

        // 计算描述
        val description = when {
            showDistance -> {
                try {
                    val lon = longitude.toDouble()
                    val lat = latitude.toDouble()
                    val dist = distance.toDouble()
                    getString(R.string.leave_address_distance_description, lon, lat, dist)
                } catch (e: Exception) {
                    getString(R.string.leave_address_distance_description, 0.0, 0.0, 0.0)
                }
            }
            showAddress -> {
                if (address.isNotEmpty()) getString(R.string.leave_address_keyword_description, address) else ""
            }
            else -> ""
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
                            text = getString(R.string.task_leave_address),
                            style = CupertinoTheme.typography.headline,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        CupertinoText(
                            text = getString(R.string.task_leave_address_tips),
                            style = CupertinoTheme.typography.caption1,
                            color = CupertinoTheme.colorScheme.secondaryLabel,
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 计算方式单选
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
                        ) {
                            val isDistance = calcType == "distance"
                            CupertinoButton(
                                onClick = { calcType = "distance" },
                                size = CupertinoButtonSize.Small,
                                colors = if (isDistance) {
                                    io.github.robinpcrd.cupertino.CupertinoButtonDefaults.filledButtonColors()
                                } else {
                                    io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors()
                                },
                            ) {
                                CupertinoText(text = getString(R.string.calc_type_distance))
                            }
                            val isAddress = calcType == "address"
                            CupertinoButton(
                                onClick = { calcType = "address" },
                                size = CupertinoButtonSize.Small,
                                colors = if (isAddress) {
                                    io.github.robinpcrd.cupertino.CupertinoButtonDefaults.filledButtonColors()
                                } else {
                                    io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors()
                                },
                            ) {
                                CupertinoText(text = getString(R.string.calc_type_address))
                            }
                        }
                    }

                    // 距离模式输入
                    if (showDistance) {
                        Spacer(modifier = Modifier.height(16.dp))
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
                                    text = getString(R.string.longitude),
                                    style = CupertinoTheme.typography.body,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                TextField(
                                    value = longitude,
                                    onValueChange = { longitude = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                CupertinoText(
                                    text = getString(R.string.latitude),
                                    style = CupertinoTheme.typography.body,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                TextField(
                                    value = latitude,
                                    onValueChange = { latitude = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            CupertinoButton(
                                onClick = {
                                    // 获取当前坐标（简化）
                                    XToastUtils.info("获取当前坐标")
                                },
                                size = CupertinoButtonSize.Small,
                                colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors(),
                            ) {
                                CupertinoText(text = getString(R.string.current_coordinates))
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                CupertinoText(
                                    text = getString(R.string.distance1),
                                    style = CupertinoTheme.typography.body,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                TextField(
                                    value = distance,
                                    onValueChange = { distance = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                )
                                CupertinoText(
                                    text = getString(R.string.distance2),
                                    style = CupertinoTheme.typography.body,
                                )
                            }
                        }
                    }

                    // 地址关键字模式输入
                    if (showAddress) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                        ) {
                            CupertinoText(
                                text = getString(R.string.keyword_to_address_1),
                                style = CupertinoTheme.typography.body,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            TextField(
                                value = address,
                                onValueChange = { address = it },
                                label = { CupertinoText(text = getString(R.string.keyword)) },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            CupertinoText(
                                text = getString(R.string.keyword_to_address_2),
                                style = CupertinoTheme.typography.caption1,
                                color = CupertinoTheme.colorScheme.secondaryLabel,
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
                                try {
                                    val lon = longitude.toDouble()
                                    val lat = latitude.toDouble()
                                    val dist = distance.toDouble()
                                    if (lat.isNaN() || lon.isNaN() || dist.isNaN()) {
                                        XToastUtils.error(getString(R.string.calc_type_distance_error))
                                        return@CupertinoButton
                                    }
                                } catch (e: Exception) {
                                    XToastUtils.error(getString(R.string.calc_type_distance_error))
                                    return@CupertinoButton
                                }

                                if (showAddress && address.isEmpty()) {
                                    XToastUtils.error(getString(R.string.calc_type_address_error))
                                    return@CupertinoButton
                                }

                                val settingVo = LocationSetting(
                                    description = description,
                                    type = "leave",
                                    calcType = calcType,
                                    longitude = longitude.toDoubleOrNull() ?: 0.0,
                                    latitude = latitude.toDoubleOrNull() ?: 0.0,
                                    distance = distance.toDoubleOrNull() ?: 0.0,
                                    address = address,
                                )
                                val intent = Intent()
                                intent.putExtra(KEY_BACK_DESCRIPTION_CONDITION, settingVo.description)
                                intent.putExtra(KEY_BACK_DATA_CONDITION, Gson().toJson(settingVo))
                                setFragmentResult(TASK_CONDITION_LEAVE_ADDRESS, intent)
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
