package cn.ppps.forwarder.ui

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import cn.ppps.forwarder.R
import cn.ppps.forwarder.core.Forwarder
import cn.ppps.forwarder.data.AppDatabase
import cn.ppps.forwarder.data.ForwardLog
import cn.ppps.forwarder.data.LogStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class LogsFragment : Fragment(R.layout.fragment_logs) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val db = AppDatabase.get(requireContext())
        val recycler = view.findViewById<RecyclerView>(R.id.recycler)
        val empty = view.findViewById<TextView>(R.id.empty)
        val clear = view.findViewById<Button>(R.id.clear_logs)

        val adapter = LogAdapter { log -> showDetail(log) }
        recycler.layoutManager = LinearLayoutManager(requireContext())
        recycler.adapter = adapter
        clear.setOnClickListener {
            AlertDialog.Builder(requireContext())
                .setMessage(R.string.confirm_clear_logs)
                .setPositiveButton(R.string.clear) { _, _ ->
                    lifecycleScope.launch(Dispatchers.IO) { db.logDao().clear() }
                }
                .setNegativeButton(R.string.cancel, null)
                .show()
        }

        viewLifecycleOwner.lifecycleScope.launch {
            db.logDao().flowRecent().collect { logs ->
                adapter.submit(logs)
                empty.visibility = if (logs.isEmpty()) View.VISIBLE else View.GONE
            }
        }
    }

    private fun showDetail(log: ForwardLog) {
        val status = when (log.status) {
            LogStatus.SUCCESS -> getString(R.string.status_success)
            LogStatus.FAILED -> getString(R.string.status_failed)
            else -> getString(R.string.status_pending)
        }
        val message = getString(
            R.string.log_detail_message,
            Ui.fullTime(log.time),
            log.sender,
            log.content,
            log.ruleName,
            log.channelName,
            "$status\n${log.response}"
        )
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.log_detail_title)
            .setMessage(message)
            .setPositiveButton(R.string.retry) { _, _ -> retry(log) }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun retry(log: ForwardLog) {
        lifecycleScope.launch {
            val success = withContext(Dispatchers.IO) {
                Forwarder.retry(requireContext(), log.id)
            }
            Toast.makeText(
                requireContext(),
                if (success) R.string.retry_success else R.string.retry_failed,
                Toast.LENGTH_SHORT
            ).show()
        }
    }
}