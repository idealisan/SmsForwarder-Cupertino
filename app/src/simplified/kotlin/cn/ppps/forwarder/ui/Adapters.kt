package cn.ppps.forwarder.ui

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import cn.ppps.forwarder.R
import cn.ppps.forwarder.data.Channel
import cn.ppps.forwarder.data.ChannelType
import cn.ppps.forwarder.data.ForwardLog
import cn.ppps.forwarder.data.LogStatus
import cn.ppps.forwarder.data.Rule
import com.google.android.material.switchmaterial.SwitchMaterial

class RuleAdapter(
    private val onToggle: (Rule, Boolean) -> Unit,
    private val onClick: (Rule) -> Unit
) : RecyclerView.Adapter<RuleAdapter.Holder>() {
    private val items = mutableListOf<Rule>()
    private var channels: Map<Long, Channel> = emptyMap()

    @SuppressLint("NotifyDataSetChanged")
    fun submit(rules: List<Rule>, channelMap: Map<Long, Channel>) {
        items.clear()
        items.addAll(rules)
        channels = channelMap
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_rule, parent, false)
        return Holder(view)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val rule = items[position]
        val context = holder.itemView.context
        holder.name.text = rule.name.ifBlank { context.getString(R.string.unnamed_rule) }
        holder.summary.text = Ui.ruleSummary(context, rule)
        val channel = channels[rule.channelId]
        holder.channel.text = if (channel == null) {
            context.getString(R.string.channel_deleted)
        } else {
            context.getString(R.string.send_to_format, channel.name)
        }
        holder.switch.setOnCheckedChangeListener(null)
        holder.switch.isChecked = rule.enabled
        holder.switch.setOnCheckedChangeListener { _, checked -> onToggle(rule, checked) }
        holder.itemView.setOnClickListener { onClick(rule) }
    }

    override fun getItemCount(): Int = items.size

    class Holder(view: View) : RecyclerView.ViewHolder(view) {
        val name: TextView = view.findViewById(R.id.text_name)
        val summary: TextView = view.findViewById(R.id.text_summary)
        val channel: TextView = view.findViewById(R.id.text_channel)
        val switch: SwitchMaterial = view.findViewById(R.id.switch_enabled)
    }
}

class ChannelAdapter(
    private val onToggle: (Channel, Boolean) -> Unit,
    private val onClick: (Channel) -> Unit
) : RecyclerView.Adapter<ChannelAdapter.Holder>() {
    private val items = mutableListOf<Channel>()

    @SuppressLint("NotifyDataSetChanged")
    fun submit(channels: List<Channel>) {
        items.clear()
        items.addAll(channels)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_channel, parent, false)
        return Holder(view)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val channel = items[position]
        val context = holder.itemView.context
        holder.name.text = channel.name.ifBlank { context.getString(R.string.unnamed_channel) }
        holder.type.text = Ui.channelTypeName(context, channel.type)
        holder.summary.text = Ui.channelSummary(channel)
        holder.icon.setImageResource(
            when (channel.type) {
                ChannelType.SMS -> R.drawable.ic_sms
                ChannelType.WEBHOOK -> R.drawable.ic_webhook
                ChannelType.BARK -> R.drawable.ic_bark
                ChannelType.EMAIL -> R.drawable.ic_email
                else -> R.drawable.ic_channel
            }
        )
        holder.switch.setOnCheckedChangeListener(null)
        holder.switch.isChecked = channel.enabled
        holder.switch.setOnCheckedChangeListener { _, checked -> onToggle(channel, checked) }
        holder.itemView.setOnClickListener { onClick(channel) }
    }

    override fun getItemCount(): Int = items.size

    class Holder(view: View) : RecyclerView.ViewHolder(view) {
        val icon: ImageView = view.findViewById(R.id.image_type)
        val name: TextView = view.findViewById(R.id.text_name)
        val type: TextView = view.findViewById(R.id.text_type)
        val summary: TextView = view.findViewById(R.id.text_summary)
        val switch: SwitchMaterial = view.findViewById(R.id.switch_enabled)
    }
}

class LogAdapter(
    private val onClick: (ForwardLog) -> Unit
) : RecyclerView.Adapter<LogAdapter.Holder>() {
    private val items = mutableListOf<ForwardLog>()

    @SuppressLint("NotifyDataSetChanged")
    fun submit(logs: List<ForwardLog>) {
        items.clear()
        items.addAll(logs)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_log, parent, false)
        return Holder(view)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val log = items[position]
        holder.time.text = Ui.shortTime(log.time)
        holder.sender.text = log.sender
        holder.content.text = log.content
        val context = holder.itemView.context
        holder.target.text = context.getString(R.string.log_target, log.ruleName, log.channelName)
        when (log.status) {
            LogStatus.SUCCESS -> {
                holder.status.setText(R.string.status_success)
                holder.status.setTextColor(ContextCompat.getColor(context, R.color.success))
            }

            LogStatus.FAILED -> {
                holder.status.setText(R.string.status_failed)
                holder.status.setTextColor(ContextCompat.getColor(context, R.color.failure))
            }

            else -> {
                holder.status.setText(R.string.status_pending)
                holder.status.setTextColor(ContextCompat.getColor(context, R.color.pending))
            }
        }
        holder.itemView.setOnClickListener { onClick(log) }
    }

    override fun getItemCount(): Int = items.size

    class Holder(view: View) : RecyclerView.ViewHolder(view) {
        val time: TextView = view.findViewById(R.id.text_time)
        val status: TextView = view.findViewById(R.id.text_status)
        val sender: TextView = view.findViewById(R.id.text_sender)
        val content: TextView = view.findViewById(R.id.text_content)
        val target: TextView = view.findViewById(R.id.text_target)
    }
}