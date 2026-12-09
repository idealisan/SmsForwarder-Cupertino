package cn.ppps.forwarder.fragment

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import cn.ppps.forwarder.App
import cn.ppps.forwarder.BuildConfig
import cn.ppps.forwarder.R
import cn.ppps.forwarder.core.BaseFragment
import cn.ppps.forwarder.core.webview.AgentWebActivity
import cn.ppps.forwarder.databinding.FragmentAboutBinding
import cn.ppps.forwarder.utils.AppUtils
import cn.ppps.forwarder.utils.CacheUtils
import cn.ppps.forwarder.utils.CommonUtils.Companion.gotoProtocol
import cn.ppps.forwarder.utils.CommonUtils.Companion.previewMarkdown
import cn.ppps.forwarder.utils.CommonUtils.Companion.previewPicture
import cn.ppps.forwarder.utils.CommonUtils.Companion.restartApplication
import cn.ppps.forwarder.utils.HistoryUtils
import cn.ppps.forwarder.utils.HttpServerUtils
import cn.ppps.forwarder.utils.Log
import cn.ppps.forwarder.utils.SettingUtils
import cn.ppps.forwarder.utils.XToastUtils
import cn.ppps.forwarder.utils.sdkinit.XUpdateInit
import com.xuexiang.xaop.annotation.SingleClick
import com.xuexiang.xpage.annotation.Page
import com.xuexiang.xui.widget.actionbar.TitleBar
import frpclib.Frpclib
import io.github.robinpcrd.cupertino.CupertinoAlertDialog
import io.github.robinpcrd.cupertino.CupertinoButton
import io.github.robinpcrd.cupertino.CupertinoButtonSize
import io.github.robinpcrd.cupertino.CupertinoSurface
import io.github.robinpcrd.cupertino.CupertinoSwitch
import io.github.robinpcrd.cupertino.CupertinoText
import io.github.robinpcrd.cupertino.ExperimentalCupertinoApi
import io.github.robinpcrd.cupertino.default
import io.github.robinpcrd.cupertino.section.CupertinoSection
import io.github.robinpcrd.cupertino.section.SectionItem
import io.github.robinpcrd.cupertino.section.SectionLink
import io.github.robinpcrd.cupertino.theme.CupertinoTheme
import kotlinx.coroutines.delay
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Page(name = "关于软件")
class AboutFragment : BaseFragment<FragmentAboutBinding?>() {

    private var cacheSize by mutableStateOf("")
    private var frpcVersion by mutableStateOf<String?>(null)
    private var autoCheckUpdate by mutableStateOf(false)
    private var joinPreviewProgram by mutableStateOf(false)
    private var showFrpcDeletedDialog by mutableStateOf(false)

    override fun viewBindingInflate(
        inflater: LayoutInflater,
        container: ViewGroup,
    ): FragmentAboutBinding {
        return FragmentAboutBinding.inflate(inflater, container, false)
    }

    override fun initTitle(): TitleBar? {
        val titleBar = super.initTitle()!!.setImmersive(false)
        titleBar.setTitle(R.string.menu_about)
        return titleBar
    }

    /**
     * 初始化控件
     */
    override fun initViews() {
        cacheSize = CacheUtils.getTotalCacheSize(requireContext())
        frpcVersion = if (App.FrpclibInited) Frpclib.getVersion() else null
        autoCheckUpdate = SettingUtils.autoCheckUpdate
        joinPreviewProgram = SettingUtils.joinPreviewProgram

        binding!!.composeAbout.setViewCompositionStrategy(
            ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed
        )
        binding!!.composeAbout.setContent {
            AboutContent()
        }
    }

    @OptIn(ExperimentalCupertinoApi::class)
    @Composable
    private fun AboutContent() {
        val currentView = LocalView.current
        val currentYear = remember {
            SimpleDateFormat("yyyy", Locale.CHINA).format(Date())
        }

        CupertinoTheme {
            CupertinoSurface(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_splash_app_logo),
                        contentDescription = stringResource(R.string.logo),
                        modifier = Modifier
                            .padding(top = 10.dp)
                            .width(240.dp)
                            .height(120.dp),
                        contentScale = ContentScale.Fit
                    )

                    CupertinoText(
                        text = stringResource(R.string.notification_content),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        color = CupertinoTheme.colorScheme.secondaryLabel,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )

                    CupertinoSection(modifier = Modifier.padding(top = 10.dp)) {
                        SectionItem(
                            modifier = Modifier.clickable {
                                showJoinPreviewProgramTips(currentView)
                            },
                            title = {
                                CupertinoText(stringResource(R.string.join_preview_program))
                            },
                            trailingContent = {
                                CupertinoSwitch(
                                    checked = joinPreviewProgram,
                                    onCheckedChange = ::onJoinPreviewProgramChanged
                                )
                            }
                        )

                        SectionItem(
                            modifier = Modifier.clickable {
                                showVersionDetails(currentView)
                            },
                            title = {
                                Column {
                                    CupertinoText(
                                        stringResource(
                                            R.string.about_app_version,
                                            AppUtils.getAppVersionName()
                                        )
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        CupertinoSwitch(
                                            checked = autoCheckUpdate,
                                            onCheckedChange = ::onAutoCheckUpdateChanged
                                        )
                                        CupertinoText(
                                            text = stringResource(R.string.auto_check),
                                            style = CupertinoTheme.typography.footnote
                                        )
                                        CooldownButton(
                                            text = stringResource(R.string.check_update),
                                            cooldownMillis = 3000,
                                            onClick = ::checkUpdate
                                        )
                                    }
                                }
                            }
                        )

                        SectionItem(
                            title = {
                                CupertinoText(
                                    stringResource(R.string.about_cache_size, cacheSize)
                                )
                            },
                            trailingContent = {
                                CooldownButton(
                                    text = stringResource(R.string.clear_cache),
                                    cooldownMillis = 1000,
                                    onClick = ::clearCache
                                )
                            }
                        )

                        frpcVersion?.let { version ->
                            SectionItem(
                                title = {
                                    CupertinoText(
                                        stringResource(R.string.about_frpc_version, version)
                                    )
                                },
                                trailingContent = {
                                    CooldownButton(
                                        text = stringResource(R.string.delete_frpc),
                                        cooldownMillis = 1000,
                                        onClick = ::deleteFrpcLibrary
                                    )
                                }
                            )
                        }
                    }

                    CupertinoSection {
                        SectionLink(
                            onClick = { showWechatMiniProgram(currentView) },
                            title = {
                                CupertinoText(stringResource(R.string.about_item_wechat_miniprogram))
                            }
                        )

                        SectionItem(
                            title = {
                                CupertinoText(stringResource(R.string.about_item_open_source))
                            },
                            trailingContent = {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    CooldownButton(
                                        text = stringResource(R.string.about_item_github),
                                        cooldownMillis = 500,
                                        onClick = ::openGithub
                                    )
                                    CooldownButton(
                                        text = stringResource(R.string.about_item_gitee),
                                        cooldownMillis = 500,
                                        onClick = ::openGitee
                                    )
                                }
                            }
                        )

                        SectionLink(
                            onClick = { showDonation(currentView) },
                            title = {
                                CupertinoText(stringResource(R.string.about_item_donation_link))
                            }
                        )
                    }

                    CupertinoSection {
                        SectionLink(
                            onClick = { showUserProtocol(currentView) },
                            title = {
                                CupertinoText(stringResource(R.string.title_user_protocol))
                            }
                        )
                        SectionLink(
                            onClick = { showPrivacyProtocol(currentView) },
                            title = {
                                CupertinoText(stringResource(R.string.title_privacy_protocol))
                            }
                        )
                    }

                    CupertinoText(
                        text = stringResource(R.string.about_copyright, currentYear),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 15.dp, bottom = 5.dp),
                        color = CupertinoTheme.colorScheme.secondaryLabel,
                        style = CupertinoTheme.typography.footnote,
                        textAlign = TextAlign.Center
                    )
                }
            }

            if (showFrpcDeletedDialog) {
                CupertinoAlertDialog(
                    onDismissRequest = {},
                    title = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Image(
                                painter = painterResource(R.drawable.ic_menu_frpc),
                                contentDescription = null,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            CupertinoText(stringResource(R.string.menu_frpc))
                        }
                    },
                    message = {
                        CupertinoText(stringResource(R.string.about_frpc_deleted))
                    },
                    properties = DialogProperties(
                        dismissOnBackPress = false,
                        dismissOnClickOutside = false
                    ),
                    buttons = {
                        default(onClick = ::confirmFrpcDeleted) {
                            CupertinoText(stringResource(R.string.confirm))
                        }
                    }
                )
            }
        }
    }

    @OptIn(ExperimentalCupertinoApi::class)
    @Composable
    private fun CooldownButton(
        text: String,
        cooldownMillis: Long,
        onClick: () -> Unit,
    ) {
        var enabled by remember { mutableStateOf(true) }

        LaunchedEffect(enabled) {
            if (!enabled) {
                delay(cooldownMillis)
                enabled = true
            }
        }

        CupertinoButton(
            onClick = {
                if (enabled) {
                    enabled = false
                    onClick()
                }
            },
            enabled = enabled,
            size = CupertinoButtonSize.Small,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
        ) {
            CupertinoText(text)
        }
    }

    private fun onAutoCheckUpdateChanged(isChecked: Boolean) {
        autoCheckUpdate = isChecked
        SettingUtils.autoCheckUpdate = isChecked
    }

    private fun onJoinPreviewProgramChanged(isChecked: Boolean) {
        joinPreviewProgram = isChecked
        SettingUtils.joinPreviewProgram = isChecked
        if (isChecked) {
            XToastUtils.success(getString(R.string.join_preview_program_tips))
        }
    }

    @SingleClick
    private fun showJoinPreviewProgramTips(view: View) {
        XToastUtils.info(getString(R.string.join_preview_program_tips))
    }

    @SingleClick
    private fun showVersionDetails(view: View) {
        XToastUtils.info(
            String.format(
                getString(R.string.about_app_version_tips),
                AppUtils.getAppVersionName(),
                AppUtils.getAppVersionCode(),
                BuildConfig.BUILD_TIME,
                BuildConfig.GIT_COMMIT_ID
            )
        )
    }

    private fun checkUpdate() {
        XUpdateInit.checkUpdate(requireContext(), true, SettingUtils.joinPreviewProgram)
    }

    private fun clearCache() {
        HistoryUtils.clearPreference()
        CacheUtils.clearAllCache(requireContext())
        XToastUtils.success(R.string.about_cache_purged)
        cacheSize = CacheUtils.getTotalCacheSize(requireContext())
    }

    private fun deleteFrpcLibrary() {
        try {
            val soFile = File(requireContext().filesDir.absolutePath + "/libs/libgojni.so")
            if (soFile.exists()) soFile.delete()
            showFrpcDeletedDialog = true
        } catch (e: Exception) {
            e.printStackTrace()
            Log.e("AboutFragment", "btnFrpc.setOnClickListener error: ${e.message}")
            XToastUtils.error(e.message.toString())
        }
    }

    private fun confirmFrpcDeleted() {
        showFrpcDeletedDialog = false
        restartApplication()
    }

    private fun openGithub() {
        AgentWebActivity.goWeb(context, getString(R.string.url_project_github))
    }

    private fun openGitee() {
        AgentWebActivity.goWeb(context, getString(R.string.url_project_gitee))
    }

    @SingleClick
    private fun showDonation(view: View) {
        previewMarkdown(
            this,
            getString(R.string.about_item_donation_link),
            getString(R.string.url_donation_link),
            false
        )
    }

    @SingleClick
    private fun showWechatMiniProgram(view: View) {
        if (HttpServerUtils.safetyMeasures != 3) {
            XToastUtils.error(getString(R.string.about_wechat_sm4_required))
        }
        previewPicture(this, getString(R.string.url_wechat_miniprogram), null)
    }

    @SingleClick
    private fun showUserProtocol(view: View) {
        gotoProtocol(this, isPrivacy = false, isImmersive = false)
    }

    @SingleClick
    private fun showPrivacyProtocol(view: View) {
        gotoProtocol(this, isPrivacy = true, isImmersive = false)
    }
}
