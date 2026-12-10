package cn.ppps.forwarder.fragment.action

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Slider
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
import cn.ppps.forwarder.core.Core
import cn.ppps.forwarder.databinding.FragmentTasksActionRuleBinding
import cn.ppps.forwarder.database.entity.Rule
import cn.ppps.forwarder.entity.MsgInfo
import cn.ppps.forwarder.entity.TaskSetting
import cn.ppps.forwarder.entity.action.RuleSetting
import cn.ppps.forwarder.utils.KEY_BACK_DATA_ACTION
import cn.ppps.forwarder.utils.KEY_BACK_DESCRIPTION_ACTION
import cn.ppps.forwarder.utils.KEY_EVENT_DATA_ACTION
import cn.ppps.forwarder.utils.Log
import cn.ppps.forwarder.utils.TASK_ACTION_RULE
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
import io.github.robinpcrd.cupertino.CupertinoSwitch
import io.github.robinpcrd.cupertino.CupertinoText
import io.github.robinpcrd.cupertino.ExperimentalCupertinoApi
import io.github.robinpcrd.cupertino.theme.CupertinoTheme
import io.reactivex.SingleObserver
import io.reactivex.android.schedulers.AndroidSchedulers
import io.reactivex.disposables.Disposable
import io.reactivex.schedulers.Schedulers
import java.util.Date

@Page(name = "Rule")
class RuleFragment : BaseFragment<FragmentTasksActionRuleBinding?>() {

    private val TAG: String = RuleFragment::class.java.simpleName

    @JvmField
    @AutoWired(name = KEY_EVENT_DATA_ACTION)
    var eventData: String? = null

    // 所有转发规则
    private var ruleListAll = mutableListOf<Rule>()
    // 已选转发规则列表
    private var ruleListSelected = mutableListOf<Rule>()
    private var ruleId = 0L

    override fun initArgs() {
        XRouter.getInstance().inject(this)
    }

    override fun viewBindingInflate(
        inflater: LayoutInflater,
        container: ViewGroup,
    ): FragmentTasksActionRuleBinding {
        return FragmentTasksActionRuleBinding.inflate(inflater, container, false)
    }

    override fun initTitle(): TitleBar? {
        val titleBar = super.initTitle()!!.setImmersive(false)
        titleBar.setTitle(R.string.task_rule)
        return titleBar
    }

    override fun initViews() {
        Log.d(TAG, "initViews eventData:$eventData")
        if (eventData != null) {
            val settingVo = Gson().fromJson(eventData, RuleSetting::class.java)
            Log.d(TAG, settingVo.ruleList.toString())
            ruleListSelected.clear()
            ruleListSelected.addAll(settingVo.ruleList)
            ruleId = settingVo.ruleList.firstOrNull()?.id ?: 0L
            Log.d(TAG, "initViews settingVo:$settingVo")
        }

        // 获取转发规则列表
        getRuleList()

        // 设置 Compose 内容
        binding!!.composeRule.setContent {
            RuleContent()
        }
    }

    private fun getRuleList() {
        Core.rule.getAll()
            .subscribeOn(Schedulers.io())
            .observeOn(AndroidSchedulers.mainThread())
            .subscribe(object : SingleObserver<List<Rule>> {
                override fun onSubscribe(d: Disposable) {}

                override fun onError(e: Throwable) {
                    e.printStackTrace()
                    Log.e(TAG, "getRuleList error: ${e.message}")
                }

                override fun onSuccess(ruleList: List<Rule>) {
                    if (ruleList.isEmpty()) {
                        XToastUtils.error(R.string.add_rule_first)
                        return
                    }
                    ruleListAll.clear()
                    ruleListAll.addAll(ruleList)
                }
            })
    }

    @OptIn(ExperimentalCupertinoApi::class)
    @Composable
    private fun RuleContent() {
        var isEnabled by remember { mutableStateOf(true) }

        // 从 eventData 恢复状态
        var restored by remember { mutableStateOf(false) }
        if (!restored && eventData != null) {
            restored = true
            try {
                val settingVo = Gson().fromJson(eventData, RuleSetting::class.java)
                isEnabled = settingVo.status == 1
            } catch (e: Exception) {
                Log.d(TAG, "restore eventData error: ${e.message}")
            }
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
                            text = getString(R.string.task_rule),
                            style = CupertinoTheme.typography.headline,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        CupertinoText(
                            text = getString(R.string.task_rule_tips),
                            style = CupertinoTheme.typography.caption1,
                            color = CupertinoTheme.colorScheme.secondaryLabel,
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 启用/禁用开关
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CupertinoSwitch(
                            checked = isEnabled,
                            onCheckedChange = { isEnabled = it },
                        )
                        CupertinoText(
                            text = if (isEnabled) getString(R.string.enable) else getString(R.string.disable),
                            style = CupertinoTheme.typography.body,
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 指定规则选择
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        CupertinoText(
                            text = getString(R.string.specified_rule),
                            style = CupertinoTheme.typography.body,
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        // 可用规则按钮列表
                        if (ruleListAll.isNotEmpty()) {
                            LazyColumn(
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                items(ruleListAll) { rule ->
                                    val isSelected = ruleListSelected.any { it.id == rule.id }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        CupertinoButton(
                                            onClick = {
                                                if (!isSelected) {
                                                    ruleListSelected.add(rule)
                                                }
                                            },
                                            size = CupertinoButtonSize.Small,
                                            colors = if (isSelected) {
                                                io.github.robinpcrd.cupertino.CupertinoButtonDefaults.filledButtonColors()
                                            } else {
                                                io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors()
                                            },
                                        ) {
                                            CupertinoText(text = rule.getName(false))
                                        }
                                    }
                                }
                            }
                        } else {
                            CupertinoText(
                                text = getString(R.string.add_rule_first),
                                style = CupertinoTheme.typography.caption1,
                                color = CupertinoTheme.colorScheme.secondaryLabel,
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // 已选规则列表
                        CupertinoText(
                            text = "已选规则 (${ruleListSelected.size})",
                            style = CupertinoTheme.typography.caption1,
                            color = CupertinoTheme.colorScheme.secondaryLabel,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            items(ruleListSelected) { rule ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    CupertinoText(
                                        text = rule.getName(false),
                                        style = CupertinoTheme.typography.body,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    CupertinoButton(
                                        onClick = {
                                            ruleListSelected.removeAll { it.id == rule.id }
                                        },
                                        size = CupertinoButtonSize.Small,
                                        colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.filledButtonColors(),
                                    ) {
                                        CupertinoText(text = getString(R.string.discard))
                                    }
                                }
                            }
                        }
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
                                if (ruleListSelected.isEmpty()) {
                                    XToastUtils.error(getString(R.string.new_rule_first))
                                    return@CupertinoButton
                                }
                                val status = if (isEnabled) 1 else 0
                                val settingVo = RuleSetting(
                                    description = buildDescription(status),
                                    status = status,
                                    ruleList = ruleListSelected.toList(),
                                )
                                val intent = Intent()
                                intent.putExtra(KEY_BACK_DESCRIPTION_ACTION, settingVo.description)
                                intent.putExtra(KEY_BACK_DATA_ACTION, Gson().toJson(settingVo))
                                setFragmentResult(TASK_ACTION_RULE, intent)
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
                                if (ruleListSelected.isEmpty()) {
                                    XToastUtils.error(getString(R.string.new_rule_first))
                                    return@CupertinoButton
                                }
                                val status = if (isEnabled) 1 else 0
                                val settingVo = RuleSetting(
                                    description = buildDescription(status),
                                    status = status,
                                    ruleList = ruleListSelected.toList(),
                                )
                                val taskAction = TaskSetting(
                                    TASK_ACTION_RULE,
                                    getString(R.string.task_rule),
                                    settingVo.description,
                                    Gson().toJson(settingVo),
                                    requestCode,
                                )
                                val taskActionsJson = Gson().toJson(arrayListOf(taskAction))
                                val msgInfo = MsgInfo(
                                    "task",
                                    getString(R.string.task_rule),
                                    settingVo.description,
                                    Date(),
                                    getString(R.string.task_rule),
                                )
                                val actionData = androidx.work.Data.Builder()
                                    .putLong(TaskWorker.TASK_ID, 0)
                                    .putString(TaskWorker.TASK_ACTIONS, taskActionsJson)
                                    .putString(TaskWorker.MSG_INFO, Gson().toJson(msgInfo))
                                    .build()
                                val actionRequest = androidx.work.OneTimeWorkRequestBuilder<cn.ppps.forwarder.workers.ActionWorker>()
                                    .setInputData(actionData)
                                    .build()
                                androidx.work.WorkManager.getInstance().enqueue(actionRequest)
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

    private fun buildDescription(status: Int): String {
        val desc = StringBuilder()
        desc.append(if (status == 1) getString(R.string.enable) else getString(R.string.disable))
        desc.append(getString(R.string.menu_rules))
        desc.append(", ")
        desc.append(getString(R.string.specified_rule))
        desc.append(": ")
        desc.append(ruleListSelected.joinToString(",") { "[${it.id}]${it.getName(false)}" })
        return desc.toString()
    }
}
