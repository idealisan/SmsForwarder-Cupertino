package cn.ppps.forwarder.fragment

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cn.ppps.forwarder.R
import cn.ppps.forwarder.core.BaseFragment
import cn.ppps.forwarder.databinding.FragmentServiceProtocolBinding
import com.xuexiang.xaop.annotation.MemoryCache
import com.xuexiang.xpage.annotation.Page
import com.xuexiang.xrouter.annotation.AutoWired
import com.xuexiang.xrouter.launcher.XRouter
import com.xuexiang.xui.widget.actionbar.TitleBar
import com.xuexiang.xutil.resource.ResourceUtils
import io.github.robinpcrd.cupertino.ExperimentalCupertinoApi
import io.github.robinpcrd.cupertino.theme.CupertinoTheme
import io.github.robinpcrd.cupertino.CupertinoSurface

@Suppress("REDUNDANT_MODIFIER_IN_GETTER")
@Page
class ServiceProtocolFragment : BaseFragment<FragmentServiceProtocolBinding?>() {
    @JvmField
    @AutoWired(name = "key_protocol_title")
    var title: String? = null

    @JvmField
    @AutoWired(name = "key_is_immersive")
    var isImmersive = false

    override fun initArgs() {
        XRouter.getInstance().inject(this)
    }

    override fun viewBindingInflate(
        inflater: LayoutInflater,
        container: ViewGroup,
    ): FragmentServiceProtocolBinding {
        return FragmentServiceProtocolBinding.inflate(inflater, container, false)
    }

    override fun initTitle(): TitleBar? {
        return super.initTitle()!!.setTitle(title).setImmersive(isImmersive)
    }

    override fun initViews() {
        val protocolText = if (title == getString(R.string.title_user_protocol)) {
            accountProtocol
        } else {
            privacyProtocol
        }
        binding!!.composeProtocol.setContent {
            ProtocolContent(protocolText)
        }
    }

    @OptIn(ExperimentalCupertinoApi::class)
    @Composable
    private fun ProtocolContent(text: String) {
        val scrollState = rememberScrollState()

        CupertinoTheme {
            CupertinoSurface(modifier = Modifier.fillMaxSize()) {
                Text(
                    text = text,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                        .verticalScroll(scrollState),
                )
            }
        }
    }

    @get:MemoryCache("account_protocol")
    private val accountProtocol: String
        private get() = ResourceUtils.readStringFromAssert("protocol/account_protocol.txt")

    @get:MemoryCache("privacy_protocol")
    private val privacyProtocol: String
        private get() = ResourceUtils.readStringFromAssert("protocol/privacy_protocol.txt")

    companion object {
        const val KEY_PROTOCOL_TITLE = "key_protocol_title"
        const val KEY_IS_IMMERSIVE = "key_is_immersive"
    }
}
