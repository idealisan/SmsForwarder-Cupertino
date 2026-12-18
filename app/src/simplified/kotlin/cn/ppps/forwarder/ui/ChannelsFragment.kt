package cn.ppps.forwarder.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import cn.ppps.forwarder.R
import cn.ppps.forwarder.data.AppDatabase
import com.google.android.material.floatingactionbutton.FloatingActionButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ChannelsFragment : Fragment(R.layout.fragment_list) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val db = AppDatabase.get(requireContext())
        val recycler = view.findViewById<RecyclerView>(R.id.recycler)
        val empty = view.findViewById<TextView>(R.id.empty)
        val fab = view.findViewById<FloatingActionButton>(R.id.fab)
        empty.setText(R.string.empty_channels)

        val adapter = ChannelAdapter(
            onToggle = { channel, enabled ->
                lifecycleScope.launch(Dispatchers.IO) {
                    db.channelDao().update(channel.copy(enabled = enabled))
                }
            },
            onClick = { channel ->
                startActivity(
                    Intent(requireContext(), ChannelEditActivity::class.java)
                        .putExtra(ChannelEditActivity.EXTRA_ID, channel.id)
                )
            }
        )
        recycler.layoutManager = LinearLayoutManager(requireContext())
        recycler.adapter = adapter
        fab.setOnClickListener {
            startActivity(Intent(requireContext(), ChannelEditActivity::class.java))
        }

        viewLifecycleOwner.lifecycleScope.launch {
            db.channelDao().flowAll().collect { channels ->
                adapter.submit(channels)
                empty.visibility = if (channels.isEmpty()) View.VISIBLE else View.GONE
            }
        }
    }
}