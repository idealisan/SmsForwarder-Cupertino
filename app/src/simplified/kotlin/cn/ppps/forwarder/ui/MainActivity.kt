package cn.ppps.forwarder.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import cn.ppps.forwarder.R
import cn.ppps.forwarder.core.Prefs
import cn.ppps.forwarder.data.AppDatabase
import cn.ppps.forwarder.data.Channel
import cn.ppps.forwarder.data.ChannelType
import cn.ppps.forwarder.data.MatchField
import cn.ppps.forwarder.data.MatchMode
import cn.ppps.forwarder.data.Rule
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.switchmaterial.SwitchMaterial
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {
    private val db by lazy { AppDatabase.get(this) }

    private lateinit var canvas: NodeCanvasView
    private lateinit var canvasContainer: View
    private lateinit var sectionContainer: View
    private lateinit var gestureHint: TextView
    private lateinit var toolbar: MaterialToolbar

    private var channels: List<Channel> = emptyList()
    private var rules: List<Rule> = emptyList()
    private var sectionVisible = false
    private var masterSwitch: SwitchMaterial? = null
    private var pendingSourceId: String? = null

    private val channelEditorLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val sourceId = pendingSourceId
        pendingSourceId = null
        if (result.resultCode != RESULT_OK || sourceId == null) return@registerForActivityResult
        val channelId = result.data?.getLongExtra(ChannelEditActivity.EXTRA_RESULT_ID, 0L) ?: 0L
        if (channelId <= 0L) return@registerForActivityResult
        lifecycleScope.launch {
            val channel = withContext(Dispatchers.IO) { db.channelDao().get(channelId) }
            if (channel != null && Ui.isChannelConfigured(channel)) {
                createConnection(sourceId, channelId)
            } else {
                toast(R.string.connection_config_incomplete)
            }
        }
    }

    private val backCallback = object : OnBackPressedCallback(true) {
        override fun handleOnBackPressed() {
            if (sectionVisible) {
                showCanvas()
            } else {
                isEnabled = false
                onBackPressedDispatcher.onBackPressed()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        pendingSourceId = savedInstanceState?.getString(STATE_PENDING_SOURCE)

        toolbar = findViewById(R.id.toolbar)
        canvas = findViewById(R.id.node_canvas)
        canvasContainer = findViewById(R.id.canvas_container)
        sectionContainer = findViewById(R.id.section_container)
        gestureHint = findViewById(R.id.gesture_hint)
        setSupportActionBar(toolbar)
        toolbar.setNavigationOnClickListener { showCanvas() }
        onBackPressedDispatcher.addCallback(this, backCallback)

        canvas.listener = object : NodeCanvasView.Listener {
            override fun onConnect(sourceId: String, channelId: Long) {
                connectToExistingTarget(sourceId, channelId)
            }

            override fun onConnectToNewTarget(sourceId: String) {
                showTargetTypePicker(sourceId)
            }

            override fun onTargetClick(channelId: Long) {
                openChannelEditor(channelId = channelId, sourceId = null)
            }

            override fun onAddTarget() {
                showTargetTypePicker(sourceId = null)
            }

            override fun onConnectionClick(ruleId: Long) {
                showConnectionOptions(ruleId)
            }

            override fun onSourceClick(sourceId: String) {
                if (sourceId == SOURCE_SMS) {
                    setForwardingEnabled(!Prefs.isEnabled(this@MainActivity))
                }
            }
        }

        observeData()
        showCanvas()

        val missing = PermissionHelper.requiredPermissions().any {
            ActivityCompat.checkSelfPermission(this, it) != android.content.pm.PackageManager.PERMISSION_GRANTED
        }
        if (missing) {
            ActivityCompat.requestPermissions(this, PermissionHelper.requiredPermissions(), 10)
        }
    }

    override fun onCreateOptionsMenu(menu: android.view.Menu): Boolean {
        menuInflater.inflate(R.menu.main_actions, menu)
        masterSwitch = menu.findItem(R.id.action_master_switch)?.actionView as? SwitchMaterial
        syncMasterSwitch()
        return true
    }

    override fun onPrepareOptionsMenu(menu: android.view.Menu): Boolean {
        menu.findItem(R.id.action_master_switch)?.isVisible = !sectionVisible
        return super.onPrepareOptionsMenu(menu)
    }

    override fun onOptionsItemSelected(item: android.view.MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_logs -> {
                showSection(Section.LOGS)
                true
            }
            R.id.action_settings -> {
                showSection(Section.SETTINGS)
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    override fun onResume() {
        super.onResume()
        syncMasterSwitch()
        renderCanvas()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(STATE_PENDING_SOURCE, pendingSourceId)
    }

    private fun observeData() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                combine(db.channelDao().flowAll(), db.ruleDao().flowAll()) { channelList, ruleList ->
                    channelList to ruleList
                }.collect { (channelList, ruleList) ->
                    channels = channelList
                    rules = ruleList
                    renderCanvas()
                }
            }
        }
    }

    private fun renderCanvas() {
        if (!::canvas.isInitialized) return
        val forwardingEnabled = Prefs.isEnabled(this)
        val source = SourceNode(
            id = SOURCE_SMS,
            title = getString(R.string.source_sms),
            subtitle = getString(
                if (forwardingEnabled) R.string.source_sms_active else R.string.source_sms_paused
            ),
            iconRes = R.drawable.ic_sms,
            enabled = forwardingEnabled
        )
        val targetNodes = channels.map { channel ->
            val configured = Ui.isChannelConfigured(channel)
            TargetNode(
                channelId = channel.id,
                title = channel.name.ifBlank { Ui.channelTypeName(this, channel.type) },
                subtitle = when {
                    !configured -> getString(R.string.target_unconfigured)
                    !channel.enabled -> getString(R.string.target_disabled)
                    else -> Ui.channelTypeName(this, channel.type)
                },
                iconRes = Ui.channelIcon(channel.type),
                configured = configured,
                enabled = channel.enabled
            )
        }
        val channelMap = channels.associateBy { it.id }
        val nodeConnections = rules.mapNotNull { rule ->
            val channel = channelMap[rule.channelId] ?: return@mapNotNull null
            NodeConnection(
                ruleId = rule.id,
                sourceId = SOURCE_SMS,
                channelId = rule.channelId,
                enabled = forwardingEnabled && rule.enabled && channel.enabled
            )
        }
        canvas.setData(listOf(source), targetNodes, nodeConnections)
        gestureHint.setText(
            if (channels.isEmpty()) R.string.gesture_hint_empty else R.string.gesture_hint
        )
    }

    private fun connectToExistingTarget(sourceId: String, channelId: Long) {
        if (sourceId != SOURCE_SMS) return
        if (rules.any { it.channelId == channelId }) {
            toast(R.string.connection_exists)
            return
        }
        val channel = channels.firstOrNull { it.id == channelId } ?: return
        if (Ui.isChannelConfigured(channel)) {
            createConnection(sourceId, channelId)
        } else {
            openChannelEditor(channelId = channelId, sourceId = sourceId)
        }
    }

    private fun createConnection(sourceId: String, channelId: Long) {
        if (sourceId != SOURCE_SMS) return
        if (rules.any { it.channelId == channelId }) {
            toast(R.string.connection_exists)
            return
        }
        lifecycleScope.launch {
            val channel = withContext(Dispatchers.IO) { db.channelDao().get(channelId) } ?: return@launch
            val alreadyConnected = withContext(Dispatchers.IO) {
                db.ruleDao().all().any { it.channelId == channelId }
            }
            if (alreadyConnected) {
                toast(R.string.connection_exists)
                return@launch
            }
            val channelName = channel.name.ifBlank { Ui.channelTypeName(this@MainActivity, channel.type) }
            val rule = Rule(
                name = getString(R.string.default_connection_name, channelName),
                matchField = MatchField.ALL,
                matchMode = MatchMode.CONTAINS,
                channelId = channelId
            )
            withContext(Dispatchers.IO) { db.ruleDao().insert(rule) }
            toast(R.string.connection_created)
        }
    }

    private fun showTargetTypePicker(sourceId: String?) {
        val types = arrayOf(
            ChannelType.SMS,
            ChannelType.WEBHOOK,
            ChannelType.BARK,
            ChannelType.EMAIL
        )
        val labels = arrayOf(
            getString(R.string.channel_type_sms),
            getString(R.string.channel_type_webhook),
            getString(R.string.channel_type_bark),
            getString(R.string.channel_type_email)
        )
        AlertDialog.Builder(this)
            .setTitle(R.string.choose_target_type)
            .setItems(labels) { _, which ->
                openChannelEditor(channelId = 0L, type = types[which], sourceId = sourceId)
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun openChannelEditor(channelId: Long, type: String? = null, sourceId: String?) {
        pendingSourceId = sourceId
        val intent = Intent(this, ChannelEditActivity::class.java)
            .putExtra(ChannelEditActivity.EXTRA_ID, channelId)
        if (type != null) intent.putExtra(ChannelEditActivity.EXTRA_TYPE, type)
        channelEditorLauncher.launch(intent)
    }

    private fun showConnectionOptions(ruleId: Long) {
        val rule = rules.firstOrNull { it.id == ruleId } ?: return
        val channel = channels.firstOrNull { it.id == rule.channelId }
        val channelName = channel?.name?.ifBlank { Ui.channelTypeName(this, channel.type) }
            ?: getString(R.string.channel_deleted)
        val toggleLabel = if (rule.enabled) {
            R.string.connection_action_pause
        } else {
            R.string.connection_action_resume
        }
        val actions = arrayOf(
            getString(R.string.connection_action_edit_summary, Ui.ruleSummary(this, rule)),
            getString(toggleLabel),
            getString(R.string.connection_action_delete)
        )
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.connection_options_title, channelName))
            .setItems(actions) { _, which ->
                when (which) {
                    0 -> startActivity(
                        Intent(this, RuleEditActivity::class.java)
                            .putExtra(RuleEditActivity.EXTRA_ID, rule.id)
                    )
                    1 -> lifecycleScope.launch(Dispatchers.IO) {
                        db.ruleDao().update(rule.copy(enabled = !rule.enabled))
                    }
                    2 -> confirmDeleteConnection(rule)
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun confirmDeleteConnection(rule: Rule) {
        AlertDialog.Builder(this)
            .setMessage(R.string.confirm_delete_connection)
            .setPositiveButton(R.string.delete) { _, _ ->
                lifecycleScope.launch(Dispatchers.IO) {
                    db.ruleDao().delete(rule.id)
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun setForwardingEnabled(enabled: Boolean) {
        Prefs.setEnabled(this, enabled)
        syncMasterSwitch()
        renderCanvas()
        toast(if (enabled) R.string.forwarding_enabled else R.string.forwarding_disabled)
    }

    private fun syncMasterSwitch() {
        val switch = masterSwitch ?: return
        switch.setOnCheckedChangeListener(null)
        switch.isChecked = Prefs.isEnabled(this)
        switch.setOnCheckedChangeListener { _, checked ->
            if (checked != Prefs.isEnabled(this)) setForwardingEnabled(checked)
        }
    }

    private fun showCanvas() {
        sectionVisible = false
        canvasContainer.visibility = View.VISIBLE
        gestureHint.visibility = View.VISIBLE
        sectionContainer.visibility = View.GONE
        toolbar.navigationIcon = null
        toolbar.setTitle(R.string.app_name)
        invalidateOptionsMenu()
        renderCanvas()
    }

    private fun showSection(section: Section) {
        sectionVisible = true
        canvasContainer.visibility = View.GONE
        gestureHint.visibility = View.GONE
        sectionContainer.visibility = View.VISIBLE
        toolbar.navigationIcon = ContextCompat.getDrawable(this, R.drawable.ic_arrow_back)
        val (fragment, title, tag) = when (section) {
            Section.LOGS -> Triple(LogsFragment(), R.string.tab_logs, TAG_LOGS)
            Section.SETTINGS -> Triple(SettingsFragment(), R.string.tab_settings, TAG_SETTINGS)
        }
        toolbar.setTitle(title)
        val current = supportFragmentManager.findFragmentById(R.id.section_container)
        if (current?.tag != tag) {
            supportFragmentManager.beginTransaction()
                .replace(R.id.section_container, fragment, tag)
                .commit()
        }
        invalidateOptionsMenu()
    }

    private fun toast(resId: Int) {
        Toast.makeText(this, resId, Toast.LENGTH_SHORT).show()
    }

    private enum class Section {
        LOGS,
        SETTINGS
    }

    companion object {
        private const val SOURCE_SMS = "sms"
        private const val STATE_PENDING_SOURCE = "pending_source"
        private const val TAG_LOGS = "logs"
        private const val TAG_SETTINGS = "settings"
    }
}