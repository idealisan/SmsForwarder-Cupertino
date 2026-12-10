package cn.ppps.forwarder.fragment

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import cn.ppps.forwarder.R
import cn.ppps.forwarder.core.BaseFragment
import cn.ppps.forwarder.database.AppDatabase
import cn.ppps.forwarder.database.entity.Task
import cn.ppps.forwarder.database.viewmodel.TaskViewModel
import cn.ppps.forwarder.databinding.FragmentTasksBinding
import cn.ppps.forwarder.utils.KEY_TASK_CLONE
import cn.ppps.forwarder.utils.KEY_TASK_ID
import cn.ppps.forwarder.utils.Log
import cn.ppps.forwarder.utils.STATUS_OFF
import cn.ppps.forwarder.utils.XToastUtils
import com.xuexiang.xpage.annotation.Page
import com.xuexiang.xpage.core.PageOption
import com.xuexiang.xui.widget.actionbar.TitleBar
import io.github.robinpcrd.cupertino.CupertinoAlertDialog
import io.github.robinpcrd.cupertino.CupertinoButton
import io.github.robinpcrd.cupertino.CupertinoButtonSize
import io.github.robinpcrd.cupertino.CupertinoSurface
import io.github.robinpcrd.cupertino.CupertinoSwitch
import io.github.robinpcrd.cupertino.CupertinoText
import io.github.robinpcrd.cupertino.ExperimentalCupertinoApi
import io.github.robinpcrd.cupertino.default
import io.github.robinpcrd.cupertino.destructive
import io.github.robinpcrd.cupertino.theme.CupertinoTheme

@Page(name = "自动任务")
class TasksFragment : BaseFragment<FragmentTasksBinding?>() {

    private val TAG: String = TasksFragment::class.java.simpleName
    private val viewModel: TaskViewModel = TaskViewModel(
        AppDatabase.getInstance(requireContext()).taskDao()
    )
    private var currentType: String = "mine"
    private var showDeleteConfirm by mutableStateOf(false)
    private var taskToDelete: Long? = null

    override fun viewBindingInflate(
        inflater: LayoutInflater,
        container: ViewGroup,
    ): FragmentTasksBinding {
        return FragmentTasksBinding.inflate(inflater, container, false)
    }

    override fun initTitle(): TitleBar? {
        val titleBar = super.initTitle()!!.setImmersive(false)
        titleBar.setTitle(R.string.menu_tasks)
        titleBar.addAction(object : com.xuexiang.xui.widget.actionbar.TitleBar.ImageAction(R.drawable.ic_add) {
            override fun performAction(view: View) {
                openNewPage(TasksEditFragment::class.java)
            }
        })
        return titleBar
    }

    override fun initViews() {
        binding!!.composeTasks.setContent {
            TasksContent(viewModel) { type ->
                currentType = type
                viewModel.setType(type)
            }
        }
    }

    @OptIn(ExperimentalCupertinoApi::class)
    @Composable
    private fun TasksContent(
        viewModel: TaskViewModel,
        onTypeChanged: (String) -> Unit,
    ) {
        val tabTitles = listOf("自定义", "固定")
        val selectedIndex by remember {
            mutableStateOf(if (currentType == "mine") 0 else 1)
        }

        val tasks by viewModel.tasks.collectAsState(initial = emptyList())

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
                                val isSelected = selectedIndex == index
                                CupertinoButton(
                                    onClick = {
                                        val type = if (index == 0) "mine" else "fixed"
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

                    // 任务列表
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        items(
                            items = tasks,
                            key = { it.id.toString() },
                        ) { task ->
                            TaskItem(
                                task = task,
                                onToggle = { newStatus ->
                                    Log.d(TAG, "toggle: ${task.id}, $newStatus")
                                    viewModel.updateStatus(task.id, newStatus)
                                },
                                onCopy = {
                                    PageOption.to(TasksEditFragment::class.java)
                                        .setNewActivity(true)
                                        .putLong(KEY_TASK_ID, task.id)
                                        .putBoolean(KEY_TASK_CLONE, true)
                                        .open(this@TasksFragment)
                                },
                                onEdit = {
                                    PageOption.to(TasksEditFragment::class.java)
                                        .setNewActivity(true)
                                        .putLong(KEY_TASK_ID, task.id)
                                        .open(this@TasksFragment)
                                },
                                onDelete = {
                                    taskToDelete = task.id
                                    showDeleteConfirm = true
                                },
                            )
                        }
                    }

                    // 空状态
                    if (tasks.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 40.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            CupertinoText(
                                text = "暂无自动任务",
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
                        title = { CupertinoText(text = "删除任务") },
                        message = { CupertinoText(text = "确定要删除这个自动任务吗？") },
                        buttons = {
                            default(onClick = { showDeleteConfirm = false }) {
                                CupertinoText(text = "取消")
                            }
                            destructive(onClick = {
                                taskToDelete?.let { id ->
                                    viewModel.delete(id)
                                    XToastUtils.success(R.string.delete_task_toast)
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
    private fun TaskItem(
        task: Task,
        onToggle: (Int) -> Unit,
        onCopy: () -> Unit,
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
                        text = task.name,
                        style = CupertinoTheme.typography.body,
                        maxLines = 2,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    CupertinoText(
                        text = task.description,
                        style = CupertinoTheme.typography.caption1,
                        color = CupertinoTheme.colorScheme.secondaryLabel,
                        maxLines = 1,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    CupertinoSwitch(
                        checked = task.status != STATUS_OFF,
                        onCheckedChange = { checked ->
                            onToggle(if (checked) 1 else 0)
                        },
                    )

                    CupertinoButton(
                        onClick = { onCopy() },
                        size = CupertinoButtonSize.Small,
                        colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors(),
                    ) {
                        CupertinoText(text = "复制")
                    }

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

            androidx.compose.foundation.layout.Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .padding(horizontal = 12.dp)
                    .background(CupertinoTheme.colorScheme.separator),
            )
        }
    }
}
