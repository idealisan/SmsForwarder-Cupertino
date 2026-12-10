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
import cn.ppps.forwarder.database.entity.Rule
import cn.ppps.forwarder.database.viewmodel.RuleViewModel
import cn.ppps.forwarder.databinding.FragmentRulesBinding
import cn.ppps.forwarder.utils.KEY_RULE_ID
import cn.ppps.forwarder.utils.KEY_RULE_TYPE
import cn.ppps.forwarder.utils.XToastUtils
import com.xuexiang.xpage.annotation.Page
import com.xuexiang.xpage.core.PageOption
import com.xuexiang.xui.widget.actionbar.TitleBar
import io.github.robinpcrd.cupertino.CupertinoAlertDialog
import io.github.robinpcrd.cupertino.CupertinoButton
import io.github.robinpcrd.cupertino.CupertinoButtonSize
import io.github.robinpcrd.cupertino.CupertinoIcon
import io.github.robinpcrd.cupertino.CupertinoSurface
import io.github.robinpcrd.cupertino.CupertinoText
import io.github.robinpcrd.cupertino.ExperimentalCupertinoApi
import io.github.robinpcrd.cupertino.default
import io.github.robinpcrd.cupertino.destructive
import io.github.robinpcrd.cupertino.theme.CupertinoTheme

@Page(name = "转发规则")
class RulesFragment : BaseFragment<FragmentRulesBinding?>() {

    private val viewModel: RuleViewModel = RuleViewModel(
        AppDatabase.getInstance(requireContext()).ruleDao()
    )
    private var currentType: String = "sms"
    private var showDeleteConfirm by mutableStateOf(false)
    private var ruleToDelete: Long? = null

    override fun viewBindingInflate(
        inflater: LayoutInflater,
        container: ViewGroup,
    ): FragmentRulesBinding {
        return FragmentRulesBinding.inflate(inflater, container, false)
    }

    override fun initTitle(): TitleBar? {
        val titleBar = super.initTitle()!!.setImmersive(false)
        titleBar.setTitle(R.string.menu_rules)
        titleBar.addAction(object : com.xuexiang.xui.widget.actionbar.TitleBar.ImageAction(R.drawable.ic_add) {
            override fun performAction(view: View) {
                PageOption.to(RulesEditFragment::class.java)
                    .putString(KEY_RULE_TYPE, currentType)
                    .setNewActivity(true)
                    .open(this@RulesFragment)
            }
        })
        return titleBar
    }

    override fun initViews() {
        binding!!.composeRules.setContent {
            RulesContent(viewModel) { type ->
                currentType = type
                viewModel.setType(type)
            }
        }
    }

    @OptIn(ExperimentalCupertinoApi::class)
    @Composable
    private fun RulesContent(
        viewModel: RuleViewModel,
        onTypeChanged: (String) -> Unit,
    ) {
        val tabTitles = listOf("短信", "通话", "应用")
        val selectedTabIndex by remember {
            mutableStateOf(if (currentType == "sms") 0 else if (currentType == "call") 1 else 2)
        }

        val rules by viewModel.rules.collectAsState(initial = emptyList())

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

                    // 规则列表
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        items(
                            items = rules,
                            key = { it.id.toString() },
                        ) { rule ->
                            RuleItem(
                                rule = rule,
                                onCopy = { /* 复制 */ },
                                onEdit = {
                                    PageOption.to(RulesEditFragment::class.java)
                                        .setNewActivity(true)
                                        .putLong(KEY_RULE_ID, rule.id)
                                        .putString(KEY_RULE_TYPE, rule.type)
                                        .open(this@RulesFragment)
                                },
                                onDelete = {
                                    ruleToDelete = rule.id
                                    showDeleteConfirm = true
                                },
                            )
                        }
                    }

                    // 空状态
                    if (rules.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 40.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            CupertinoText(
                                text = "暂无转发规则",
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
                        title = { CupertinoText(text = "删除规则") },
                        message = { CupertinoText(text = "确定要删除这条转发规则吗？") },
                        buttons = {
                            default(onClick = { showDeleteConfirm = false }) {
                                CupertinoText(text = "取消")
                            }
                            destructive(onClick = {
                                ruleToDelete?.let { id ->
                                    viewModel.delete(id)
                                    XToastUtils.success(R.string.delete_rule_toast)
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
    private fun RuleItem(
        rule: Rule,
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
                        text = when (rule.type) {
                            "call" -> "通话"
                            "app" -> "应用"
                            else -> "短信"
                        },
                        style = CupertinoTheme.typography.caption1,
                        color = CupertinoTheme.colorScheme.secondaryLabel,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                    ) {
                        CupertinoText(
                            text = if (rule.title.isNotBlank()) rule.title else rule.getName(false),
                            style = CupertinoTheme.typography.body,
                            maxLines = 2,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        CupertinoText(
                            text = rule.senderList.joinToString(", ") { it.name },
                            style = CupertinoTheme.typography.caption1,
                            color = CupertinoTheme.colorScheme.secondaryLabel,
                            maxLines = 1,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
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
