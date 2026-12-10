package cn.ppps.forwarder.fragment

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
import cn.ppps.forwarder.databinding.FragmentClientBinding
import cn.ppps.forwarder.server.model.ConfigData
import cn.ppps.forwarder.utils.HttpServerUtils
import cn.ppps.forwarder.utils.XToastUtils
import com.xuexiang.xpage.annotation.Page
import com.xuexiang.xpage.core.PageOption
import com.xuexiang.xui.widget.actionbar.TitleBar
import io.github.robinpcrd.cupertino.CupertinoButton
import io.github.robinpcrd.cupertino.CupertinoButtonSize
import io.github.robinpcrd.cupertino.CupertinoSurface
import io.github.robinpcrd.cupertino.CupertinoText
import io.github.robinpcrd.cupertino.ExperimentalCupertinoApi
import io.github.robinpcrd.cupertino.theme.CupertinoTheme

@Page(name = "主动控制·客户端")
class ClientFragment : BaseFragment<FragmentClientBinding?>() {

    private var serverConfig: ConfigData? = null

    override fun viewBindingInflate(
        inflater: LayoutInflater,
        container: ViewGroup,
    ): FragmentClientBinding {
        return FragmentClientBinding.inflate(inflater, container, false)
    }

    override fun initTitle(): TitleBar? {
        val titleBar = super.initTitle()!!.setImmersive(false)
        titleBar.setTitle(R.string.menu_client)
        return titleBar
    }

    override fun initViews() {
        binding!!.composeClient.setContent {
            ClientContent()
        }
    }

    @OptIn(ExperimentalCupertinoApi::class)
    @Composable
    private fun ClientContent() {
        val isServerRunning by remember { mutableStateOf(false) }

        CupertinoTheme {
            CupertinoSurface(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // 服务器状态区域
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp)
                            .background(
                                color = CupertinoTheme.colorScheme.secondarySystemBackground,
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                            ),
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                        ) {
                            CupertinoText(
                                text = "服务器地址",
                                style = CupertinoTheme.typography.caption1,
                                color = CupertinoTheme.colorScheme.secondaryLabel,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            CupertinoText(
                                text = HttpServerUtils.serverAddress,
                                style = CupertinoTheme.typography.body,
                                maxLines = 1,
                            )
                        }

                        CupertinoButton(
                            onClick = {
                                XToastUtils.info("测试服务器连接")
                            },
                            size = CupertinoButtonSize.Small,
                            colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors(),
                        ) {
                            CupertinoText(text = "测试")
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // 客户端功能列表
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                    ) {
                        CupertinoText(
                            text = "客户端功能",
                            style = CupertinoTheme.typography.headline,
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            items(
                                items = listOf(
                                    "API 克隆",
                                    "短信查询",
                                    "短信发送",
                                    "通话查询",
                                    "话簿查询",
                                    "话簿添加",
                                    "远程 WOL",
                                    "位置查询",
                                    "电量查询",
                                ),
                                key = { it },
                            ) { item ->
                                ClientItem(
                                    title = item,
                                    onClick = {
                                        XToastUtils.info("进入 $item")
                                    },
                                )
                            }
                        }
                    }

                    // 空底部
                    Spacer(modifier = Modifier.height(20.dp))
                }
            }
        }
    }

    @OptIn(ExperimentalCupertinoApi::class)
    @Composable
    private fun ClientItem(
        title: String,
        onClick: () -> Unit,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .background(
                    color = CupertinoTheme.colorScheme.secondarySystemBackground,
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                )
                .clickable { onClick() },
        ) {
            CupertinoText(
                text = title,
                style = CupertinoTheme.typography.body,
            )
            Spacer(modifier = Modifier.width(8.dp))
            CupertinoButton(
                onClick = { onClick() },
                size = CupertinoButtonSize.Small,
                colors = io.github.robinpcrd.cupertino.CupertinoButtonDefaults.tintedButtonColors(),
            ) {
                CupertinoText(text = "进入")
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
