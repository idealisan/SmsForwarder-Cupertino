package cn.ppps.forwarder.fragment

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cn.ppps.forwarder.App
import cn.ppps.forwarder.R
import cn.ppps.forwarder.core.BaseFragment
import cn.ppps.forwarder.database.AppDatabase
import cn.ppps.forwarder.database.entity.MsgAndLogs
import cn.ppps.forwarder.database.viewmodel.MsgViewModel
import cn.ppps.forwarder.databinding.FragmentLogsBinding
import cn.ppps.forwarder.App.Companion.FORWARD_STATUS_MAP
import cn.ppps.forwarder.utils.XToastUtils
import com.xuexiang.xutil.data.DateUtils
import com.xuexiang.xpage.annotation.Page
import com.xuexiang.xpage.core.PageOption
import com.xuexiang.xui.widget.actionbar.TitleBar
import io.github.robinpcrd.cupertino.CupertinoAlertDialog
import io.github.robinpcrd.cupertino.CupertinoButton
import io.github.robinpcrd.cupertino.CupertinoButtonSize
import io.github.robinpcrd.cupertino.CupertinoSurface
import io.github.robinpcrd.cupertino.CupertinoText
import io.github.robinpcrd.cupertino.ExperimentalCupertinoApi
import io.github.robinpcrd.cupertino.default
import io.github.robinpcrd.cupertino.destructive
import io.github.robinpcrd.cupertino.theme.CupertinoTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Page(name = "转发日志")
class LogsFragment : BaseFragment<FragmentLogsBinding?>() {

    private val viewModel: MsgViewModel = MsgViewModel(
        AppDatabase.getInstance(requireContext()).msgDao()
    )
    private var currentType: String = "sms"
    private var showLogDetail by mutableStateOf(false)
    private var detailMsg: String = ""
    private var detailDeleteId: Long? = null
    private var showConfirmDelete by mutableStateOf(false)
    private var confirmDeleteId: Long? = null

    override fun viewBindingInflate(
        inflater: LayoutInflater,
        container: ViewGroup,
    ): FragmentLogsBinding {
        return FragmentLogsBinding.inflate(inflater, container, false)
    }

    override fun initTitle(): TitleBar? {
        val titleBar = super.initTitle()!!.setImmersive(false)
        titleBar.setTitle(R.string.menu_logs)
        titleBar.addAction(object : com.xuexiang.xui.widget.actionbar.TitleBar.ImageAction(R.drawable.ic_filter) {
            override fun performAction(view: View) {
                // 筛选功能先以简单提示占位，后续完善
                XToastUtils.info(getString(R.string.menu_logs))
            }
        })
        titleBar.addAction(object : com.xuexiang.xui.widget.actionbar.TitleBar.ImageAction(R.drawable.ic_delete) {
            override fun performAction(view: View) {
                showConfirmDelete = true
            }
        })
        return titleBar
    }

    override fun initViews() {
        binding!!.composeLogs.setContent {
            LogsContent(viewModel) { type ->
                currentType = type
                viewModel.setType(type)
            }
        }
    }

    @OptIn(ExperimentalCupertinoApi::class)
    @Composable
    private fun LogsContent(
        viewModel: MsgViewModel,
        onTypeChanged: (String) -> Unit,
    ) {
        val tabTitles = listOf("短信", "通话", "应用")
        val selectedTabIndex by remember {
            mutableStateOf(if (currentType == "sms") 0 else if (currentType == "call") 1 else 2)
        }

        val logs by viewModel.logs.collectAsState(initial = emptyList())

        CupertinoTheme {
            CupertinoSurface(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Tab 切换
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            tabTitles.forEachIndexed { index, title ->
                                val isSelected = selectedTabIndex == index
                                CupertinoButton(
                                    onClick = {
                                        val type = when (index) {
                                            0 -> "sms"
                                            1 -> "call"
                                            else -> "app"
                                        }
                                        currentType = type
                                        onTypeChanged(type)
                                    },
                                    enabled = !isSelected,
                                    size = CupertinoButtonSize.Small,
                                    colors = if (isSelected) {
                                        io.github.robinpcrd.cupertino.CupertinoButtonDefaults.filledButtonColors()
                                    } else {
                                        io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors()
                                    },
                                ) {
                                    CupertinoText(text = title)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // 日志列表
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        items(
                            items = logs,
                            key = { it.msg.id.toString() },
                        ) { item ->
                            LogItem(
                                item = item,
                                onDetail = {
                                    detailMsg = buildDetail(item)
                                    detailDeleteId = item.msg.id
                                    showLogDetail = true
                                },
                            )
                        }
                    }

                    // 空状态
                    if (logs.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 40.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            CupertinoText(
                                text = "暂无转发日志",
                                style = CupertinoTheme.typography.footnote,
                                color = CupertinoTheme.colorScheme.secondaryLabel,
                            )
                        }
                    }
                }

                // 日志详情对话框
                if (showLogDetail) {
                    CupertinoAlertDialog(
                        onDismissRequest = { showLogDetail = false },
                        title = { CupertinoText(text = "日志详情") },
                        message = { CupertinoText(text = detailMsg) },
                        buttons = {
                            default(onClick = { showLogDetail = false }) {
                                CupertinoText(text = "关闭")
                            }
                            destructive(onClick = {
                                detailDeleteId?.let { id ->
                                    viewModel.delete(id)
                                    XToastUtils.success(R.string.delete_log_toast)
                                }
                                showLogDetail = false
                            }) {
                                CupertinoText(text = "删除")
                            }
                        }
                    )
                }

                // 批量删除确认
                if (showConfirmDelete) {
                    CupertinoAlertDialog(
                        onDismissRequest = { showConfirmDelete = false },
                        title = { CupertinoText(text = "清空日志") },
                        message = { CupertinoText(text = "确定要清空当前类型的所有日志吗？") },
                        buttons = {
                            default(onClick = { showConfirmDelete = false }) {
                                CupertinoText(text = "取消")
                            }
                            destructive(onClick = {
                                viewModel.deleteAll()
                                XToastUtils.success("已清空")
                                showConfirmDelete = false
                            }) {
                                CupertinoText(text = "清空")
                            }
                        }
                    )
                }
            }
        }
    }

    @OptIn(ExperimentalCupertinoApi::class)
    @Composable
    private fun LogItem(
        item: MsgAndLogs,
        onDetail: () -> Unit,
    ) {
        val msg = item.msg
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .background(
                        color = CupertinoTheme.colorScheme.secondarySystemBackground,
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                    )
                    .clickable { onDetail() },
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CupertinoText(
                        text = msg.from.orEmpty(),
                        style = CupertinoTheme.typography.body,
                        maxLines = 2,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    CupertinoText(
                        text = msg.content.orEmpty(),
                        style = CupertinoTheme.typography.caption1,
                        color = CupertinoTheme.colorScheme.secondaryLabel,
                        maxLines = 1,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    val utcFormatter = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
                    CupertinoText(
                        text = DateUtils.date2String(msg.time, utcFormatter),
                        style = CupertinoTheme.typography.caption1,
                        color = CupertinoTheme.colorScheme.secondaryLabel,
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .padding(horizontal = 12.dp)
                    .background(CupertinoTheme.colorScheme.separator),
            )
        }
    }

    private fun buildDetail(item: MsgAndLogs): String {
        val msg = item.msg
        val sb = StringBuilder()
        sb.append("来自：").append(msg.from).append("\n\n")
        if (!msg.content.isNullOrEmpty()) {
            sb.append("内容：").append(msg.content).append("\n\n")
        }
        if (!msg.simInfo.isNullOrEmpty()) {
            sb.append("卡槽：").append(msg.simInfo).append("\n\n")
        }
        val utcFormatter = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
        sb.append("时间：").append(DateUtils.date2String(msg.time, utcFormatter)).append("\n\n")
        if (item.logsList.isNotEmpty()) {
            val log = item.logsList[0]
            sb.append("结果：").append(FORWARD_STATUS_MAP[log.forwardStatus] ?: "未知").append("\n")
            if (!log.forwardResponse.isNullOrEmpty()) {
                sb.append("响应：").append(log.forwardResponse)
            }
        }
        return sb.toString()
    }
}
