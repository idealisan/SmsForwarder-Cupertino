package cn.ppps.forwarder.fragment

import android.content.Intent
import android.os.Build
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
import cn.ppps.forwarder.App
import cn.ppps.forwarder.R
import cn.ppps.forwarder.core.BaseFragment
import cn.ppps.forwarder.database.AppDatabase
import cn.ppps.forwarder.database.entity.Frpc
import cn.ppps.forwarder.database.viewmodel.FrpcViewModel
import cn.ppps.forwarder.databinding.FragmentFrpcsBinding
import cn.ppps.forwarder.service.ForegroundService
import cn.ppps.forwarder.utils.ACTION_START
import cn.ppps.forwarder.utils.EVENT_FRPC_DELETE_CONFIG
import cn.ppps.forwarder.utils.EVENT_FRPC_RUNNING_ERROR
import cn.ppps.forwarder.utils.EVENT_FRPC_RUNNING_SUCCESS
import cn.ppps.forwarder.utils.EVENT_FRPC_UPDATE_CONFIG
import cn.ppps.forwarder.utils.FRPC_LIB_VERSION
import cn.ppps.forwarder.utils.FrpcUtils
import cn.ppps.forwarder.utils.INTENT_FRPC_APPLY_FILE
import cn.ppps.forwarder.utils.INTENT_FRPC_EDIT_FILE
import cn.ppps.forwarder.utils.XToastUtils
import com.jeremyliao.liveeventbus.LiveEventBus
import com.xuexiang.xpage.annotation.Page
import com.xuexiang.xpage.base.XPageActivity
import com.xuexiang.xpage.core.PageOption
import com.xuexiang.xui.widget.actionbar.TitleBar
import frpclib.Frpclib
import io.github.robinpcrd.cupertino.CupertinoAlertDialog
import io.github.robinpcrd.cupertino.CupertinoButton
import io.github.robinpcrd.cupertino.CupertinoButtonSize
import io.github.robinpcrd.cupertino.CupertinoSurface
import io.github.robinpcrd.cupertino.CupertinoText
import io.github.robinpcrd.cupertino.ExperimentalCupertinoApi
import io.github.robinpcrd.cupertino.default
import io.github.robinpcrd.cupertino.destructive
import io.github.robinpcrd.cupertino.theme.CupertinoTheme
import kotlinx.coroutines.launch

@Page(name = "Frp内网穿透")
class FrpcFragment : BaseFragment<FragmentFrpcsBinding?>() {

    private val viewModel: FrpcViewModel = FrpcViewModel(
        AppDatabase.getInstance(requireContext()).frpcDao()
    )

    override fun viewBindingInflate(
        inflater: LayoutInflater,
        container: ViewGroup,
    ): FragmentFrpcsBinding {
        return FragmentFrpcsBinding.inflate(inflater, container, false)
    }

    override fun initTitle(): TitleBar? {
        val titleBar = super.initTitle()!!.setImmersive(false)
        titleBar.setTitle(R.string.menu_frpc)
        titleBar.addAction(object : com.xuexiang.xui.widget.actionbar.TitleBar.ImageAction(R.drawable.ic_logcat) {
            override fun performAction(view: View) {
                openNewPage(LogcatFragment::class.java)
            }
        })
        titleBar.addAction(object : com.xuexiang.xui.widget.actionbar.TitleBar.ImageAction(R.drawable.ic_add) {
            override fun performAction(view: View) {
                FrpcUtils.getStringFromRaw(requireContext(), R.raw.frpc).subscribeOn(io.reactivex.schedulers.Schedulers.io()).observeOn(io.reactivex.android.schedulers.AndroidSchedulers.mainThread()).subscribe(object : io.reactivex.Observer<String?> {
                    override fun onSubscribe(d: io.reactivex.disposables.Disposable) {}
                    override fun onNext(content: String) {
                        LiveEventBus.get<Frpc>(INTENT_FRPC_EDIT_FILE).post(Frpc(config = content))
                        PageOption.to(FrpcEditFragment::class.java).setNewActivity(true).open((requireContext() as XPageActivity))
                    }
                    override fun onError(e: Throwable) {
                        e.message?.let { XToastUtils.error(it) }
                    }
                    override fun onComplete() {}
                })
            }
        })
        return titleBar
    }

    override fun initViews() {
        binding!!.composeFrpcs.setContent {
            FrpcsContent(viewModel)
        }
        // 监听 Frpc 状态变化
        LiveEventBus.get(EVENT_FRPC_UPDATE_CONFIG, Frpc::class.java).observe(this) { /* 列表会自动重新收集 */ }
        LiveEventBus.get(EVENT_FRPC_DELETE_CONFIG, Frpc::class.java).observe(this) { /* 列表会自动重新收集 */ }
        LiveEventBus.get(EVENT_FRPC_RUNNING_ERROR, String::class.java).observe(this) {
            XToastUtils.error(getString(R.string.frpc_failed_to_run))
        }
        LiveEventBus.get(EVENT_FRPC_RUNNING_SUCCESS, String::class.java).observe(this) { /* 成功提示 */ }
    }

    @OptIn(ExperimentalCupertinoApi::class)
    @Composable
    private fun FrpcsContent(viewModel: FrpcViewModel) {
        val frpcs by viewModel.frpcs.collectAsState(initial = emptyList<Frpc>())

        CupertinoTheme {
            CupertinoSurface(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Frpc 列表
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        items(
                            items = frpcs,
                            key = { it.uid },
                        ) { frpcItem: Frpc ->
                            FrpcItem(
                                frpc = frpcItem,
                                onCopy = {
                                    val cm = requireContext().getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                    cm.setPrimaryClip(android.content.ClipData.newPlainText("uid", frpcItem.uid))
                                    XToastUtils.info(String.format(getString(R.string.copied_to_clipboard), frpcItem.uid))
                                },
                                onPlay = {
                                    handlePlay(frpcItem)
                                },
                                onEdit = {
                                    if (!(App.FrpclibInited && Frpclib.isRunning(frpcItem.uid))) {
                                        LiveEventBus.get<Frpc>(INTENT_FRPC_EDIT_FILE).post(frpcItem)
                                        PageOption.to(FrpcEditFragment::class.java)
                                            .setNewActivity(true)
                                            .open((requireContext() as XPageActivity))
                                    } else {
                                        XToastUtils.warning(R.string.tipServiceRunning)
                                    }
                                },
                                onDelete = {
                                    if (App.FrpclibInited && Frpclib.isRunning(frpcItem.uid)) {
                                        XToastUtils.warning(R.string.tipServiceRunning)
                                    } else {
                                        try {
                                            viewModel.delete(frpcItem)
                                            LiveEventBus.get<Frpc>(EVENT_FRPC_DELETE_CONFIG).post(frpcItem)
                                            XToastUtils.success(getString(R.string.successfully_deleted))
                                        } catch (e: Exception) {
                                            e.message?.let { XToastUtils.error(it) }
                                        }
                                    }
                                },
                            )
                        }
                    }

                    // 空状态
                    if (frpcs.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 40.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            CupertinoText(
                                text = "暂无 Frp 配置",
                                style = CupertinoTheme.typography.footnote,
                                color = CupertinoTheme.colorScheme.secondaryLabel,
                            )
                        }
                    }
                }
            }
        }
    }

    @OptIn(ExperimentalCupertinoApi::class)
    @Composable
    private fun FrpcItem(
        frpc: Frpc,
        onCopy: () -> Unit,
        onPlay: () -> Unit,
        onEdit: () -> Unit,
        onDelete: () -> Unit,
    ) {
        val isRunning = App.FrpclibInited && Frpclib.isRunning(frpc.uid)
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
                        text = frpc.name,
                        style = CupertinoTheme.typography.body,
                        maxLines = 2,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    CupertinoText(
                        text = if (frpc.config.length > 20) "${frpc.config.substring(0, 20)}..." else frpc.config,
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
                        onClick = { onCopy() },
                        size = CupertinoButtonSize.Small,
                        colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.grayButtonColors(),
                    ) {
                        CupertinoText(text = "复制")
                    }

                    CupertinoButton(
                        onClick = { onPlay() },
                        size = CupertinoButtonSize.Small,
                        colors = if (isRunning) {
                            io.github.robinpcrd.cupertino.CupertinoButtonDefaults.filledButtonColors()
                        } else {
                            io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors()
                        },
                    ) {
                        CupertinoText(text = if (isRunning) "停止" else "运行")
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

    private fun handlePlay(frpc: Frpc) {
        if (!App.FrpclibInited) {
            XToastUtils.error(String.format(getString(R.string.frpclib_download_title), FRPC_LIB_VERSION))
            return
        }
        if (!ForegroundService.isRunning) {
            val serviceIntent = Intent(requireContext(), ForegroundService::class.java)
            serviceIntent.action = ACTION_START
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                requireContext().startForegroundService(serviceIntent)
            } else {
                requireContext().startService(serviceIntent)
            }
        }
        if (Frpclib.isRunning(frpc.uid)) {
            Frpclib.close(frpc.uid)
            LiveEventBus.get<Frpc>(EVENT_FRPC_UPDATE_CONFIG).post(frpc)
            return
        }
        FrpcUtils.waitService(ForegroundService::class.java.name, requireContext()).subscribeOn(io.reactivex.schedulers.Schedulers.io()).observeOn(io.reactivex.android.schedulers.AndroidSchedulers.mainThread()).subscribe(object : io.reactivex.CompletableObserver {
            override fun onSubscribe(d: io.reactivex.disposables.Disposable) {}
            override fun onComplete() {
                LiveEventBus.get<String>(INTENT_FRPC_APPLY_FILE).postAcrossProcess(frpc.uid)
                LiveEventBus.get<Frpc>(EVENT_FRPC_UPDATE_CONFIG).post(frpc)
            }
            override fun onError(e: Throwable) {
                e.message?.let { XToastUtils.error(it) }
            }
        })
    }
}
