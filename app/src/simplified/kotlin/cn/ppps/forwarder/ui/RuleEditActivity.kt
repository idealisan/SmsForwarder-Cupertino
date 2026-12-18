package cn.ppps.forwarder.ui

import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import cn.ppps.forwarder.R
import cn.ppps.forwarder.data.AppDatabase
import cn.ppps.forwarder.data.Channel
import cn.ppps.forwarder.data.MatchField
import cn.ppps.forwarder.data.MatchMode
import cn.ppps.forwarder.data.Rule
import com.google.android.material.switchmaterial.SwitchMaterial
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class RuleEditActivity : AppCompatActivity() {
    private val db by lazy { AppDatabase.get(this) }
    private var ruleId: Long = 0
    private var channels: List<Channel> = emptyList()
    private var ruleLoaded = false

    private lateinit var nameEdit: TextInputEditText
    private lateinit var fieldSpinner: Spinner
    private lateinit var modeSpinner: Spinner
    private lateinit var patternEdit: TextInputEditText
    private lateinit var channelSpinner: Spinner
    private lateinit var templateEdit: TextInputEditText
    private lateinit var enabledSwitch: SwitchMaterial
    private lateinit var noChannelText: TextView
    private lateinit var createChannelButton: Button
    private lateinit var saveButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_rule_edit)
        ruleId = intent.getLongExtra(EXTRA_ID, 0)

        nameEdit = findViewById(R.id.edit_name)
        fieldSpinner = findViewById(R.id.spinner_field)
        modeSpinner = findViewById(R.id.spinner_mode)
        patternEdit = findViewById(R.id.edit_pattern)
        channelSpinner = findViewById(R.id.spinner_channel)
        templateEdit = findViewById(R.id.edit_template)
        enabledSwitch = findViewById(R.id.switch_enabled)
        noChannelText = findViewById(R.id.text_no_channel)
        createChannelButton = findViewById(R.id.btn_create_channel)
        saveButton = findViewById(R.id.btn_save)
        val deleteButton = findViewById<Button>(R.id.btn_delete)

        fieldSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                updateMatchEnabled()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }
        createChannelButton.setOnClickListener {
            startActivity(android.content.Intent(this, ChannelEditActivity::class.java))
        }
        saveButton.setOnClickListener { save() }
        deleteButton.setOnClickListener { confirmDelete() }
        deleteButton.visibility = if (ruleId > 0) View.VISIBLE else View.GONE

        if (ruleId > 0) loadRule()
    }

    override fun onResume() {
        super.onResume()
        loadChannels()
    }

    private fun loadChannels() {
        lifecycleScope.launch {
            channels = withContext(Dispatchers.IO) { db.channelDao().all() }
            val names = channels.map { it.name.ifBlank { getString(R.string.unnamed_channel) } }
            val adapter = ArrayAdapter(this@RuleEditActivity, android.R.layout.simple_spinner_item, names)
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            val previousId = (channelSpinner.selectedItemPosition.takeIf { it >= 0 } ?: 0)
                .let { channels.getOrNull(it)?.id }
            channelSpinner.adapter = adapter
            val empty = channels.isEmpty()
            noChannelText.visibility = if (empty) View.VISIBLE else View.GONE
            createChannelButton.visibility = if (empty) View.VISIBLE else View.GONE
            saveButton.isEnabled = !empty
            val selectedIndex = channels.indexOfFirst { it.id == previousId }.takeIf { it >= 0 } ?: 0
            if (channels.isNotEmpty()) channelSpinner.setSelection(selectedIndex)
            if (ruleLoaded) selectRuleChannel()
        }
    }

    private fun loadRule() {
        lifecycleScope.launch {
            val rule = withContext(Dispatchers.IO) { db.ruleDao().get(ruleId) } ?: return@launch
            nameEdit.setText(rule.name)
            fieldSpinner.setSelection(
                when (rule.matchField) {
                    MatchField.SENDER -> 1
                    MatchField.CONTENT -> 2
                    else -> 0
                }
            )
            modeSpinner.setSelection(
                when (rule.matchMode) {
                    MatchMode.EQUALS -> 1
                    MatchMode.STARTS_WITH -> 2
                    MatchMode.ENDS_WITH -> 3
                    MatchMode.REGEX -> 4
                    else -> 0
                }
            )
            patternEdit.setText(rule.pattern)
            templateEdit.setText(rule.template)
            enabledSwitch.isChecked = rule.enabled
            ruleLoaded = true
            selectRuleChannel()
            updateMatchEnabled()
        }
    }

    private fun selectRuleChannel() {
        if (channels.isEmpty()) return
        lifecycleScope.launch {
            val rule = withContext(Dispatchers.IO) { db.ruleDao().get(ruleId) } ?: return@launch
            val index = channels.indexOfFirst { it.id == rule.channelId }
            if (index >= 0) channelSpinner.setSelection(index)
        }
    }

    private fun updateMatchEnabled() {
        val all = fieldSpinner.selectedItemPosition == 0
        modeSpinner.isEnabled = !all
        patternEdit.isEnabled = !all
    }

    private fun save() {
        val channel = channels.getOrNull(channelSpinner.selectedItemPosition)
        if (channel == null) {
            Toast.makeText(this, R.string.no_channel, Toast.LENGTH_SHORT).show()
            return
        }
        val field = when (fieldSpinner.selectedItemPosition) {
            1 -> MatchField.SENDER
            2 -> MatchField.CONTENT
            else -> MatchField.ALL
        }
        val pattern = patternEdit.text?.toString().orEmpty().trim()
        if (field != MatchField.ALL && pattern.isEmpty()) {
            Toast.makeText(this, R.string.save_failed, Toast.LENGTH_SHORT).show()
            return
        }
        val rule = Rule(
            id = ruleId,
            name = nameEdit.text?.toString().orEmpty().trim().ifBlank { getString(R.string.unnamed_rule) },
            enabled = enabledSwitch.isChecked,
            matchField = field,
            matchMode = when (modeSpinner.selectedItemPosition) {
                1 -> MatchMode.EQUALS
                2 -> MatchMode.STARTS_WITH
                3 -> MatchMode.ENDS_WITH
                4 -> MatchMode.REGEX
                else -> MatchMode.CONTAINS
            },
            pattern = if (field == MatchField.ALL) "" else pattern,
            channelId = channel.id,
            template = templateEdit.text?.toString().orEmpty()
        )
        lifecycleScope.launch {
            withContext(Dispatchers.IO) {
                if (ruleId == 0L) db.ruleDao().insert(rule) else db.ruleDao().update(rule)
            }
            Toast.makeText(this@RuleEditActivity, R.string.saved, Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private fun confirmDelete() {
        AlertDialog.Builder(this)
            .setMessage(R.string.confirm_delete_rule)
            .setPositiveButton(R.string.delete) { _, _ ->
                lifecycleScope.launch {
                    withContext(Dispatchers.IO) { db.ruleDao().delete(ruleId) }
                    Toast.makeText(this@RuleEditActivity, R.string.deleted, Toast.LENGTH_SHORT).show()
                    finish()
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    companion object {
        const val EXTRA_ID = "id"
    }
}