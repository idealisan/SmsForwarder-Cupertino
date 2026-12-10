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
import cn.ppps.forwarder.databinding.FragmentTasksActionFrpcBinding
import cn.ppps.forwarder.database.entity.Frpc
import cn.ppps.forwarder.entity.MsgInfo
import cn.ppps.forwarder.entity.TaskSetting
import cn.ppps.forwarder.entity.action.FrpcSetting
import cn.ppps.forwarder.utils.KEY_BACK_DATA_ACTION
import cn.ppps.forwarder.utils.KEY_BACK_DESCRIPTION_ACTION
import cn.ppps.forwarder.utils.KEY_EVENT_DATA_ACTION
import cn.ppps.forwarder.utils.Log
import cn.ppps.forwarder.utils.TASK_ACTION_FRPC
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
import io.github.robinpcrd.cupertino.CupertinoText
import io.github.robinpcrd.cupertino.ExperimentalCupertinoApi
import io.github.robinpcrd.cupertino.theme.CupertinoTheme
import io.reactivex.SingleObserver
import io.reactivex.android.schedulers.AndroidSchedulers
import io.reactivex.disposables.Disposable
import io.reactivex.schedulers.Schedulers
import java.util.Date

@Page(name = "Frpc")
class FrpcFragment : BaseFragment<FragmentTasksActionFrpcBinding?>() {

    private val TAG: String = FrpcFragment::class.java.simpleName

    @JvmField
    @AutoWired(name = KEY_EVENT_DATA_ACTION)
    var eventData: String? = null

    // 所有 Frpc
    private var frpcListAll = mutableListOf<Frpc>()
    // 已选 Frpc 列表
    private var frpcListSelected = mutableListOf<Frpc>()
    private var frpcUid = ""

    override fun initArgs() {
        XRouter.getInstance().inject(this)
    }

    override fun viewBindingInflate(
        inflater: LayoutInflater,
        container: ViewGroup,
    ): FragmentTasksActionFrpcBinding {
        return FragmentTasksActionFrpcBinding.inflate(inflater, container, false)
    }

    override fun initTitle(): TitleBar? {
        val titleBar = super.initTitle()!!.setImmersive(false)
        titleBar.setTitle(R.string.task_frpc)
        return titleBar
    }

    override fun initViews() {
        Log.d(TAG, "initViews eventData:$eventData")
        if (eventData != null) {
            val settingVo = Gson().fromJson(eventData, FrpcSetting::class.java)
            Log.d(TAG, "initViews settingVo:$settingVo")
            frpcListSelected.clear()
            frpcListSelected.addAll(settingVo.frpcList)
            frpcUid = settingVo.frpcList.firstOrNull()?.uid ?: ""
            Log.d(TAG, "initViews settingVo:$settingVo")
        }

        // 获取 Frpc 列表
        getFrpcList()

        // 设置 Compose 内容
        binding!!.composeFrpc.setContent {
            FrpcContent()
        }
    }

    private fun getFrpcList() {
        Core.frpc.getAll()
            .subscribeOn(Schedulers.io())
            .observeOn(AndroidSchedulers.mainThread())
            .subscribe(object : SingleObserver<List<Frpc>> {
                override fun onSubscribe(d: Disposable) {}

                override fun onError(e: Throwable) {
                    e.printStackTrace()
                    Log.e(TAG, "getFrpcList error: ${e.message}")
                }

                override fun onSuccess(frpcList: List<Frpc>) {
                    if (frpcList.isEmpty()) {
                        XToastUtils.error(R.string.add_frpc_first)
                        return
                    }
                    frpcListAll.clear()
                    frpcListAll.addAll(frpcList)
                }
            })
    }

    @OptIn(ExperimentalCupertinoApi::class)
    @Composable
    private fun FrpcContent() {
        // action: "start" 或 "stop"
        var isStart by remember { mutableStateOf(true) }

        // 从 eventData 恢复状态
        var restored by remember { mutableStateOf(false) }
        if (!restored && eventData != null) {
            restored = true
            try {
                val settingVo = Gson().fromJson(eventData, FrpcSetting::class.java)
                isStart = settingVo.action == "start"
            } catch (e: Exception) {
                Log.d(TAG, "restore eventData error: ${e.message}")
            }
        }

        // 计算描述
        val description = buildDescription(isStart)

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
                            text = getString(R.string.task_frpc),
                            style = CupertinoTheme.typography.headline,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        CupertinoText(
                            text = getString(R.string.task_frpc_tips),
                            style = CupertinoTheme.typography.caption1,
                            color = CupertinoTheme.colorScheme.secondaryLabel,
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 启动/停止单选
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
                        ) {
                            CupertinoButton(
                                onClick = { isStart = true },
                                size = CupertinoButtonSize.Small,
                                colors = if (isStart) {
                                    io.github.robinpcrd.cupertino.CupertinoButtonDefaults.filledButtonColors()
                                } else {
                                    io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors()
                                },
                            ) {
                                CupertinoText(text = getString(R.string.start_server))
                            }
                            CupertinoButton(
                                onClick = { isStart = false },
                                size = CupertinoButtonSize.Small,
                                colors = if (!isStart) {
                                    io.github.robinpcrd.cupertino.CupertinoButtonDefaults.filledButtonColors()
                                } else {
                                    io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors()
                                },
                            ) {
                                CupertinoText(text = getString(R.string.stop_server))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 指定 Frpc 选择
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        CupertinoText(
                            text = getString(R.string.specified_frpc),
                            style = CupertinoTheme.typography.body,
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        // 可用 Frpc 按钮列表
                        if (frpcListAll.isNotEmpty()) {
                            LazyColumn(
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                items(frpcListAll) { frpc ->
                                    val isSelected = frpcListSelected.any { it.uid == frpc.uid }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        CupertinoButton(
                                            onClick = {
                                                if (!isSelected) {
                                                    frpcListSelected.add(frpc)
                                                } else {
                                                    XToastUtils.warning(getString(R.string.frpc_contains_tips))
                                                }
                                            },
                                            size = CupertinoButtonSize.Small,
                                            colors = if (isSelected) {
                                                io.github.robinpcrd.cupertino.CupertinoButtonDefaults.filledButtonColors()
                                            } else {
                                                io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors()
                                            },
                                        ) {
                                            CupertinoText(text = frpc.name)
                                        }
                                    }
                                }
                            }
                        } else {
                            CupertinoText(
                                text = getString(R.string.add_frpc_first),
                                style = CupertinoTheme.typography.caption1,
                                color = CupertinoTheme.colorScheme.secondaryLabel,
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // 已选 Frpc 列表
                        if (frpcListSelected.isNotEmpty()) {
                            CupertinoText(
                                text = "已选 Frpc (${frpcListSelected.size})",
                                style = CupertinoTheme.typography.caption1,
                                color = CupertinoTheme.colorScheme.secondaryLabel,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            LazyColumn(
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                items(frpcListSelected) { frpc ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        CupertinoText(
                                            text = frpc.name,
                                            style = CupertinoTheme.typography.body,
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        CupertinoButton(
                                            onClick = {
                                                frpcListSelected.removeAll { it.uid == frpc.uid }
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
                                val action = if (isStart) "start" else "stop"
                                val settingVo = FrpcSetting(
                                    description = description,
                                    action = action,
                                    frpcList = frpcListSelected.toList(),
                                )
                                val intent = Intent()
                                intent.putExtra(KEY_BACK_DESCRIPTION_ACTION, settingVo.description)
                                intent.putExtra(KEY_BACK_DATA_ACTION, Gson().toJson(settingVo))
                                setFragmentResult(TASK_ACTION_FRPC, intent)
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
                                val action = if (isStart) "start" else "stop"
                                val settingVo = FrpcSetting(
                                    description = description,
                                    action = action,
                                    frpcList = frpcListSelected.toList(),
                                )
                                val taskAction = TaskSetting(
                                    TASK_ACTION_FRPC,
                                    getString(R.string.task_frpc),
                                    settingVo.description,
                                    Gson().toJson(settingVo),
                                    requestCode,
                                )
                                val taskActionsJson = Gson().toJson(arrayListOf(taskAction))
                                val msgInfo = MsgInfo(
                                    "task",
                                    getString(R.string.task_frpc),
                                    settingVo.description,
                                    Date(),
                                    getString(R.string.task_frpc),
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

    private fun buildDescription(isStart: Boolean): String {
        val desc = StringBuilder()
        desc.append(if (isStart) getString(R.string.enable) else getString(R.string.disable))
        if (frpcListSelected.isEmpty()) {
            desc.append(getString(R.string.all_auto_started_frpc))
        } else {
            desc.append(getString(R.string.specified_frpc)).append(": ")
            desc.append(frpcListSelected.joinToString(",") { it.name })
        }
        return desc.toString()
    }
}
