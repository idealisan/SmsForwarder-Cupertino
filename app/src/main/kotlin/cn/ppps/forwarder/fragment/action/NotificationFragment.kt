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
import cn.ppps.forwarder.core.Core
import cn.ppps.forwarder.databinding.FragmentTasksActionNotificationBinding
import cn.ppps.forwarder.database.entity.Sender
import cn.ppps.forwarder.entity.MsgInfo
import cn.ppps.forwarder.entity.TaskSetting
import cn.ppps.forwarder.database.entity.Rule
import cn.ppps.forwarder.utils.CHECK_IS
import cn.ppps.forwarder.utils.CHECK_SIM_SLOT_ALL
import cn.ppps.forwarder.utils.FILED_TRANSPOND_ALL
import cn.ppps.forwarder.utils.KEY_BACK_DATA_ACTION
import cn.ppps.forwarder.utils.KEY_BACK_DESCRIPTION_ACTION
import cn.ppps.forwarder.utils.KEY_EVENT_DATA_ACTION
import cn.ppps.forwarder.utils.Log
import cn.ppps.forwarder.utils.SENDER_LOGIC_ALL
import cn.ppps.forwarder.utils.SENDER_LOGIC_UNTIL_FAIL
import cn.ppps.forwarder.utils.SENDER_LOGIC_UNTIL_SUCCESS
import cn.ppps.forwarder.utils.STATUS_ON
import cn.ppps.forwarder.utils.TASK_ACTION_NOTIFICATION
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

@Page(name = "Notification")
class NotificationFragment : BaseFragment<FragmentTasksActionNotificationBinding?>() {

    private val TAG: String = NotificationFragment::class.java.simpleName

    @JvmField
    @AutoWired(name = KEY_EVENT_DATA_ACTION)
    var eventData: String? = null

    // 所有发送通道
    private var senderListAll = mutableListOf<Sender>()
    // 已选发送通道列表
    private var senderListSelected = mutableListOf<Sender>()
    private var senderId = 0L

    // 从 eventData 恢复的设置
    private var restoredSenderLogic = SENDER_LOGIC_ALL
    private var restoredEnableSmsTemplate = false
    private var restoredSmsTemplate = ""
    private var restoredEnableRegexReplace = false
    private var restoredRegexReplace = ""
    private var restoredSilentPeriodStart = 0
    private var restoredSilentPeriodEnd = 0
    private var restoredIsEnabled = true

    private var ruleType: String = "app"

    override fun initArgs() {
        XRouter.getInstance().inject(this)
    }

    override fun viewBindingInflate(
        inflater: LayoutInflater,
        container: ViewGroup,
    ): FragmentTasksActionNotificationBinding {
        return FragmentTasksActionNotificationBinding.inflate(inflater, container, false)
    }

    override fun initTitle(): TitleBar? {
        val titleBar = super.initTitle()!!.setImmersive(false)
        titleBar.setTitle(R.string.task_notification)
        return titleBar
    }

    override fun initViews() {
        Log.d(TAG, "initViews eventData:$eventData")
        if (eventData != null) {
            val settingVo = Gson().fromJson(eventData, Rule::class.java)
            Log.d(TAG, "initViews settingVo:$settingVo")
            senderListSelected.clear()
            senderListSelected.addAll(settingVo.senderList)
            senderId = settingVo.senderList.firstOrNull()?.id ?: 0L
            restoredSenderLogic = settingVo.senderLogic
            restoredEnableSmsTemplate = settingVo.smsTemplate.isNotEmpty()
            restoredSmsTemplate = settingVo.smsTemplate
            restoredEnableRegexReplace = settingVo.regexReplace.isNotEmpty()
            restoredRegexReplace = settingVo.regexReplace
            restoredSilentPeriodStart = settingVo.silentPeriodStart
            restoredSilentPeriodEnd = settingVo.silentPeriodEnd
            restoredIsEnabled = settingVo.status == STATUS_ON
        }

        // 获取发送通道列表
        getSenderList()

        // 设置 Compose 内容
        binding!!.composeNotification.setContent {
            NotificationContent()
        }
    }

    private fun getSenderList() {
        Core.sender.getAll()
            .subscribeOn(Schedulers.io())
            .observeOn(AndroidSchedulers.mainThread())
            .subscribe(object : SingleObserver<List<Sender>> {
                override fun onSubscribe(d: Disposable) {}

                override fun onError(e: Throwable) {
                    e.printStackTrace()
                    Log.e(TAG, "getSenderList error: ${e.message}")
                }

                override fun onSuccess(senderList: List<Sender>) {
                    if (senderList.isEmpty()) {
                        XToastUtils.error(R.string.add_sender_first)
                        return
                    }
                    senderListAll.clear()
                    senderListAll.addAll(senderList)
                }
            })
    }

    @OptIn(ExperimentalCupertinoApi::class)
    @Composable
    private fun NotificationContent() {
        var isEnabled by remember { mutableStateOf(restoredIsEnabled) }
        var senderLogic by remember { mutableStateOf(restoredSenderLogic) }
        var enableSmsTemplate by remember { mutableStateOf(restoredEnableSmsTemplate) }
        var smsTemplate by remember { mutableStateOf(restoredSmsTemplate) }
        var enableRegexReplace by remember { mutableStateOf(restoredEnableRegexReplace) }
        var regexReplace by remember { mutableStateOf(restoredRegexReplace) }
        var silentPeriodStart by remember { mutableStateOf(restoredSilentPeriodStart) }
        var silentPeriodEnd by remember { mutableStateOf(restoredSilentPeriodEnd) }

        // 计算描述
        val description = buildDescription(senderListSelected, senderLogic)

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
                            text = getString(R.string.task_notification),
                            style = CupertinoTheme.typography.headline,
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

                    // 发送通道选择
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        CupertinoText(
                            text = getString(R.string.select_sender),
                            style = CupertinoTheme.typography.body,
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        // 可用发送通道按钮列表
                        if (senderListAll.isNotEmpty()) {
                            LazyColumn(
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                items(senderListAll) { sender ->
                                    val isSelected = senderListSelected.any { it.id == sender.id }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        CupertinoButton(
                                            onClick = {
                                                if (!isSelected) {
                                                    senderListSelected.add(sender)
                                                } else {
                                                    XToastUtils.warning(getString(R.string.sender_contains_tips))
                                                }
                                            },
                                            size = CupertinoButtonSize.Small,
                                            colors = if (isSelected) {
                                                io.github.robinpcrd.cupertino.CupertinoButtonDefaults.filledButtonColors()
                                            } else {
                                                io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors()
                                            },
                                        ) {
                                            CupertinoText(text = sender.name)
                                        }
                                    }
                                }
                            }
                        } else {
                            CupertinoText(
                                text = getString(R.string.add_sender_first),
                                style = CupertinoTheme.typography.caption1,
                                color = CupertinoTheme.colorScheme.secondaryLabel,
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // 已选发送通道列表
                        if (senderListSelected.isNotEmpty()) {
                            CupertinoText(
                                text = "已选发送通道 (${senderListSelected.size})",
                                style = CupertinoTheme.typography.caption1,
                                color = CupertinoTheme.colorScheme.secondaryLabel,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            LazyColumn(
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                items(senderListSelected) { sender ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        CupertinoText(
                                            text = sender.name,
                                            style = CupertinoTheme.typography.body,
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        CupertinoButton(
                                            onClick = {
                                                senderListSelected.removeAll { it.id == sender.id }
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

                        // 发送逻辑（多个通道时显示）
                        if (senderListSelected.size > 1) {
                            Spacer(modifier = Modifier.height(16.dp))
                            CupertinoText(
                                text = getString(R.string.sender_logic),
                                style = CupertinoTheme.typography.body,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
                            ) {
                                val logicItems = listOf(
                                    Pair(SENDER_LOGIC_ALL, R.string.sender_logic_all),
                                    Pair(SENDER_LOGIC_UNTIL_FAIL, R.string.sender_logic_until_fail),
                                    Pair(SENDER_LOGIC_UNTIL_SUCCESS, R.string.sender_logic_until_success),
                                )
                                logicItems.forEach { (logic, strRes) ->
                                    val isSelected = senderLogic == logic
                                    CupertinoButton(
                                        onClick = { senderLogic = logic },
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

                    Spacer(modifier = Modifier.height(16.dp))

                    // 自定义模板开关
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CupertinoSwitch(
                            checked = enableSmsTemplate,
                            onCheckedChange = { enableSmsTemplate = it },
                        )
                        CupertinoText(
                            text = getString(R.string.enable_custom_templates),
                            style = CupertinoTheme.typography.body,
                        )
                    }

                    if (enableSmsTemplate) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                        ) {
                            CupertinoText(
                                text = getString(R.string.enable_custom_templates_tips),
                                style = CupertinoTheme.typography.caption1,
                                color = CupertinoTheme.colorScheme.secondaryLabel,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            TextField(
                                value = smsTemplate,
                                onValueChange = { smsTemplate = it },
                                label = { CupertinoText(text = "SMS 模板") },
                                modifier = Modifier.fillMaxWidth(),
                                maxLines = 3,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 正则替换开关
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CupertinoSwitch(
                            checked = enableRegexReplace,
                            onCheckedChange = { enableRegexReplace = it },
                        )
                        CupertinoText(
                            text = getString(R.string.enable_regex_replace),
                            style = CupertinoTheme.typography.body,
                        )
                    }

                    if (enableRegexReplace) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                        ) {
                            CupertinoText(
                                text = getString(R.string.enable_regex_replace_tips),
                                style = CupertinoTheme.typography.caption1,
                                color = CupertinoTheme.colorScheme.secondaryLabel,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            TextField(
                                value = regexReplace,
                                onValueChange = { regexReplace = it },
                                label = { CupertinoText(text = "正则替换") },
                                modifier = Modifier.fillMaxWidth(),
                                maxLines = 3,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 免打扰时间段
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CupertinoText(
                            text = getString(R.string.silent_time_period),
                            style = CupertinoTheme.typography.body,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        CupertinoButton(
                            onClick = {
                                // 简化处理：显示当前选择
                                XToastUtils.info("免打扰: ${silentPeriodStart} ~ ${silentPeriodEnd}")
                            },
                            size = CupertinoButtonSize.Small,
                            colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors(),
                        ) {
                            CupertinoText(text = "${silentPeriodStart} ~ ${silentPeriodEnd}")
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
                                if (senderListSelected.isEmpty() || senderId == 0L) {
                                    XToastUtils.error(getString(R.string.new_sender_first))
                                    return@CupertinoButton
                                }
                                // 校验正则替换
                                if (enableRegexReplace) {
                                    val lineNum = checkRegexReplace(regexReplace)
                                    if (lineNum > 0) {
                                        XToastUtils.error(
                                            getString(R.string.invalid_regex_replace, lineNum),
                                            30000
                                        )
                                        return@CupertinoButton
                                    }
                                }

                                val status = if (isEnabled) STATUS_ON else 0
                                val settingVo = Rule(
                                    0,
                                    ruleType,
                                    FILED_TRANSPOND_ALL,
                                    CHECK_IS,
                                    "",
                                    senderId,
                                    smsTemplate,
                                    regexReplace,
                                    CHECK_SIM_SLOT_ALL,
                                    status,
                                    Date(),
                                    senderListSelected.toList(),
                                    senderLogic,
                                    silentPeriodStart,
                                    silentPeriodEnd
                                )
                                val intent = Intent()
                                intent.putExtra(KEY_BACK_DESCRIPTION_ACTION, description)
                                intent.putExtra(KEY_BACK_DATA_ACTION, Gson().toJson(settingVo))
                                setFragmentResult(TASK_ACTION_NOTIFICATION, intent)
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
                                if (senderListSelected.isEmpty() || senderId == 0L) {
                                    XToastUtils.error(getString(R.string.new_sender_first))
                                    return@CupertinoButton
                                }
                                val status = if (isEnabled) STATUS_ON else 0
                                val settingVo = Rule(
                                    0,
                                    ruleType,
                                    FILED_TRANSPOND_ALL,
                                    CHECK_IS,
                                    "",
                                    senderId,
                                    smsTemplate,
                                    regexReplace,
                                    CHECK_SIM_SLOT_ALL,
                                    status,
                                    Date(),
                                    senderListSelected.toList(),
                                    senderLogic,
                                    silentPeriodStart,
                                    silentPeriodEnd
                                )
                                val taskAction = TaskSetting(
                                    TASK_ACTION_NOTIFICATION,
                                    getString(R.string.task_notification),
                                    description,
                                    Gson().toJson(settingVo),
                                    requestCode,
                                )
                                val taskActionsJson = Gson().toJson(arrayListOf(taskAction))
                                val msgInfo = MsgInfo(
                                    "task",
                                    getString(R.string.task_notification),
                                    description,
                                    Date(),
                                    getString(R.string.task_notification),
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

    // 检查正则替换填写是否正确
    private fun checkRegexReplace(regexReplace: String?): Int {
        if (regexReplace.isNullOrBlank()) return 0
        var lineNum = 1
        val lineArray = regexReplace.split("\\n".toRegex()).toTypedArray()
        for (line in lineArray) {
            val position = line.indexOf("===")
            if (position < 1) return lineNum
            lineNum++
        }
        return 0
    }

    private fun buildDescription(senderList: List<cn.ppps.forwarder.database.entity.Sender>, logic: String): String {
        val desc = StringBuilder()
        desc.append(getString(R.string.task_notification))
        desc.append(": ")
        desc.append(senderList.joinToString(",") { it.name })
        if (senderList.size > 1) {
            desc.append("; ")
            desc.append(getString(R.string.sender_logic))
            desc.append(": ")
            desc.append(when (logic) {
                SENDER_LOGIC_UNTIL_FAIL -> getString(R.string.sender_logic_until_fail)
                SENDER_LOGIC_UNTIL_SUCCESS -> getString(R.string.sender_logic_until_success)
                else -> getString(R.string.sender_logic_all)
            })
        }
        return desc.toString()
    }
}
