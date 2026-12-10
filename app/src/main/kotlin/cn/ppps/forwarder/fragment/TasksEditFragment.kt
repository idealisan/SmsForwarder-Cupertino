package cn.ppps.forwarder.fragment

import android.content.Intent
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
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
import cn.ppps.forwarder.core.Core
import cn.ppps.forwarder.databinding.FragmentTasksEditBinding
import cn.ppps.forwarder.database.entity.Task
import cn.ppps.forwarder.entity.TaskSetting
import cn.ppps.forwarder.entity.condition.CronSetting
import cn.ppps.forwarder.utils.KEY_BACK_CODE_ACTION
import cn.ppps.forwarder.utils.KEY_BACK_CODE_CONDITION
import cn.ppps.forwarder.utils.KEY_BACK_DATA_ACTION
import cn.ppps.forwarder.utils.KEY_BACK_DATA_CONDITION
import cn.ppps.forwarder.utils.KEY_BACK_DESCRIPTION_ACTION
import cn.ppps.forwarder.utils.KEY_BACK_DESCRIPTION_CONDITION
import cn.ppps.forwarder.utils.KEY_EVENT_DATA_CONDITION
import cn.ppps.forwarder.utils.KEY_EVENT_PARAMS_CONDITION
import cn.ppps.forwarder.utils.Log
import cn.ppps.forwarder.utils.MAX_SETTING_NUM
import cn.ppps.forwarder.utils.STATUS_OFF
import cn.ppps.forwarder.utils.STATUS_ON
import cn.ppps.forwarder.utils.TASK_ACTION_ALARM
import cn.ppps.forwarder.utils.TASK_ACTION_CLEANER
import cn.ppps.forwarder.utils.TASK_ACTION_FRPC
import cn.ppps.forwarder.utils.TASK_ACTION_HTTPSERVER
import cn.ppps.forwarder.utils.TASK_ACTION_NOTIFICATION
import cn.ppps.forwarder.utils.TASK_ACTION_RESEND
import cn.ppps.forwarder.utils.TASK_ACTION_RULE
import cn.ppps.forwarder.utils.TASK_ACTION_SENDER
import cn.ppps.forwarder.utils.TASK_ACTION_SENDSMS
import cn.ppps.forwarder.utils.TASK_ACTION_SETTINGS
import cn.ppps.forwarder.utils.TASK_ACTION_TASK
import cn.ppps.forwarder.utils.TASK_ACTION_WOL
import cn.ppps.forwarder.utils.TASK_CONDITION_APP
import cn.ppps.forwarder.utils.TASK_CONDITION_BATTERY
import cn.ppps.forwarder.utils.TASK_CONDITION_BLUETOOTH
import cn.ppps.forwarder.utils.TASK_CONDITION_CALL
import cn.ppps.forwarder.utils.TASK_CONDITION_CHARGE
import cn.ppps.forwarder.utils.TASK_CONDITION_CRON
import cn.ppps.forwarder.utils.TASK_CONDITION_LOCK_SCREEN
import cn.ppps.forwarder.utils.TASK_CONDITION_LEAVE_ADDRESS
import cn.ppps.forwarder.utils.TASK_CONDITION_NETWORK
import cn.ppps.forwarder.utils.TASK_CONDITION_SIM
import cn.ppps.forwarder.utils.TASK_CONDITION_SMS
import cn.ppps.forwarder.utils.TASK_CONDITION_TO_ADDRESS
import cn.ppps.forwarder.utils.XToastUtils
import com.google.gson.Gson
import com.xuexiang.xpage.annotation.Page
import com.xuexiang.xpage.base.XPageFragment
import com.xuexiang.xpage.core.PageOption
import com.xuexiang.xrouter.annotation.AutoWired
import com.xuexiang.xrouter.launcher.XRouter
import com.xuexiang.xui.widget.actionbar.TitleBar
import gatewayapps.crondroid.CronExpression
import io.github.robinpcrd.cupertino.CupertinoButton
import io.github.robinpcrd.cupertino.CupertinoButtonSize
import io.github.robinpcrd.cupertino.CupertinoSwitch
import io.github.robinpcrd.cupertino.CupertinoSurface
import io.github.robinpcrd.cupertino.CupertinoText
import io.github.robinpcrd.cupertino.ExperimentalCupertinoApi
import io.github.robinpcrd.cupertino.theme.CupertinoTheme
import io.reactivex.android.schedulers.AndroidSchedulers
import io.reactivex.disposables.Disposable
import io.reactivex.functions.Consumer
import io.reactivex.schedulers.Schedulers
import java.util.Date

@Page(name = "自动任务·编辑器")
@Suppress("PrivatePropertyName", "DEPRECATION", "UNUSED_PARAMETER", "EmptyMethod", "NotifyDataSetChanged")
class TasksEditFragment : BaseFragment<FragmentTasksEditBinding?>() {

    private val TAG: String = TasksEditFragment::class.java.simpleName

    @JvmField
    @AutoWired(name = cn.ppps.forwarder.utils.KEY_TASK_ID)
    var taskId: Long = 0

    @JvmField
    @AutoWired(name = cn.ppps.forwarder.utils.KEY_TASK_TYPE)
    var taskType: Int = 0

    @JvmField
    @AutoWired(name = cn.ppps.forwarder.utils.KEY_TASK_CLONE)
    var isClone: Boolean = false

    // UI 状态
    private val uiState = TasksEditUiState()

    private var disposable: Disposable? = null

    override fun initArgs() {
        XRouter.getInstance().inject(this)
    }

    override fun viewBindingInflate(
        inflater: LayoutInflater,
        container: ViewGroup,
    ): FragmentTasksEditBinding {
        return FragmentTasksEditBinding.inflate(inflater, container, false)
    }

    override fun initTitle(): TitleBar? {
        val titleBar = super.initTitle()!!.setImmersive(false)
        titleBar.setTitle(R.string.menu_tasks)
        if (taskId <= 0) {
            titleBar.setSubTitle(getString(R.string.add_task))
        } else {
            titleBar.setSubTitle(if (isClone) getString(R.string.clone_task) else getString(R.string.edit_task))
        }
        return titleBar
    }

    override fun initViews() {
        if (taskId > 0 && !isClone) {
            initForm()
        }

        binding!!.composeTasksEdit.setContent {
            TasksEditContent(uiState)
        }
    }

    @OptIn(ExperimentalCupertinoApi::class)
    @Composable
    private fun TasksEditContent(uiState: TasksEditUiState) {
        var taskName by remember { mutableStateOf(uiState.taskName) }
        var isEnabled by remember { mutableStateOf(uiState.isEnabled) }
        var showConditionSelector by remember { mutableStateOf(uiState.showConditionSelector) }
        var showActionSelector by remember { mutableStateOf(uiState.showActionSelector) }
        var conditionItems by remember { mutableStateOf(uiState.conditionTypeItems) }
        var actionItems by remember { mutableStateOf(uiState.actionTypeItems) }

        // 同步 uiState
        androidx.compose.runtime.LaunchedEffect(uiState) {
            taskName = uiState.taskName
            isEnabled = uiState.isEnabled
            showConditionSelector = uiState.showConditionSelector
            showActionSelector = uiState.showActionSelector
            conditionItems = uiState.conditionTypeItems
            actionItems = uiState.actionTypeItems
        }

        CupertinoTheme {
            CupertinoSurface(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // 任务名称
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    ) {
                        CupertinoText(
                            text = getString(R.string.task_name_status),
                            style = CupertinoTheme.typography.body,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        BasicTextField(
                            value = taskName,
                            onValueChange = { taskName = it; uiState.taskName = it },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CupertinoSwitch(
                                checked = isEnabled,
                                onCheckedChange = { isEnabled = it; uiState.isEnabled = it },
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            CupertinoText(
                                text = if (isEnabled) "启用" else "禁用",
                                style = CupertinoTheme.typography.body,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // 条件列表
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    ) {
                        CupertinoText(
                            text = getString(R.string.task_conditions),
                            style = CupertinoTheme.typography.body,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            itemsIndexed(uiState.conditionsList) { index, setting ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    CupertinoText(
                                        text = "${index + 1}. ${setting.description}",
                                        style = CupertinoTheme.typography.body,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    CupertinoButton(
                                        onClick = { editCondition(index) },
                                        size = CupertinoButtonSize.Small,
                                        colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors(),
                                    ) {
                                        CupertinoText(text = "编辑")
                                    }
                                    Spacer(modifier = Modifier.width(4.dp))
                                    CupertinoButton(
                                        onClick = { removeCondition(index) },
                                        size = CupertinoButtonSize.Small,
                                        colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors(),
                                    ) {
                                        CupertinoText(text = "删除")
                                    }
                                }
                            }
                        }
                        if (uiState.conditionsList.isEmpty()) {
                            CupertinoText(
                                text = "暂无条件",
                                style = CupertinoTheme.typography.caption1,
                                color = CupertinoTheme.colorScheme.secondaryLabel,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // 添加条件按钮
                    if (uiState.conditionsList.size < MAX_SETTING_NUM) {
                        CupertinoButton(
                            onClick = {
                                uiState.showConditionSelector = true
                                uiState.conditionTypeItems = buildConditionTypeItems()
                            },
                            size = CupertinoButtonSize.Small,
                            colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors(),
                        ) {
                            CupertinoText(text = getString(R.string.add_condition))
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // 动作列表
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    ) {
                        CupertinoText(
                            text = getString(R.string.task_actions),
                            style = CupertinoTheme.typography.body,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            itemsIndexed(uiState.actionsList) { index, setting ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    CupertinoText(
                                        text = "${index + 1}. ${setting.description}",
                                        style = CupertinoTheme.typography.body,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    CupertinoButton(
                                        onClick = { editAction(index) },
                                        size = CupertinoButtonSize.Small,
                                        colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors(),
                                    ) {
                                        CupertinoText(text = "编辑")
                                    }
                                    Spacer(modifier = Modifier.width(4.dp))
                                    CupertinoButton(
                                        onClick = { removeAction(index) },
                                        size = CupertinoButtonSize.Small,
                                        colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors(),
                                    ) {
                                        CupertinoText(text = "删除")
                                    }
                                }
                            }
                        }
                        if (uiState.actionsList.isEmpty()) {
                            CupertinoText(
                                text = "暂无动作",
                                style = CupertinoTheme.typography.caption1,
                                color = CupertinoTheme.colorScheme.secondaryLabel,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // 添加动作按钮
                    if (uiState.actionsList.size < MAX_SETTING_NUM) {
                        CupertinoButton(
                            onClick = {
                                uiState.showActionSelector = true
                                uiState.actionTypeItems = buildActionTypeItems()
                            },
                            size = CupertinoButtonSize.Small,
                            colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors(),
                        ) {
                            CupertinoText(text = getString(R.string.add_action))
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // 底部按钮
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        CupertinoButton(
                            onClick = { testTask() },
                            size = CupertinoButtonSize.Small,
                            colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors(),
                        ) {
                            CupertinoText(text = getString(R.string.test))
                        }
                        CupertinoButton(
                            onClick = { deleteTask() },
                            size = CupertinoButtonSize.Small,
                            colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors(),
                        ) {
                            CupertinoText(text = if (taskId <= 0 || isClone) getString(R.string.discard) else getString(R.string.del))
                        }
                        CupertinoButton(
                            onClick = { saveTask() },
                            size = CupertinoButtonSize.Small,
                            colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors(),
                        ) {
                            CupertinoText(text = getString(R.string.submit))
                        }
                    }

                    // 条件类型选择
                    if (showConditionSelector) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp),
                        ) {
                            CupertinoText(
                                text = if (uiState.conditionsList.isEmpty()) getString(R.string.select_task_trigger) else getString(R.string.select_task_condition),
                                style = CupertinoTheme.typography.body,
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            conditionItems.forEachIndexed { index, item ->
                                CupertinoButton(
                                    onClick = {
                                        uiState.showConditionSelector = false
                                        onConditionTypeSelected(index, conditionItems)
                                    },
                                    size = CupertinoButtonSize.Small,
                                    colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors(),
                                ) {
                                    CupertinoText(text = item.first)
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                        }
                    }

                    // 动作类型选择
                    if (showActionSelector) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp),
                        ) {
                            CupertinoText(
                                text = getString(R.string.select_task_condition),
                                style = CupertinoTheme.typography.body,
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            actionItems.forEachIndexed { index, item ->
                                CupertinoButton(
                                    onClick = {
                                        uiState.showActionSelector = false
                                        onActionTypeSelected(index, actionItems)
                                    },
                                    size = CupertinoButtonSize.Small,
                                    colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors(),
                                ) {
                                    CupertinoText(text = item.first)
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    // ==================== 条件/动作类型选择 ====================

    private fun buildConditionTypeItems(): List<Pair<String, String>> {
        return listOf(
            Pair(getString(R.string.task_cron), "cn.ppps.forwarder.fragment.condition.CronFragment"),
            Pair(getString(R.string.task_to_address), "cn.ppps.forwarder.fragment.condition.ToAddressFragment"),
            Pair(getString(R.string.task_leave_address), "cn.ppps.forwarder.fragment.condition.LeaveAddressFragment"),
            Pair(getString(R.string.task_network), "cn.ppps.forwarder.fragment.condition.NetworkFragment"),
            Pair(getString(R.string.task_sim), "cn.ppps.forwarder.fragment.condition.SimFragment"),
            Pair(getString(R.string.task_battery), "cn.ppps.forwarder.fragment.condition.BatteryFragment"),
            Pair(getString(R.string.task_charge), "cn.ppps.forwarder.fragment.condition.ChargeFragment"),
            Pair(getString(R.string.task_lock_screen), "cn.ppps.forwarder.fragment.condition.LockScreenFragment"),
            Pair(getString(R.string.task_sms), "cn.ppps.forwarder.fragment.condition.MsgFragment"),
            Pair(getString(R.string.task_call), "cn.ppps.forwarder.fragment.condition.MsgFragment"),
            Pair(getString(R.string.task_app), "cn.ppps.forwarder.fragment.condition.MsgFragment"),
            Pair(getString(R.string.task_bluetooth), "cn.ppps.forwarder.fragment.condition.BluetoothFragment"),
        )
    }

    private fun buildActionTypeItems(): List<Pair<String, String>> {
        return listOf(
            Pair(getString(R.string.task_sendsms), "cn.ppps.forwarder.fragment.action.SendSmsFragment"),
            Pair(getString(R.string.task_notification), "cn.ppps.forwarder.fragment.action.NotificationFragment"),
            Pair(getString(R.string.task_cleaner), "cn.ppps.forwarder.fragment.action.CleanerFragment"),
            Pair(getString(R.string.task_settings), "cn.ppps.forwarder.fragment.action.SettingsFragment"),
            Pair(getString(R.string.task_frpc), "cn.ppps.forwarder.fragment.action.FrpcFragment"),
            Pair(getString(R.string.task_http_server), "cn.ppps.forwarder.fragment.action.HttpServerFragment"),
            Pair(getString(R.string.task_rule), "cn.ppps.forwarder.fragment.action.RuleFragment"),
            Pair(getString(R.string.task_sender), "cn.ppps.forwarder.fragment.action.SenderFragment"),
            Pair(getString(R.string.task_alarm), "cn.ppps.forwarder.fragment.action.AlarmFragment"),
            Pair(getString(R.string.task_resend), "cn.ppps.forwarder.fragment.action.ResendFragment"),
            Pair(getString(R.string.task_task), "cn.ppps.forwarder.fragment.action.TaskActionFragment"),
            Pair(getString(R.string.task_wol), "cn.ppps.forwarder.fragment.action.WolFragment"),
        )
    }

    private fun onConditionTypeSelected(position: Int, items: List<Pair<String, String>>) {
        val typeCondition = position + KEY_BACK_CODE_CONDITION

        // 短信广播、通话广播、APP通知 类型条件必须作为触发提交
        if ((typeCondition == TASK_CONDITION_SMS || typeCondition == TASK_CONDITION_CALL || typeCondition == TASK_CONDITION_APP) && uiState.actionsList.isNotEmpty()) {
            XToastUtils.error(getString(R.string.msg_condition_must_be_trigger))
            return
        }

        // 判断是否已经添加过该类型条件
        for (item in uiState.conditionsList) {
            if (item.type == typeCondition) {
                XToastUtils.error(getString(R.string.condition_already_exists))
                return
            }

            // 必须开启定位服务，才能使用进入地点 或 离开地点 类型条件
            if ((typeCondition == TASK_CONDITION_TO_ADDRESS || typeCondition == TASK_CONDITION_LEAVE_ADDRESS) && !App.LocationClient.isStarted()) {
                XToastUtils.error("请先开启定位服务")
                return
            }

            // 进入地点 或 离开地点 类型条件互斥
            if ((typeCondition == TASK_CONDITION_TO_ADDRESS || typeCondition == TASK_CONDITION_LEAVE_ADDRESS) && (item.type == TASK_CONDITION_TO_ADDRESS || item.type == TASK_CONDITION_LEAVE_ADDRESS)) {
                XToastUtils.error(getString(R.string.only_one_location_condition))
                return
            }

            // 短信广播、通话广播、APP通知 类型条件互斥
            if ((typeCondition == TASK_CONDITION_SMS || typeCondition == TASK_CONDITION_CALL || typeCondition == TASK_CONDITION_APP) && (item.type == TASK_CONDITION_SMS || item.type == TASK_CONDITION_CALL || item.type == TASK_CONDITION_APP)) {
                XToastUtils.error(getString(R.string.only_one_msg_condition))
                return
            }
        }

        val widgetInfoClassPath = items[position].second

        @Suppress("UNCHECKED_CAST")
        PageOption.to(Class.forName(widgetInfoClassPath) as Class<XPageFragment>)
            .setRequestCode(0)
            .putString(KEY_EVENT_PARAMS_CONDITION, "")
            .open(this)
    }

    private fun onActionTypeSelected(position: Int, items: List<Pair<String, String>>) {
        val typeAction = position + KEY_BACK_CODE_ACTION

        // 判断是否已经添加过该类型动作
        for (item in uiState.actionsList) {
            if (item.type == typeAction) {
                XToastUtils.error(getString(R.string.action_already_exists))
                return
            }
        }

        val widgetInfoClassPath = items[position].second

        @Suppress("UNCHECKED_CAST")
        PageOption.to(Class.forName(widgetInfoClassPath) as Class<XPageFragment>)
            .setRequestCode(0)
            .putString(KEY_EVENT_PARAMS_CONDITION, "")
            .open(this)
    }

    // ==================== 编辑/删除 ====================

    private fun editCondition(position: Int) {
        val condition = uiState.conditionsList[position]
        val widgetInfoIndex = condition.type - KEY_BACK_CODE_CONDITION
        if (widgetInfoIndex < 0 || widgetInfoIndex >= buildConditionTypeItems().size) return
        val widgetInfoClassPath = buildConditionTypeItems()[widgetInfoIndex].second

        @Suppress("UNCHECKED_CAST")
        PageOption.to(Class.forName(widgetInfoClassPath) as Class<XPageFragment>)
            .setRequestCode(position + 1)
            .putString(KEY_EVENT_DATA_CONDITION, condition.setting)
            .putString(KEY_EVENT_PARAMS_CONDITION, "")
            .open(this)
    }

    private fun removeCondition(position: Int) {
        val newList = uiState.conditionsList.toMutableList()
        newList.removeAt(position)
        uiState.conditionsList = newList
    }

    private fun editAction(position: Int) {
        val action = uiState.actionsList[position]
        val widgetInfoIndex = action.type - KEY_BACK_CODE_ACTION
        if (widgetInfoIndex < 0 || widgetInfoIndex >= buildActionTypeItems().size) return
        val widgetInfoClassPath = buildActionTypeItems()[widgetInfoIndex].second

        @Suppress("UNCHECKED_CAST")
        PageOption.to(Class.forName(widgetInfoClassPath) as Class<XPageFragment>)
            .setRequestCode(position + 1)
            .putString(KEY_EVENT_DATA_CONDITION, action.setting)
            .putString(KEY_EVENT_PARAMS_CONDITION, "")
            .open(this)
    }

    private fun removeAction(position: Int) {
        val newList = uiState.actionsList.toMutableList()
        newList.removeAt(position)
        uiState.actionsList = newList
    }

    // ==================== 表单处理 ====================

    private fun initForm() {
        disposable = Core.task.get(taskId)
            .subscribeOn(Schedulers.io())
            .observeOn(AndroidSchedulers.mainThread())
            .subscribe(Consumer { task: Task ->
                Log.d(TAG, task.toString())
                uiState.taskName = task.name
                uiState.isEnabled = task.status == STATUS_ON

                if (task.conditions.isNotEmpty()) {
                    val conditionList = Gson().fromJson(task.conditions, Array<TaskSetting>::class.java).toMutableList()
                    uiState.conditionsList = conditionList
                }
                if (task.actions.isNotEmpty()) {
                    val actionList = Gson().fromJson(task.actions, Array<TaskSetting>::class.java).toMutableList()
                    uiState.actionsList = actionList
                }
            }, Consumer { e ->
                e.printStackTrace()
                Log.e(TAG, "initForm error: ${e.message}")
                XToastUtils.error(e.message.toString())
            })
    }

    private fun testTask() {
        try {
            val taskNew = checkForm()
            XToastUtils.success("测试成功")
        } catch (e: Exception) {
            XToastUtils.error(e.message.toString())
        }
    }

    private fun deleteTask() {
        if (taskId <= 0 || isClone) {
            popToBack()
            return
        }
        try {
            Core.task.delete(taskId)
            XToastUtils.success("删除成功")
            popToBack()
        } catch (e: Exception) {
            XToastUtils.error(e.message.toString())
        }
    }

    private fun saveTask() {
        try {
            val taskNew = checkForm()
            if (isClone) taskNew.id = 0
            Log.d(TAG, taskNew.toString())

            if (taskNew.id > 0) {
                Core.task.update(taskNew)
            } else {
                taskNew.id = Core.task.insert(taskNew)
            }

            applyTask(taskNew)

            XToastUtils.success(getString(R.string.tipSaveSuccess))
            popToBack()
        } catch (e: Exception) {
            XToastUtils.error(e.message.toString())
        }
    }

    private fun checkForm(): Task {
        val taskName = uiState.taskName.trim()
        if (taskName.isEmpty()) {
            throw Exception(getString(R.string.invalid_task_name))
        }
        if (uiState.conditionsList.isEmpty()) {
            throw Exception(getString(R.string.invalid_conditions))
        }
        if (uiState.actionsList.isEmpty()) {
            throw Exception(getString(R.string.invalid_actions))
        }

        for (i in 1 until uiState.conditionsList.size) {
            if (uiState.conditionsList[i].type == TASK_CONDITION_SMS || uiState.conditionsList[i].type == TASK_CONDITION_CALL || uiState.conditionsList[i].type == TASK_CONDITION_APP) {
                throw Exception(getString(R.string.msg_condition_must_be_trigger))
            }
        }

        val lastExecTime = Date()
        lastExecTime.time = lastExecTime.time / 1000 * 1000
        var nextExecTime = lastExecTime
        val firstCondition = uiState.conditionsList[0]
        taskType = firstCondition.type

        when (taskType) {
            TASK_CONDITION_CRON -> {
                val cronSetting = Gson().fromJson(firstCondition.setting, CronSetting::class.java)
                if (cronSetting.expression.isEmpty()) {
                    throw Exception(getString(R.string.invalid_cron))
                }
                val cronExpression = CronExpression(cronSetting.expression)
                nextExecTime = cronExpression.getNextValidTimeAfter(lastExecTime) ?: lastExecTime
            }
        }

        val description = StringBuilder()
        description.append(getString(R.string.task_conditions)).append(" ")
        description.append(uiState.conditionsList.map { it.description }.joinToString(","))
        description.append(" ").append(getString(R.string.task_actions)).append(" ")
        description.append(uiState.actionsList.map { it.description }.joinToString(","))

        val status = if (uiState.isEnabled) STATUS_ON else STATUS_OFF
        return Task(
            taskId, taskType, taskName, description.toString(),
            Gson().toJson(uiState.conditionsList), Gson().toJson(uiState.actionsList),
            status, lastExecTime, nextExecTime
        )
    }

    private fun applyTask(task: Task) {
        when (task.type) {
            TASK_CONDITION_CRON -> {
                if (task.id <= 0) return
                cn.ppps.forwarder.utils.task.CronJobScheduler.cancelTask(task.id)
                cn.ppps.forwarder.utils.task.CronJobScheduler.scheduleTask(task)
            }
        }
    }

    override fun onFragmentResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onFragmentResult(requestCode, resultCode, data)
        Log.d(TAG, "requestCode:$requestCode resultCode:$resultCode data:$data")
        if (data != null) {
            val extras = data.extras ?: return

            if (resultCode in KEY_BACK_CODE_CONDITION..KEY_BACK_CODE_CONDITION + 999) {
                val setting = extras.getString(KEY_BACK_DATA_CONDITION) ?: return
                val widgetInfoIndex = resultCode - KEY_BACK_CODE_CONDITION
                if (widgetInfoIndex >= buildConditionTypeItems().size) return
                val widgetInfo = buildConditionTypeItems()[widgetInfoIndex]
                val description = extras.getString(KEY_BACK_DESCRIPTION_CONDITION) ?: widgetInfo.first
                val taskSetting = TaskSetting(resultCode, widgetInfo.first, description, setting, requestCode)
                if (requestCode == 0) {
                    taskSetting.position = uiState.conditionsList.size
                    val newList = uiState.conditionsList.toMutableList()
                    newList.add(taskSetting)
                    uiState.conditionsList = newList
                } else {
                    val newList = uiState.conditionsList.toMutableList()
                    newList[requestCode - 1] = taskSetting
                    uiState.conditionsList = newList
                }
            } else if (resultCode in KEY_BACK_CODE_ACTION..KEY_BACK_CODE_ACTION + 999) {
                val setting = extras.getString(KEY_BACK_DATA_ACTION) ?: return
                val widgetInfoIndex = resultCode - KEY_BACK_CODE_ACTION
                if (widgetInfoIndex >= buildActionTypeItems().size) return
                val widgetInfo = buildActionTypeItems()[widgetInfoIndex]
                val description = extras.getString(KEY_BACK_DESCRIPTION_ACTION) ?: widgetInfo.first
                val taskSetting = TaskSetting(resultCode, widgetInfo.first, description, setting, requestCode)
                if (requestCode == 0) {
                    taskSetting.position = uiState.actionsList.size
                    val newList = uiState.actionsList.toMutableList()
                    newList.add(taskSetting)
                    uiState.actionsList = newList
                } else {
                    val newList = uiState.actionsList.toMutableList()
                    newList[requestCode - 1] = taskSetting
                    uiState.actionsList = newList
                }
            }
            Log.d(TAG, "requestCode:$requestCode resultCode:$resultCode")
        }
    }

    override fun onDestroyView() {
        disposable?.dispose()
        super.onDestroyView()
    }

    private class TasksEditUiState {
        var taskName by mutableStateOf("")
        var isEnabled by mutableStateOf(true)
        var conditionsList by mutableStateOf(emptyList<TaskSetting>())
        var actionsList by mutableStateOf(emptyList<TaskSetting>())
        var showConditionSelector by mutableStateOf(false)
        var showActionSelector by mutableStateOf(false)
        var conditionTypeItems by mutableStateOf(emptyList<Pair<String, String>>())
        var actionTypeItems by mutableStateOf(emptyList<Pair<String, String>>())
    }
}
