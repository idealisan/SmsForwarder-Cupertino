package cn.ppps.forwarder.fragment

import android.content.ClipData
import android.content.ClipboardManager
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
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
import cn.ppps.forwarder.databinding.FragmentAppListBinding
import cn.ppps.forwarder.utils.AppUtils
import cn.ppps.forwarder.utils.EVENT_LOAD_APP_LIST
import cn.ppps.forwarder.utils.Log
import cn.ppps.forwarder.utils.XToastUtils
import cn.ppps.forwarder.workers.LoadAppListWorker
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.hjq.permissions.OnPermissionCallback
import com.hjq.permissions.XXPermissions
import com.hjq.permissions.permission.PermissionLists
import com.hjq.permissions.permission.base.IPermission
import com.jeremyliao.liveeventbus.LiveEventBus
import com.xuexiang.xpage.annotation.Page
import com.xuexiang.xpage.core.PageOption
import com.xuexiang.xui.widget.actionbar.TitleBar
import io.github.robinpcrd.cupertino.CupertinoButton
import io.github.robinpcrd.cupertino.CupertinoButtonSize
import io.github.robinpcrd.cupertino.CupertinoSurface
import io.github.robinpcrd.cupertino.CupertinoText
import io.github.robinpcrd.cupertino.ExperimentalCupertinoApi
import io.github.robinpcrd.cupertino.theme.CupertinoTheme

@Page(name = "应用列表")
class AppListFragment : BaseFragment<FragmentAppListBinding?>() {

    private val TAG: String = AppListFragment::class.java.simpleName
    private var currentType: String = "user"
    private var appList by mutableStateOf(emptyList<String>())

    override fun viewBindingInflate(
        inflater: LayoutInflater,
        container: ViewGroup,
    ): FragmentAppListBinding {
        return FragmentAppListBinding.inflate(inflater, container, false)
    }

    override fun initTitle(): TitleBar? {
        val titleBar = super.initTitle()!!.setImmersive(false)
        titleBar.setTitle(R.string.menu_apps)
        titleBar.addAction(object : com.xuexiang.xui.widget.actionbar.TitleBar.ImageAction(R.drawable.ic_refresh) {
            override fun performAction(view: View) {
                refreshApps(true)
            }
        })
        return titleBar
    }

    override fun initViews() {
        binding!!.composeAppList.setContent {
            AppListContent(
                appList = appList,
                currentType = currentType,
                onRefresh = ::refreshApps,
                onTypeChanged = { type ->
                    currentType = type
                    appList = (if (type == "system") App.SystemAppList else App.UserAppList).map { it.packageName }
                },
                onCopyPackage = { pkg ->
                    val cm = requireContext().getSystemService(AppCompatActivity.CLIPBOARD_SERVICE) as ClipboardManager
                    val mClipData = ClipData.newPlainText("pkgName", pkg)
                    cm.setPrimaryClip(mClipData)
                    XToastUtils.toast(getString(R.string.package_name_copied) + pkg, 2000)
                },
            )
        }
    }

    @OptIn(ExperimentalCupertinoApi::class)
    @Composable
    private fun AppListContent(
        appList: List<String>,
        currentType: String,
        onRefresh: (Boolean) -> Unit,
        onTypeChanged: (String) -> Unit,
        onCopyPackage: (String) -> Unit,
    ) {
        val tabTitles = listOf("用户应用", "系统应用")
        val selectedIndex by remember { mutableStateOf(if (currentType == "user") 0 else 1) }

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
                                val isSelected = selectedIndex == index
                                CupertinoButton(
                                    onClick = {
                                        val type = if (index == 0) "user" else "system"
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

                    // 应用列表
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        items(
                            items = appList,
                            key = { it },
                        ) { pkg ->
                            AppItem(
                                packageName = pkg,
                                onCopy = { onCopyPackage(pkg) },
                            )
                        }
                    }

                    // 空状态
                    if (appList.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 40.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            CupertinoText(
                                text = "暂无应用",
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
    private fun AppItem(
        packageName: String,
        onCopy: () -> Unit,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .background(
                    color = CupertinoTheme.colorScheme.secondarySystemBackground,
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                )
                .clickable { onCopy() },
        ) {
            CupertinoText(
                text = packageName,
                style = CupertinoTheme.typography.body,
                maxLines = 1,
            )
            Spacer(modifier = Modifier.width(8.dp))
            CupertinoButton(
                onClick = { onCopy() },
                size = CupertinoButtonSize.Small,
                colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors(),
            ) {
                CupertinoText(text = "复制")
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

    private fun refreshApps(force: Boolean) {
        if (force || (currentType == "user" && App.UserAppList.isEmpty()) || (currentType == "system" && App.SystemAppList.isEmpty())) {
            XXPermissions.with(this)
                .permission(PermissionLists.getGetInstalledAppsPermission())
                .request(object : OnPermissionCallback {
                    override fun onResult(grantedList: MutableList<IPermission>, deniedList: MutableList<IPermission>) {
                        if (deniedList.isEmpty()) {
                            XToastUtils.info(getString(R.string.loading_app_list))
                            val request = OneTimeWorkRequestBuilder<LoadAppListWorker>().build()
                            WorkManager.getInstance(requireContext()).enqueue(request)
                        } else {
                            XToastUtils.error(R.string.tips_get_installed_apps)
                        }
                    }
                })
        }
        appList = (if (currentType == "system") App.SystemAppList else App.UserAppList).map { it.packageName }
    }
}
