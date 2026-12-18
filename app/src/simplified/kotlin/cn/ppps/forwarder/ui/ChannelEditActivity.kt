package cn.ppps.forwarder.ui

import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.Button
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import cn.ppps.forwarder.R
import cn.ppps.forwarder.data.AppDatabase
import cn.ppps.forwarder.data.BarkConfig
import cn.ppps.forwarder.data.Channel
import cn.ppps.forwarder.data.ChannelType
import cn.ppps.forwarder.data.Configs
import cn.ppps.forwarder.data.EmailConfig
import cn.ppps.forwarder.data.SmsConfig
import cn.ppps.forwarder.data.WebhookConfig
import com.google.android.material.switchmaterial.SwitchMaterial
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ChannelEditActivity : AppCompatActivity() {
    private val db by lazy { AppDatabase.get(this) }
    private var channelId: Long = 0

    private lateinit var nameEdit: TextInputEditText
    private lateinit var typeSpinner: Spinner
    private lateinit var enabledSwitch: SwitchMaterial

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_channel_edit)
        channelId = intent.getLongExtra(EXTRA_ID, 0)

        nameEdit = findViewById(R.id.edit_name)
        typeSpinner = findViewById(R.id.spinner_type)
        enabledSwitch = findViewById(R.id.switch_enabled)
        val deleteButton = findViewById<Button>(R.id.btn_delete)

        typeSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                showGroup(position)
            }

            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }
        findViewById<Button>(R.id.btn_save).setOnClickListener { save() }
        deleteButton.setOnClickListener { confirmDelete() }
        deleteButton.visibility = if (channelId > 0) View.VISIBLE else View.GONE

        if (channelId > 0) {
            loadChannel()
        } else {
            val requestedType = intent.getStringExtra(EXTRA_TYPE)
            if (requestedType != null) {
                val typeIndex = channelTypeIndex(requestedType)
                typeSpinner.setSelection(typeIndex)
                showGroup(typeIndex)
            }
        }
    }

    private fun showGroup(position: Int) {
        findViewById<LinearLayout>(R.id.group_sms).visibility =
            if (position == 0) View.VISIBLE else View.GONE
        findViewById<LinearLayout>(R.id.group_webhook).visibility =
            if (position == 1) View.VISIBLE else View.GONE
        findViewById<LinearLayout>(R.id.group_bark).visibility =
            if (position == 2) View.VISIBLE else View.GONE
        findViewById<LinearLayout>(R.id.group_email).visibility =
            if (position == 3) View.VISIBLE else View.GONE
    }

    private fun loadChannel() {
        lifecycleScope.launch {
            val channel = withContext(Dispatchers.IO) { db.channelDao().get(channelId) } ?: return@launch
            nameEdit.setText(channel.name)
            enabledSwitch.isChecked = channel.enabled
            val typeIndex = channelTypeIndex(channel.type)
            typeSpinner.setSelection(typeIndex)
            showGroup(typeIndex)
            when (channel.type) {
                ChannelType.SMS -> {
                    val config = Configs.parse(channel.config, SmsConfig::class.java)
                    findViewById<TextInputEditText>(R.id.edit_phones).setText(config.phones)
                    findViewById<Spinner>(R.id.spinner_sim).setSelection(config.simSlot.coerceIn(0, 2))
                }

                ChannelType.WEBHOOK -> {
                    val config = Configs.parse(channel.config, WebhookConfig::class.java)
                    findViewById<TextInputEditText>(R.id.edit_url).setText(config.url)
                    findViewById<Spinner>(R.id.spinner_method).setSelection(
                        listOf("POST", "GET", "PUT", "PATCH").indexOf(config.method.uppercase()).coerceAtLeast(0)
                    )
                    findViewById<TextInputEditText>(R.id.edit_headers).setText(config.headers)
                    findViewById<TextInputEditText>(R.id.edit_body).setText(config.body)
                }

                ChannelType.BARK -> {
                    val config = Configs.parse(channel.config, BarkConfig::class.java)
                    findViewById<TextInputEditText>(R.id.edit_bark_server).setText(config.server)
                    findViewById<TextInputEditText>(R.id.edit_bark_group).setText(config.group)
                }

                ChannelType.EMAIL -> {
                    val config = Configs.parse(channel.config, EmailConfig::class.java)
                    findViewById<TextInputEditText>(R.id.edit_smtp_host).setText(config.host)
                    findViewById<TextInputEditText>(R.id.edit_smtp_port).setText(config.port)
                    findViewById<SwitchMaterial>(R.id.switch_ssl).isChecked = config.ssl
                    findViewById<SwitchMaterial>(R.id.switch_starttls).isChecked = config.startTls
                    findViewById<TextInputEditText>(R.id.edit_username).setText(config.username)
                    findViewById<TextInputEditText>(R.id.edit_password).setText(config.password)
                    findViewById<TextInputEditText>(R.id.edit_from).setText(config.from)
                    findViewById<TextInputEditText>(R.id.edit_to).setText(config.to)
                    findViewById<TextInputEditText>(R.id.edit_subject).setText(config.subject)
                }
            }
        }
    }

    private fun save() {
        val typeIndex = typeSpinner.selectedItemPosition
        val type = when (typeIndex) {
            1 -> ChannelType.WEBHOOK
            2 -> ChannelType.BARK
            3 -> ChannelType.EMAIL
            else -> ChannelType.SMS
        }
        val config: Any = when (type) {
            ChannelType.SMS -> {
                val phones = text(R.id.edit_phones)
                if (phones.isBlank()) return toast(R.string.save_failed)
                SmsConfig(phones, findViewById<Spinner>(R.id.spinner_sim).selectedItemPosition)
            }

            ChannelType.WEBHOOK -> {
                val url = text(R.id.edit_url)
                if (url.isBlank()) return toast(R.string.save_failed)
                WebhookConfig(
                    url = url,
                    method = listOf("POST", "GET", "PUT", "PATCH")[findViewById<Spinner>(R.id.spinner_method).selectedItemPosition],
                    headers = text(R.id.edit_headers),
                    body = text(R.id.edit_body)
                )
            }

            ChannelType.BARK -> {
                val server = text(R.id.edit_bark_server)
                if (server.isBlank()) return toast(R.string.save_failed)
                BarkConfig(server, text(R.id.edit_bark_group))
            }

            else -> {
                val host = text(R.id.edit_smtp_host)
                val username = text(R.id.edit_username)
                val to = text(R.id.edit_to)
                if (host.isBlank() || username.isBlank() || to.isBlank()) return toast(R.string.save_failed)
                EmailConfig(
                    host = host,
                    port = text(R.id.edit_smtp_port).ifBlank { getString(R.string.default_smtp_port) },
                    ssl = findViewById<SwitchMaterial>(R.id.switch_ssl).isChecked,
                    startTls = findViewById<SwitchMaterial>(R.id.switch_starttls).isChecked,
                    username = username,
                    password = rawText(R.id.edit_password),
                    from = text(R.id.edit_from),
                    to = to,
                    subject = text(R.id.edit_subject)
                )
            }
        }
        val channel = Channel(
            id = channelId,
            name = nameEdit.text?.toString().orEmpty().trim().ifBlank { typeName(type) },
            type = type,
            config = Configs.toJson(config),
            enabled = enabledSwitch.isChecked
        )
        lifecycleScope.launch {
            val savedId = withContext(Dispatchers.IO) {
                if (channelId == 0L) {
                    db.channelDao().insert(channel)
                } else {
                    db.channelDao().update(channel)
                    channelId
                }
            }
            setResult(RESULT_OK, android.content.Intent().putExtra(EXTRA_RESULT_ID, savedId))
            Toast.makeText(this@ChannelEditActivity, R.string.saved, Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private fun text(id: Int): String =
        findViewById<TextInputEditText>(id).text?.toString().orEmpty().trim()

    private fun rawText(id: Int): String =
        findViewById<TextInputEditText>(id).text?.toString().orEmpty()

    private fun channelTypeIndex(type: String): Int = when (type) {
        ChannelType.WEBHOOK -> 1
        ChannelType.BARK -> 2
        ChannelType.EMAIL -> 3
        else -> 0
    }

    private fun typeName(type: String): String = when (type) {
        ChannelType.SMS -> getString(R.string.channel_type_sms)
        ChannelType.WEBHOOK -> getString(R.string.channel_type_webhook)
        ChannelType.BARK -> getString(R.string.channel_type_bark)
        ChannelType.EMAIL -> getString(R.string.channel_type_email)
        else -> type
    }

    private fun toast(resId: Int) {
        Toast.makeText(this, resId, Toast.LENGTH_SHORT).show()
    }

    private fun confirmDelete() {
        AlertDialog.Builder(this)
            .setMessage(R.string.confirm_delete_channel)
            .setPositiveButton(R.string.delete) { _, _ ->
                lifecycleScope.launch {
                    withContext(Dispatchers.IO) { db.channelDao().delete(channelId) }
                    Toast.makeText(this@ChannelEditActivity, R.string.deleted, Toast.LENGTH_SHORT).show()
                    finish()
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    companion object {
        const val EXTRA_ID = "id"
        const val EXTRA_TYPE = "type"
        const val EXTRA_RESULT_ID = "result_id"
    }
}