package cn.ppps.forwarder.fragment

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.ppps.forwarder.R
import cn.ppps.forwarder.core.BaseFragment
import cn.ppps.forwarder.databinding.FragmentLogcatBinding
import cn.ppps.forwarder.utils.Log
import cn.ppps.forwarder.utils.XToastUtils
import com.xuexiang.xpage.annotation.Page
import com.xuexiang.xui.widget.actionbar.TitleBar
import io.github.robinpcrd.cupertino.ExperimentalCupertinoApi
import io.github.robinpcrd.cupertino.theme.CupertinoTheme
import io.github.robinpcrd.cupertino.CupertinoSurface
import io.github.robinpcrd.cupertino.CupertinoButton
import io.github.robinpcrd.cupertino.CupertinoButtonSize
import io.github.robinpcrd.cupertino.CupertinoText
import io.github.robinpcrd.cupertino.CupertinoButtonDefaults
import io.reactivex.Observable
import io.reactivex.ObservableEmitter
import io.reactivex.android.schedulers.AndroidSchedulers
import io.reactivex.disposables.Disposable
import io.reactivex.schedulers.Schedulers
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.HashSet
import java.util.LinkedHashSet

@Page(name = "Logcat")
class LogcatFragment : BaseFragment<FragmentLogcatBinding?>() {

    override fun viewBindingInflate(
        inflater: LayoutInflater,
        container: ViewGroup,
    ): FragmentLogcatBinding {
        return FragmentLogcatBinding.inflate(inflater, container, false)
    }

    override fun initTitle(): TitleBar {
        val titleBar = super.initTitle()!!.setImmersive(false)
        titleBar!!.setTitle(R.string.menu_logcat)
        return titleBar
    }

    override fun initViews() {
        binding!!.composeLogcat.setContent {
            LogcatContent()
        }
    }

    @OptIn(ExperimentalCupertinoApi::class)
    @Composable
    private fun LogcatContent() {
        val logTextState = remember { mutableStateOf("") }
        val scrollState = rememberScrollState()
        val context = LocalContext.current

        // 复制日志
        fun copyLog() {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText("logcat", logTextState.value))
            XToastUtils.success(R.string.copySuccess)
        }

        // 清除日志
        fun clearLog() {
            logTextState.value = ""
            XToastUtils.info("已清除")
        }

        // 启动日志读取
        LaunchedEffect(Unit) {
            val lst: HashSet<String> = LinkedHashSet()
            lst.add("logcat")
            lst.add("-d")
            lst.add("-v")
            lst.add("time")
            lst.add("-s")
            lst.add("GoLog,cn.ppps.forwarder.ForegroundService,cn.ppps.forwarder.server.ServerService")

            val disposable = Observable.create { emitter: ObservableEmitter<String?> ->
                val process = Runtime.getRuntime().exec(lst.toTypedArray())
                val `in` = InputStreamReader(process.inputStream)
                val bufferedReader = BufferedReader(`in`)
                var line: String?
                while (bufferedReader.readLine().also { line = it } != null) {
                    emitter.onNext(line!!)
                }
                `in`.close()
                bufferedReader.close()
                emitter.onComplete()
            }.subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(object : io.reactivex.Observer<String?> {
                    override fun onSubscribe(d: Disposable) {}
                    override fun onNext(s: String) {
                        logTextState.value += s + "\r\n"
                    }
                    override fun onError(e: Throwable) {
                        e.printStackTrace()
                        Log.e("LogcatFragment", "readLog error: ${e.message}")
                    }
                    override fun onComplete() {}
                })
        }

        CupertinoTheme {
            CupertinoSurface(modifier = Modifier.fillMaxSize(), color = Color.Black) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // 顶部按钮行
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween,
                    ) {
                        CupertinoButton(
                            onClick = ::copyLog,
                            size = CupertinoButtonSize.Small,
                            colors = CupertinoButtonDefaults.tintedButtonColors(),
                        ) {
                            CupertinoText(text = "复制")
                        }
                        CupertinoButton(
                            onClick = ::clearLog,
                            size = CupertinoButtonSize.Small,
                            colors = CupertinoButtonDefaults.filledButtonColors(),
                        ) {
                            CupertinoText(text = "清除")
                        }
                    }

                    // 日志文本
                    Text(
                        text = logTextState.value,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(8.dp)
                            .background(Color.Black)
                            .verticalScroll(scrollState),
                    )
                }
            }
        }
    }
}
