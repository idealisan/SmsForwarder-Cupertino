package cn.ppps.forwarder.fragment

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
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
import cn.ppps.forwarder.database.entity.Sender
import cn.ppps.forwarder.database.viewmodel.SenderViewModel
import cn.ppps.forwarder.databinding.FragmentSendersBinding
import cn.ppps.forwarder.fragment.senders.DingtalkGroupRobotFragment
import cn.ppps.forwarder.utils.KEY_SENDER_ID
import cn.ppps.forwarder.utils.KEY_SENDER_TYPE
import cn.ppps.forwarder.utils.TYPE_DINGTALK_GROUP_ROBOT
import cn.ppps.forwarder.utils.XToastUtils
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

@Page(name = "发送通道")
class SendersFragment : BaseFragment<FragmentSendersBinding?>() {

    private val viewModel: SenderViewModel = SenderViewModel(
        AppDatabase.getInstance(requireContext()).senderDao()
    )
    private var currentStatus: Int = 1
    private var showDeleteConfirm by mutableStateOf(false)
    private var senderToDelete: Long? = null

    override fun viewBindingInflate(
        inflater: LayoutInflater,
        container: ViewGroup,
    ): FragmentSendersBinding {
        return FragmentSendersBinding.inflate(inflater, container, false)
    }

    override fun initTitle(): TitleBar? {
        val titleBar = super.initTitle()!!.setImmersive(false)
        titleBar.setTitle(R.string.menu_senders)
        titleBar.addAction(object : com.xuexiang.xui.widget.actionbar.TitleBar.ImageAction(R.drawable.ic_add) {
            override fun performAction(view: View) {
                PageOption.to(DingtalkGroupRobotFragment::class.java)
                    .setNewActivity(true)
                    .putInt(KEY_SENDER_TYPE, TYPE_DINGTALK_GROUP_ROBOT)
                    .open(this@SendersFragment)
            }
        })
        return titleBar
    }

    override fun initViews() {
        binding!!.composeSenders.setContent {
            SendersContent(viewModel) { status ->
                currentStatus = status
                viewModel.setStatus(status)
            }
        }
    }

    @OptIn(ExperimentalCupertinoApi::class)
    @Composable
    private fun SendersContent(
        viewModel: SenderViewModel,
        onStatusChanged: (Int) -> Unit,
    ) {
        val statusTitles = listOf("启用", "停用")
        val selectedIndex by remember {
            mutableStateOf(if (currentStatus == 1) 0 else 1)
        }

        val senders by viewModel.senders.collectAsState(initial = emptyList<Sender>())

        CupertinoTheme {
            CupertinoSurface(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // 状态切换
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            statusTitles.forEachIndexed { index, title ->
                                val isSelected = selectedIndex == index
                                CupertinoButton(
                                    onClick = {
                                        val status = if (index == 0) 1 else 0
                                        currentStatus = status
                                        onStatusChanged(status)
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

                    // 通道列表
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        items(
                            items = senders,
                            key = { it.id.toString() },
                        ) { senderItem: Sender ->
                            SenderItem(
                                sender = senderItem,
                                onEdit = {
                                    PageOption.to(DingtalkGroupRobotFragment::class.java)
                                        .setNewActivity(true)
                                        .putLong(KEY_SENDER_ID, senderItem.id)
                                        .putInt(KEY_SENDER_TYPE, senderItem.type)
                                        .open(this@SendersFragment)
                                },
                                onDelete = {
                                    senderToDelete = senderItem.id
                                    showDeleteConfirm = true
                                },
                            )
                        }
                    }

                    // 空状态
                    if (senders.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 40.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            CupertinoText(
                                text = "暂无发送通道",
                                style = CupertinoTheme.typography.footnote,
                                color = CupertinoTheme.colorScheme.secondaryLabel,
                            )
                        }
                    }
                }

                // 删除确认对话框
                if (showDeleteConfirm) {
                    CupertinoAlertDialog(
                        onDismissRequest = { showDeleteConfirm = false },
                        title = { CupertinoText(text = "删除通道") },
                        message = { CupertinoText(text = "确定要删除这条发送通道吗？") },
                        buttons = {
                            default(onClick = { showDeleteConfirm = false }) {
                                CupertinoText(text = "取消")
                            }
                            destructive(onClick = {
                                senderToDelete?.let { id ->
                                    viewModel.delete(id)
                                    XToastUtils.success(R.string.delete_sender_toast)
                                }
                                showDeleteConfirm = false
                            }) {
                                CupertinoText(text = "删除")
                            }
                        }
                    )
                }
            }
        }
    }

    @OptIn(ExperimentalCupertinoApi::class)
    @Composable
    private fun SenderItem(
        sender: Sender,
        onEdit: () -> Unit,
        onDelete: () -> Unit,
    ) {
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
                    ),
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CupertinoText(
                        text = sender.name,
                        style = CupertinoTheme.typography.body,
                        maxLines = 2,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    CupertinoText(
                        text = when (sender.type) {
                            1 -> "钉钉群机器人"
                            2 -> "Email"
                            else -> "通道"
                        },
                        style = CupertinoTheme.typography.caption1,
                        color = CupertinoTheme.colorScheme.secondaryLabel,
                        maxLines = 1,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    CupertinoButton(
                        onClick = { onEdit() },
                        size = CupertinoButtonSize.Small,
                        colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors(),
                    ) {
                        CupertinoText(text = "编辑")
                    }

                    CupertinoButton(
                        onClick = { onDelete() },
                        size = CupertinoButtonSize.Small,
                        colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.filledButtonColors(),
                    ) {
                        CupertinoText(text = "删除")
                    }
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
}
