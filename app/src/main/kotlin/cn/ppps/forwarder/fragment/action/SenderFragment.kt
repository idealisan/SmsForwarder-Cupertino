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
import cn.ppps.forwarder.databinding.FragmentTasksActionSenderBinding
import cn.ppps.forwarder.database.entity.Sender
import cn.ppps.forwarder.entity.MsgInfo
import cn.ppps.forwarder.entity.TaskSetting
import cn.ppps.forwarder.entity.action.SenderSetting
import cn.ppps.forwarder.utils.KEY_BACK_DATA_ACTION
import cn.ppps.forwarder.utils.KEY_BACK_DESCRIPTION_ACTION
import cn.ppps.forwarder.utils.KEY_EVENT_DATA_ACTION
import cn.ppps.forwarder.utils.Log
import cn.ppps.forwarder.utils.TASK_ACTION_SENDER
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

@Page(name = "Sender")
class SenderFragment : BaseFragment<FragmentTasksActionSenderBinding?>() {

    private val TAG: String = SenderFragment::class.java.simpleName

    @JvmField
    @AutoWired(name = KEY_EVENT_DATA_ACTION)
    var eventData: String? = null

    // 所有发送通道
    private var senderListAll = mutableListOf<Sender>()
    // 已选发送通道列表
    private var senderListSelected = mutableListOf<Sender>()
    private var senderId = 0L

    override fun initArgs() {
        XRouter.getInstance().inject(this)
    }

    override fun viewBindingInflate(
        inflater: LayoutInflater,
        container: ViewGroup,
    ): FragmentTasksActionSenderBinding {
        return FragmentTasksActionSenderBinding.inflate(inflater, container, false)
    }

    override fun initTitle(): TitleBar? {
        val titleBar = super.initTitle()!!.setImmersive(false)
        titleBar.setTitle(R.string.task_sender)
        return titleBar
    }

    override fun initViews() {
        Log.d(TAG, "initViews eventData:$eventData")
        if (eventData != null) {
            val settingVo = Gson().fromJson(eventData, SenderSetting::class.java)
            Log.d(TAG, settingVo.senderList.toString())
            senderListSelected.clear()
            senderListSelected.addAll(settingVo.senderList)
            senderId = settingVo.senderList.firstOrNull()?.id ?: 0L
            Log.d(TAG, "initViews settingVo:$settingVo")
        }

        // 获取发送通道列表
        getSenderList()

        // 设置 Compose 内容
        binding!!.composeSender.setContent {
            SenderContent()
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
    private fun SenderContent() {
        var isEnabled by remember { mutableStateOf(true) }

        // 从 eventData 恢复状态
        var restored by remember { mutableStateOf(false) }
        if (!restored && eventData != null) {
            restored = true
            try {
                val settingVo = Gson().fromJson(eventData, SenderSetting::class.java)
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
                            text = getString(R.string.task_sender),
                            style = CupertinoTheme.typography.headline,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        CupertinoText(
                            text = getString(R.string.task_sender_tips),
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

                    // 指定发送通道选择
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        CupertinoText(
                            text = getString(R.string.specified_sender),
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
                                if (senderListSelected.isEmpty()) {
                                    XToastUtils.error(getString(R.string.new_sender_first))
                                    return@CupertinoButton
                                }
                                val status = if (isEnabled) 1 else 0
                                val settingVo = SenderSetting(
                                    description = buildDescription(status),
                                    status = status,
                                    senderList = senderListSelected.toList(),
                                )
                                val intent = Intent()
                                intent.putExtra(KEY_BACK_DESCRIPTION_ACTION, settingVo.description)
                                intent.putExtra(KEY_BACK_DATA_ACTION, Gson().toJson(settingVo))
                                setFragmentResult(TASK_ACTION_SENDER, intent)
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
                                if (senderListSelected.isEmpty()) {
                                    XToastUtils.error(getString(R.string.new_sender_first))
                                    return@CupertinoButton
                                }
                                val status = if (isEnabled) 1 else 0
                                val settingVo = SenderSetting(
                                    description = buildDescription(status),
                                    status = status,
                                    senderList = senderListSelected.toList(),
                                )
                                val taskAction = TaskSetting(
                                    TASK_ACTION_SENDER,
                                    getString(R.string.task_sender),
                                    settingVo.description,
                                    Gson().toJson(settingVo),
                                    requestCode,
                                )
                                val taskActionsJson = Gson().toJson(arrayListOf(taskAction))
                                val msgInfo = MsgInfo(
                                    "task",
                                    getString(R.string.task_sender),
                                    settingVo.description,
                                    Date(),
                                    getString(R.string.task_sender),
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
        desc.append(getString(R.string.menu_senders))
        desc.append(", ")
        desc.append(getString(R.string.specified_sender))
        desc.append(": ")
        desc.append(senderListSelected.joinToString(",") { "[${it.id}]${it.name}" })
        return desc.toString()
    }
}
