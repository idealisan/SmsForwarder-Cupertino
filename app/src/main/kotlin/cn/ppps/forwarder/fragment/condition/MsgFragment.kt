package cn.ppps.forwarder.fragment.condition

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
import cn.ppps.forwarder.core.CupertinoUi
import cn.ppps.forwarder.database.entity.Rule
import cn.ppps.forwarder.databinding.FragmentTasksConditionMsgBinding
import cn.ppps.forwarder.entity.MsgInfo
import cn.ppps.forwarder.utils.CHECK_CONTAIN
import cn.ppps.forwarder.utils.CHECK_END_WITH
import cn.ppps.forwarder.utils.CHECK_IS
import cn.ppps.forwarder.utils.CHECK_NOT_CONTAIN
import cn.ppps.forwarder.utils.CHECK_REGEX
import cn.ppps.forwarder.utils.CHECK_SIM_SLOT_1
import cn.ppps.forwarder.utils.CHECK_SIM_SLOT_2
import cn.ppps.forwarder.utils.CHECK_SIM_SLOT_ALL
import cn.ppps.forwarder.utils.CHECK_START_WITH
import cn.ppps.forwarder.utils.CommonUtils
import cn.ppps.forwarder.utils.EVENT_LOAD_APP_LIST
import cn.ppps.forwarder.utils.FILED_CALL_TYPE
import cn.ppps.forwarder.utils.FILED_INFORM_CONTENT
import cn.ppps.forwarder.utils.FILED_MSG_CONTENT
import cn.ppps.forwarder.utils.FILED_MULTI_MATCH
import cn.ppps.forwarder.utils.FILED_PACKAGE_NAME
import cn.ppps.forwarder.utils.FILED_PHONE_NUM
import cn.ppps.forwarder.utils.FILED_TRANSPOND_ALL
import cn.ppps.forwarder.utils.FILED_UID
import cn.ppps.forwarder.utils.KEY_BACK_DATA_CONDITION
import cn.ppps.forwarder.utils.KEY_BACK_DESCRIPTION_CONDITION
import cn.ppps.forwarder.utils.KEY_EVENT_DATA_CONDITION
import cn.ppps.forwarder.utils.KEY_EVENT_PARAMS_CONDITION
import cn.ppps.forwarder.utils.Log
import cn.ppps.forwarder.utils.SettingUtils
import cn.ppps.forwarder.utils.STATUS_ON
import cn.ppps.forwarder.utils.TASK_CONDITION_APP
import cn.ppps.forwarder.utils.TASK_CONDITION_CALL
import cn.ppps.forwarder.utils.TASK_CONDITION_SMS
import cn.ppps.forwarder.utils.XToastUtils
import com.google.gson.Gson
import com.jeremyliao.liveeventbus.LiveEventBus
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
import java.util.Date

@Page(name = "Msg")
@Suppress("PrivatePropertyName")
class MsgFragment : BaseFragment<FragmentTasksConditionMsgBinding?>() {

    private val TAG: String = MsgFragment::class.java.simpleName

    @JvmField
    @AutoWired(name = KEY_EVENT_PARAMS_CONDITION)
    var ruleType: String = "sms"

    @JvmField
    @AutoWired(name = KEY_EVENT_DATA_CONDITION)
    var eventData: String? = null

    // UI 状态
    private val uiState = MsgUiState()

    override fun initArgs() {
        XRouter.getInstance().inject(this)
    }

    override fun viewBindingInflate(
        inflater: LayoutInflater,
        container: ViewGroup,
    ): FragmentTasksConditionMsgBinding {
        return FragmentTasksConditionMsgBinding.inflate(inflater, container, false)
    }

    override fun initTitle(): TitleBar? {
        val titleBar = super.initTitle()!!.setImmersive(false)
        when (ruleType) {
            "app" -> {
                titleBar.setTitle(R.string.task_app)
            }
            "call" -> {
                titleBar.setTitle(R.string.task_call)
            }
            else -> {
                titleBar.setTitle(R.string.task_sms)
            }
        }
        return titleBar
    }

    override fun initViews() {
        // 恢复设置
        if (eventData != null) {
            val rule = Gson().fromJson(eventData, Rule::class.java)
            Log.d(TAG, rule.toString())
            uiState.filed = rule.filed
            uiState.check = rule.check
            uiState.value = rule.value
            uiState.simSlot = rule.simSlot
            uiState.description = rule.description
            if (ruleType == "call" && rule.filed == FILED_CALL_TYPE) {
                uiState.callType = rule.value.toInt()
            }
        } else {
            uiState.filed = FILED_TRANSPOND_ALL
            uiState.check = CHECK_IS
            uiState.simSlot = CHECK_SIM_SLOT_ALL
        }

        binding!!.composeMsg.setContent {
            MsgContent(uiState)
        }

        // LiveEventBus 监听应用列表加载完成
        LiveEventBus.get(EVENT_LOAD_APP_LIST, String::class.java).observeForever { result ->
            Log.d(TAG, "EVENT_LOAD_APP_LIST: $result")
        }
    }

    @OptIn(ExperimentalCupertinoApi::class)
    @Composable
    private fun MsgContent(uiState: MsgUiState) {
        var filed by remember { mutableStateOf(uiState.filed) }
        var check by remember { mutableStateOf(uiState.check) }
        var simSlot by remember { mutableStateOf(uiState.simSlot) }
        var value by remember { mutableStateOf(uiState.value) }
        var callType by remember { mutableStateOf(uiState.callType) }
        var description by remember { mutableStateOf(uiState.description) }

        // 同步 uiState 变化
        androidx.compose.runtime.LaunchedEffect(uiState) {
            filed = uiState.filed
            check = uiState.check
            simSlot = uiState.simSlot
            value = uiState.value
            callType = uiState.callType
            description = uiState.description
        }

        val isApp = ruleType == "app"
        val isCall = ruleType == "call"

        CupertinoTheme {
            CupertinoSurface(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // 标题
                    when (ruleType) {
                        "app" -> CupertinoText(text = getString(R.string.task_app), style = CupertinoTheme.typography.body)
                        "call" -> CupertinoText(text = getString(R.string.task_call), style = CupertinoTheme.typography.body)
                        else -> CupertinoText(text = getString(R.string.task_sms), style = CupertinoTheme.typography.body)
                    }
                    Spacer(modifier = Modifier.height(16.dp))

                    // 字段选择
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    ) {
                        CupertinoText(text = "字段", style = CupertinoTheme.typography.caption1, color = CupertinoTheme.colorScheme.secondaryLabel)
                        Spacer(modifier = Modifier.height(8.dp))
                        fieldSelectionRow(
                            label = getString(R.string.field_transpond_all),
                            value = FILED_TRANSPOND_ALL,
                            selected = filed == FILED_TRANSPOND_ALL,
                            onClick = { filed = FILED_TRANSPOND_ALL },
                        )
                        fieldSelectionRow(
                            label = getString(R.string.field_msg_content),
                            value = FILED_MSG_CONTENT,
                            selected = filed == FILED_MSG_CONTENT,
                            onClick = { filed = FILED_MSG_CONTENT },
                        )
                        fieldSelectionRow(
                            label = getString(R.string.field_phone_num),
                            value = FILED_PHONE_NUM,
                            selected = filed == FILED_PHONE_NUM,
                            onClick = { filed = FILED_PHONE_NUM },
                        )
                        if (isCall) {
                            fieldSelectionRow(
                                label = getString(R.string.field_call_type),
                                value = FILED_CALL_TYPE,
                                selected = filed == FILED_CALL_TYPE,
                                onClick = { filed = FILED_CALL_TYPE },
                            )
                        }
                        if (isApp) {
                            fieldSelectionRow(
                                label = getString(R.string.field_package_name),
                                value = FILED_PACKAGE_NAME,
                                selected = filed == FILED_PACKAGE_NAME,
                                onClick = { filed = FILED_PACKAGE_NAME },
                            )
                            fieldSelectionRow(
                                label = getString(R.string.field_uid),
                                value = FILED_UID,
                                selected = filed == FILED_UID,
                                onClick = { filed = FILED_UID },
                            )
                            fieldSelectionRow(
                                label = getString(R.string.field_inform_content),
                                value = FILED_INFORM_CONTENT,
                                selected = filed == FILED_INFORM_CONTENT,
                                onClick = { filed = FILED_INFORM_CONTENT },
                            )
                            fieldSelectionRow(
                                label = getString(R.string.field_multi_match),
                                value = FILED_MULTI_MATCH,
                                selected = filed == FILED_MULTI_MATCH,
                                onClick = { filed = FILED_MULTI_MATCH },
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 检查类型选择（非 transpond_all）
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
                                    label = getString(R.string.check_is),
                                    value = CHECK_IS,
                                    selected = check == CHECK_IS,
                                    onClick = { check = CHECK_IS },
                                )
                                checkSelectionRow(
                                    label = getString(R.string.check_contain),
                                    value = CHECK_CONTAIN,
                                    selected = check == CHECK_CONTAIN,
                                    onClick = { check = CHECK_CONTAIN },
                                )
                                checkSelectionRow(
                                    label = getString(R.string.check_not_contain),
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
                                    label = getString(R.string.check_start_with),
                                    value = CHECK_START_WITH,
                                    selected = check == CHECK_START_WITH,
                                    onClick = { check = CHECK_START_WITH },
                                )
                                checkSelectionRow(
                                    label = getString(R.string.check_end_with),
                                    value = CHECK_END_WITH,
                                    selected = check == CHECK_END_WITH,
                                    onClick = { check = CHECK_END_WITH },
                                )
                                checkSelectionRow(
                                    label = getString(R.string.check_regex),
                                    value = CHECK_REGEX,
                                    selected = check == CHECK_REGEX,
                                    onClick = { check = CHECK_REGEX },
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    // SIM 卡槽选择（非 app）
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
                                    label = getString(R.string.sim1),
                                    value = CHECK_SIM_SLOT_1,
                                    selected = simSlot == CHECK_SIM_SLOT_1,
                                    onClick = { simSlot = CHECK_SIM_SLOT_1 },
                                )
                                simSelectionRow(
                                    label = getString(R.string.sim2),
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

                    // 值输入（非 transpond_all）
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
                            if (isCall && filed == FILED_CALL_TYPE) {
                                Spacer(modifier = Modifier.height(8.dp))
                                CupertinoText(
                                    text = "通话类型：${CALL_TYPE_MAP[callType.toString()] ?: callType}",
                                    style = CupertinoTheme.typography.caption1,
                                    color = CupertinoTheme.colorScheme.secondaryLabel,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    // 通话类型选择（仅 call 模式且字段为 call_type）
                    if (isCall && filed == FILED_CALL_TYPE) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        ) {
                            CupertinoText(text = "通话类型", style = CupertinoTheme.typography.caption1, color = CupertinoTheme.colorScheme.secondaryLabel)
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                CALL_TYPE_MAP.entries.forEach { (key, callTypeName) ->
                                    callTypeSelectionRow(
                                        label = callTypeName,
                                        selected = callType == key.toInt(),
                                        onClick = { callType = key.toInt() },
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    // 测试按钮
                    CupertinoButton(
                        onClick = {
                            testRule()
                        },
                        size = CupertinoButtonSize.Small,
                        colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors(),
                    ) {
                        CupertinoText(text = "测试")
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // 底部按钮
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        CupertinoButton(
                            onClick = {
                                popToBack()
                            },
                            size = CupertinoButtonSize.Small,
                            colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors(),
                        ) {
                            CupertinoText(text = getString(R.string.discard))
                        }
                        CupertinoButton(
                            onClick = {
                                saveRule()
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
    private fun callTypeSelectionRow(
        label: String,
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

    private fun testRule() {
        try {
            val rule = checkForm()
            val msg = MsgInfo(
                ruleType,
                if (rule.filed == FILED_PHONE_NUM) "13800138000" else "",
                rule.value,
                Date(),
                "SIM1_测试",
                0,
                0,
                1
            )
            if (rule.checkMsg(msg)) {
                XToastUtils.success(getString(R.string.matched_rule))
            } else {
                XToastUtils.error(getString(R.string.unmatched_rule))
            }
        } catch (e: Exception) {
            XToastUtils.error(e.message.toString())
        }
    }

    private fun saveRule() {
        try {
            val rule = checkForm()
            val intent = Intent()
            intent.putExtra(KEY_BACK_DESCRIPTION_CONDITION, rule.description)
            intent.putExtra(KEY_BACK_DATA_CONDITION, Gson().toJson(rule))
            val resultCode = when (ruleType) {
                "app" -> TASK_CONDITION_APP
                "call" -> TASK_CONDITION_CALL
                else -> TASK_CONDITION_SMS
            }
            setFragmentResult(resultCode, intent)
            popToBack()
        } catch (e: Exception) {
            XToastUtils.error(e.message.toString())
        }
    }

    private fun checkForm(): Rule {
        val filed = uiState.filed
        val check = uiState.check
        var value = uiState.value.trim()

        if (FILED_CALL_TYPE == filed) {
            value = uiState.callType.toString()
        } else if (FILED_TRANSPOND_ALL != filed && value.isEmpty()) {
            throw Exception(getString(R.string.invalid_match_value))
        }

        val simSlot = uiState.simSlot

        return Rule(
            0,
            ruleType,
            filed,
            check,
            value,
            0,
            "",
            "",
            simSlot,
            STATUS_ON,
            Date(),
            emptyList()
        )
    }

    private class MsgUiState {
        var filed by mutableStateOf(FILED_TRANSPOND_ALL)
        var check by mutableStateOf(CHECK_IS)
        var simSlot by mutableStateOf(CHECK_SIM_SLOT_ALL)
        var value by mutableStateOf("")
        var callType by mutableStateOf(1)
        var description by mutableStateOf("")
    }
}
