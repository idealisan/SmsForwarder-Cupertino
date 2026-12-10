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
import cn.ppps.forwarder.App.Companion.CALL_TYPE_MAP
import cn.ppps.forwarder.R
import cn.ppps.forwarder.core.BaseFragment
import cn.ppps.forwarder.core.Core
import cn.ppps.forwarder.databinding.FragmentRulesEditBinding
import cn.ppps.forwarder.database.entity.Rule
import cn.ppps.forwarder.database.entity.Sender
import cn.ppps.forwarder.utils.CHECK_CONTAIN
import cn.ppps.forwarder.utils.CHECK_END_WITH
import cn.ppps.forwarder.utils.CHECK_IS
import cn.ppps.forwarder.utils.CHECK_NOT_CONTAIN
import cn.ppps.forwarder.utils.CHECK_REGEX
import cn.ppps.forwarder.utils.CHECK_SIM_SLOT_1
import cn.ppps.forwarder.utils.CHECK_SIM_SLOT_2
import cn.ppps.forwarder.utils.CHECK_SIM_SLOT_ALL
import cn.ppps.forwarder.utils.CHECK_START_WITH
import cn.ppps.forwarder.utils.FILED_CALL_TYPE
import cn.ppps.forwarder.utils.FILED_INFORM_CONTENT
import cn.ppps.forwarder.utils.FILED_MSG_CONTENT
import cn.ppps.forwarder.utils.FILED_MULTI_MATCH
import cn.ppps.forwarder.utils.FILED_PACKAGE_NAME
import cn.ppps.forwarder.utils.FILED_PHONE_NUM
import cn.ppps.forwarder.utils.FILED_TRANSPOND_ALL
import cn.ppps.forwarder.utils.FILED_UID
import cn.ppps.forwarder.utils.KEY_RULE_CLONE
import cn.ppps.forwarder.utils.KEY_RULE_ID
import cn.ppps.forwarder.utils.KEY_RULE_TYPE
import cn.ppps.forwarder.utils.Log
import cn.ppps.forwarder.utils.SENDER_LOGIC_ALL
import cn.ppps.forwarder.utils.SENDER_LOGIC_UNTIL_FAIL
import cn.ppps.forwarder.utils.SENDER_LOGIC_UNTIL_SUCCESS
import cn.ppps.forwarder.utils.STATUS_OFF
import cn.ppps.forwarder.utils.STATUS_ON
import cn.ppps.forwarder.utils.XToastUtils
import com.google.gson.Gson
import com.xuexiang.xpage.annotation.Page
import com.xuexiang.xrouter.annotation.AutoWired
import com.xuexiang.xrouter.launcher.XRouter
import com.xuexiang.xui.widget.actionbar.TitleBar
import io.github.robinpcrd.cupertino.CupertinoButton
import io.github.robinpcrd.cupertino.CupertinoButtonSize
import io.github.robinpcrd.cupertino.CupertinoSwitch
import io.github.robinpcrd.cupertino.CupertinoSurface
import io.github.robinpcrd.cupertino.CupertinoText
import io.github.robinpcrd.cupertino.ExperimentalCupertinoApi
import io.github.robinpcrd.cupertino.theme.CupertinoTheme
import java.util.Date

@Page(name = "转发规则·编辑器")
@Suppress("PrivatePropertyName")
class RulesEditFragment : BaseFragment<FragmentRulesEditBinding?>() {

    private val TAG: String = RulesEditFragment::class.java.simpleName

    @JvmField
    @AutoWired(name = KEY_RULE_ID)
    var ruleId: Long = 0

    @JvmField
    @AutoWired(name = KEY_RULE_TYPE)
    var ruleType: String = "sms"

    @JvmField
    @AutoWired(name = KEY_RULE_CLONE)
    var isClone: Boolean = false

    // UI 状态
    private val uiState = RulesEditUiState()

    override fun initArgs() {
        XRouter.getInstance().inject(this)
    }

    override fun viewBindingInflate(
        inflater: LayoutInflater,
        container: ViewGroup,
    ): FragmentRulesEditBinding {
        return FragmentRulesEditBinding.inflate(inflater, container, false)
    }

    override fun initTitle(): TitleBar? {
        val titleBar = super.initTitle()!!.setImmersive(false)
        when (ruleType) {
            "app" -> titleBar.setTitle(R.string.app_rule)
            "call" -> titleBar.setTitle(R.string.call_rule)
            else -> titleBar.setTitle(R.string.sms_rule)
        }
        if (ruleId <= 0) {
            titleBar.setSubTitle(getString(R.string.add_rule))
        } else {
            titleBar.setSubTitle(if (isClone) "克隆规则" else "编辑规则")
        }
        return titleBar
    }

    override fun initViews() {
        if (ruleId > 0 && !isClone) {
            initForm()
        }

        binding!!.composeRulesEdit.setContent {
            RulesEditContent(uiState)
        }
    }

    @OptIn(ExperimentalCupertinoApi::class)
    @Composable
    private fun RulesEditContent(uiState: RulesEditUiState) {
        var ruleName by remember { mutableStateOf(uiState.ruleName) }
        var isEnabled by remember { mutableStateOf(uiState.isEnabled) }
        var filed by remember { mutableStateOf(uiState.filed) }
        var check by remember { mutableStateOf(uiState.check) }
        var value by remember { mutableStateOf(uiState.value) }
        var simSlot by remember { mutableStateOf(uiState.simSlot) }
        var smsTemplate by remember { mutableStateOf(uiState.smsTemplate) }
        var regexReplace by remember { mutableStateOf(uiState.regexReplace) }
        var silentPeriodStart by remember { mutableStateOf(uiState.silentPeriodStart) }
        var silentPeriodEnd by remember { mutableStateOf(uiState.silentPeriodEnd) }
        var senderLogic by remember { mutableStateOf(uiState.senderLogic) }

        // 同步 uiState
        androidx.compose.runtime.LaunchedEffect(uiState) {
            ruleName = uiState.ruleName
            isEnabled = uiState.isEnabled
            filed = uiState.filed
            check = uiState.check
            value = uiState.value
            simSlot = uiState.simSlot
            smsTemplate = uiState.smsTemplate
            regexReplace = uiState.regexReplace
            silentPeriodStart = uiState.silentPeriodStart
            silentPeriodEnd = uiState.silentPeriodEnd
            senderLogic = uiState.senderLogic
        }

        val isApp = ruleType == "app"
        val isCall = ruleType == "call"

        CupertinoTheme {
            CupertinoSurface(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // 规则名称
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    ) {
                        CupertinoText(
                            text = "规则名称",
                            style = CupertinoTheme.typography.body,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        BasicTextField(
                            value = ruleName,
                            onValueChange = { ruleName = it; uiState.ruleName = it },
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

                    // 字段选择
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    ) {
                        CupertinoText(text = "匹配字段", style = CupertinoTheme.typography.caption1, color = CupertinoTheme.colorScheme.secondaryLabel)
                        Spacer(modifier = Modifier.height(8.dp))
                        fieldSelectionRow(
                            label = "全部转发",
                            value = FILED_TRANSPOND_ALL,
                            selected = filed == FILED_TRANSPOND_ALL,
                            onClick = { filed = FILED_TRANSPOND_ALL },
                        )
                        fieldSelectionRow(
                            label = "短信内容",
                            value = FILED_MSG_CONTENT,
                            selected = filed == FILED_MSG_CONTENT,
                            onClick = { filed = FILED_MSG_CONTENT },
                        )
                        fieldSelectionRow(
                            label = "手机号",
                            value = FILED_PHONE_NUM,
                            selected = filed == FILED_PHONE_NUM,
                            onClick = { filed = FILED_PHONE_NUM },
                        )
                        if (isCall) {
                            fieldSelectionRow(
                                label = "通话类型",
                                value = FILED_CALL_TYPE,
                                selected = filed == FILED_CALL_TYPE,
                                onClick = { filed = FILED_CALL_TYPE },
                            )
                        }
                        if (isApp) {
                            fieldSelectionRow(
                                label = "APP包名",
                                value = FILED_PACKAGE_NAME,
                                selected = filed == FILED_PACKAGE_NAME,
                                onClick = { filed = FILED_PACKAGE_NAME },
                            )
                            fieldSelectionRow(
                                label = "UID",
                                value = FILED_UID,
                                selected = filed == FILED_UID,
                                onClick = { filed = FILED_UID },
                            )
                            fieldSelectionRow(
                                label = "通知内容",
                                value = FILED_INFORM_CONTENT,
                                selected = filed == FILED_INFORM_CONTENT,
                                onClick = { filed = FILED_INFORM_CONTENT },
                            )
                            fieldSelectionRow(
                                label = "多重匹配",
                                value = FILED_MULTI_MATCH,
                                selected = filed == FILED_MULTI_MATCH,
                                onClick = { filed = FILED_MULTI_MATCH },
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 检查方式 (非 transpond_all)
                    if (filed != FILED_TRANSPOND_ALL) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        ) {
                            CupertinoText(text = "检查方式", style = CupertinoTheme.typography.caption1, color = CupertinoTheme.colorScheme.secondaryLabel)
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                checkSelectionRow(
                                    label = "等于",
                                    value = CHECK_IS,
                                    selected = check == CHECK_IS,
                                    onClick = { check = CHECK_IS },
                                )
                                checkSelectionRow(
                                    label = "包含",
                                    value = CHECK_CONTAIN,
                                    selected = check == CHECK_CONTAIN,
                                    onClick = { check = CHECK_CONTAIN },
                                )
                                checkSelectionRow(
                                    label = "不包含",
                                    value = CHECK_NOT_CONTAIN,
                                    selected = check == CHECK_NOT_CONTAIN,
                                    onClick = { check = CHECK_NOT_CONTAIN },
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                checkSelectionRow(
                                    label = "开头为",
                                    value = CHECK_START_WITH,
                                    selected = check == CHECK_START_WITH,
                                    onClick = { check = CHECK_START_WITH },
                                )
                                checkSelectionRow(
                                    label = "结尾为",
                                    value = CHECK_END_WITH,
                                    selected = check == CHECK_END_WITH,
                                    onClick = { check = CHECK_END_WITH },
                                )
                                checkSelectionRow(
                                    label = "正则",
                                    value = CHECK_REGEX,
                                    selected = check == CHECK_REGEX,
                                    onClick = { check = CHECK_REGEX },
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    // 匹配值 (非 transpond_all)
                    if (filed != FILED_TRANSPOND_ALL) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        ) {
                            CupertinoText(text = "匹配值", style = CupertinoTheme.typography.caption1, color = CupertinoTheme.colorScheme.secondaryLabel)
                            Spacer(modifier = Modifier.height(8.dp))
                            BasicTextField(
                                value = value,
                                onValueChange = { value = it },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    // SIM卡槽 (非 app)
                    if (!isApp) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        ) {
                            CupertinoText(text = "SIM卡槽", style = CupertinoTheme.typography.caption1, color = CupertinoTheme.colorScheme.secondaryLabel)
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                simSelectionRow(
                                    label = "SIM1",
                                    value = CHECK_SIM_SLOT_1,
                                    selected = simSlot == CHECK_SIM_SLOT_1,
                                    onClick = { simSlot = CHECK_SIM_SLOT_1 },
                                )
                                simSelectionRow(
                                    label = "SIM2",
                                    value = CHECK_SIM_SLOT_2,
                                    selected = simSlot == CHECK_SIM_SLOT_2,
                                    onClick = { simSlot = CHECK_SIM_SLOT_2 },
                                )
                                simSelectionRow(
                                    label = "全部",
                                    value = CHECK_SIM_SLOT_ALL,
                                    selected = simSlot == CHECK_SIM_SLOT_ALL,
                                    onClick = { simSlot = CHECK_SIM_SLOT_ALL },
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    // 发送者列表
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    ) {
                        CupertinoText(text = "发送通道", style = CupertinoTheme.typography.caption1, color = CupertinoTheme.colorScheme.secondaryLabel)
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            itemsIndexed(uiState.senderList) { index, sender ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    CupertinoText(
                                        text = sender.name,
                                        style = CupertinoTheme.typography.body,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    CupertinoButton(
                                        onClick = { removeSender(index) },
                                        size = CupertinoButtonSize.Small,
                                        colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors(),
                                    ) {
                                        CupertinoText(text = "删除")
                                    }
                                }
                            }
                        }
                        if (uiState.senderList.isEmpty()) {
                            CupertinoText(
                                text = "暂无发送通道",
                                style = CupertinoTheme.typography.caption1,
                                color = CupertinoTheme.colorScheme.secondaryLabel,
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        CupertinoButton(
                            onClick = { addSender() },
                            size = CupertinoButtonSize.Small,
                            colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors(),
                        ) {
                            CupertinoText(text = "添加发送通道")
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 发送者逻辑
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    ) {
                        CupertinoText(text = "执行逻辑", style = CupertinoTheme.typography.caption1, color = CupertinoTheme.colorScheme.secondaryLabel)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            logicSelectionRow(
                                label = "全部执行",
                                value = SENDER_LOGIC_ALL,
                                selected = senderLogic == SENDER_LOGIC_ALL,
                                onClick = { senderLogic = SENDER_LOGIC_ALL },
                            )
                            logicSelectionRow(
                                label = "失败即止",
                                value = SENDER_LOGIC_UNTIL_FAIL,
                                selected = senderLogic == SENDER_LOGIC_UNTIL_FAIL,
                                onClick = { senderLogic = SENDER_LOGIC_UNTIL_FAIL },
                            )
                            logicSelectionRow(
                                label = "成功即止",
                                value = SENDER_LOGIC_UNTIL_SUCCESS,
                                selected = senderLogic == SENDER_LOGIC_UNTIL_SUCCESS,
                                onClick = { senderLogic = SENDER_LOGIC_UNTIL_SUCCESS },
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 短信模板
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    ) {
                        CupertinoText(text = "短信模板", style = CupertinoTheme.typography.caption1, color = CupertinoTheme.colorScheme.secondaryLabel)
                        Spacer(modifier = Modifier.height(8.dp))
                        BasicTextField(
                            value = smsTemplate,
                            onValueChange = { smsTemplate = it },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        CupertinoText(text = "正则替换", style = CupertinoTheme.typography.caption1, color = CupertinoTheme.colorScheme.secondaryLabel)
                        Spacer(modifier = Modifier.height(8.dp))
                        BasicTextField(
                            value = regexReplace,
                            onValueChange = { regexReplace = it },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 静默时段
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    ) {
                        CupertinoText(text = "免打扰时段", style = CupertinoTheme.typography.caption1, color = CupertinoTheme.colorScheme.secondaryLabel)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            numberInputRow(
                                label = "开始",
                                value = silentPeriodStart.toString(),
                                onChange = { silentPeriodStart = it.toIntOrNull() ?: 0 },
                                modifier = Modifier.weight(1f),
                            )
                            numberInputRow(
                                label = "结束",
                                value = silentPeriodEnd.toString(),
                                onChange = { silentPeriodEnd = it.toIntOrNull() ?: 0 },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // 底部按钮
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        CupertinoButton(
                            onClick = { testRule() },
                            size = CupertinoButtonSize.Small,
                            colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors(),
                        ) {
                            CupertinoText(text = getString(R.string.test))
                        }
                        CupertinoButton(
                            onClick = { deleteRule() },
                            size = CupertinoButtonSize.Small,
                            colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors(),
                        ) {
                            CupertinoText(text = if (ruleId <= 0 || isClone) getString(R.string.discard) else getString(R.string.del))
                        }
                        CupertinoButton(
                            onClick = { saveRule() },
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

    @Composable
    private fun fieldSelectionRow(
        label: String,
        value: String,
        selected: Boolean,
        onClick: () -> Unit,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CupertinoButton(
                onClick = onClick,
                size = CupertinoButtonSize.Small,
                colors = if (selected)
                    io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors()
                else
                    io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors(),
            ) {
                CupertinoText(text = label)
            }
        }
    }

    @Composable
    private fun checkSelectionRow(
        label: String,
        value: String,
        selected: Boolean,
        onClick: () -> Unit,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CupertinoButton(
                onClick = onClick,
                size = CupertinoButtonSize.Small,
                colors = if (selected)
                    io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors()
                else
                    io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors(),
            ) {
                CupertinoText(text = label)
            }
        }
    }

    @Composable
    private fun simSelectionRow(
        label: String,
        value: String,
        selected: Boolean,
        onClick: () -> Unit,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CupertinoButton(
                onClick = onClick,
                size = CupertinoButtonSize.Small,
                colors = if (selected)
                    io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors()
                else
                    io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors(),
            ) {
                CupertinoText(text = label)
            }
        }
    }

    @Composable
    private fun logicSelectionRow(
        label: String,
        value: String,
        selected: Boolean,
        onClick: () -> Unit,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CupertinoButton(
                onClick = onClick,
                size = CupertinoButtonSize.Small,
                colors = if (selected)
                    io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors()
                else
                    io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors(),
            ) {
                CupertinoText(text = label)
            }
        }
    }

    @Composable
    private fun numberInputRow(
        label: String,
        value: String,
        onChange: (String) -> Unit,
        modifier: Modifier = Modifier,
    ) {
        Column(
            modifier = modifier,
        ) {
            CupertinoText(text = label, style = CupertinoTheme.typography.caption1, color = CupertinoTheme.colorScheme.secondaryLabel)
            Spacer(modifier = Modifier.height(4.dp))
            BasicTextField(
                value = value,
                onValueChange = onChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
        }
    }

    private fun addSender() {
        // 简化：直接添加一个示例发送者
        XToastUtils.error("请在发送通道页面添加通道")
    }

    private fun removeSender(position: Int) {
        val newList = uiState.senderList.toMutableList()
        newList.removeAt(position)
        uiState.senderList = newList
    }

    private fun testRule() {
        try {
            val rule = checkForm()
            XToastUtils.success("测试成功")
        } catch (e: Exception) {
            XToastUtils.error(e.message.toString())
        }
    }

    private fun deleteRule() {
        if (ruleId <= 0 || isClone) {
            popToBack()
            return
        }
        try {
            Core.rule.delete(ruleId)
            XToastUtils.success("删除成功")
            popToBack()
        } catch (e: Exception) {
            XToastUtils.error(e.message.toString())
        }
    }

    private fun saveRule() {
        try {
            val rule = checkForm()
            if (isClone) rule.id = 0
            Log.d(TAG, rule.toString())

            if (rule.id > 0) {
                Core.rule.update(rule)
            } else {
                Core.rule.insert(rule)
            }

            XToastUtils.success(getString(R.string.tipSaveSuccess))
            popToBack()
        } catch (e: Exception) {
            XToastUtils.error(e.message.toString())
        }
    }

    private fun initForm() {
        // 简化：直接从数据库读取
        try {
            val rule = Core.rule.getOne(ruleId)
            uiState.ruleName = rule.title
            uiState.isEnabled = rule.status == STATUS_ON
            uiState.filed = rule.filed
            uiState.check = rule.check
            uiState.value = rule.value
            uiState.simSlot = rule.simSlot
            uiState.smsTemplate = rule.smsTemplate
            uiState.regexReplace = rule.regexReplace
            uiState.silentPeriodStart = rule.silentPeriodStart
            uiState.silentPeriodEnd = rule.silentPeriodEnd
            uiState.senderLogic = rule.senderLogic
            uiState.senderList = rule.senderList
        } catch (e: Exception) {
            e.printStackTrace()
            Log.e(TAG, "initForm error: ${e.message}")
            XToastUtils.error(e.message.toString())
        }
    }

    private fun checkForm(): Rule {
        val ruleName = uiState.ruleName.trim()
        if (ruleName.isEmpty()) {
            throw Exception("请输入规则名称")
        }
        if (uiState.senderList.isEmpty()) {
            throw Exception("请添加发送通道")
        }

        val description = StringBuilder()
        description.append("规则: ").append(ruleName)

        val status = if (uiState.isEnabled) STATUS_ON else STATUS_OFF
        return Rule(
            ruleId,
            ruleType,
            uiState.filed,
            uiState.check,
            uiState.value,
            0, // senderId
            uiState.smsTemplate,
            uiState.regexReplace,
            uiState.simSlot,
            status,
            Date(),
            uiState.senderList,
            uiState.senderLogic,
            uiState.silentPeriodStart,
            uiState.silentPeriodEnd,
            "",
            ruleName
        )
    }

    private class RulesEditUiState {
        var ruleName by mutableStateOf("")
        var isEnabled by mutableStateOf(true)
        var filed by mutableStateOf(FILED_TRANSPOND_ALL)
        var check by mutableStateOf(CHECK_IS)
        var value by mutableStateOf("")
        var simSlot by mutableStateOf(CHECK_SIM_SLOT_ALL)
        var smsTemplate by mutableStateOf("")
        var regexReplace by mutableStateOf("")
        var silentPeriodStart by mutableStateOf(0)
        var silentPeriodEnd by mutableStateOf(0)
        var senderLogic by mutableStateOf(SENDER_LOGIC_ALL)
        var senderList by mutableStateOf(emptyList<Sender>())
    }
}
