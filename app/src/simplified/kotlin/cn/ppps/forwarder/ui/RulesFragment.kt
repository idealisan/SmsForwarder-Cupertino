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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class RulesFragment : Fragment(R.layout.fragment_list) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val db = AppDatabase.get(requireContext())
        val recycler = view.findViewById<RecyclerView>(R.id.recycler)
        val empty = view.findViewById<TextView>(R.id.empty)
        val fab = view.findViewById<FloatingActionButton>(R.id.fab)
        empty.setText(R.string.empty_rules)

        val adapter = RuleAdapter(
            onToggle = { rule, enabled ->
                lifecycleScope.launch(Dispatchers.IO) {
                    db.ruleDao().update(rule.copy(enabled = enabled))
                }
            },
            onClick = { rule ->
                startActivity(
                    Intent(requireContext(), RuleEditActivity::class.java)
                        .putExtra(RuleEditActivity.EXTRA_ID, rule.id)
                )
            }
        )
        recycler.layoutManager = LinearLayoutManager(requireContext())
        recycler.adapter = adapter
        fab.setOnClickListener {
            startActivity(Intent(requireContext(), RuleEditActivity::class.java))
        }

        viewLifecycleOwner.lifecycleScope.launch {
            combine(db.ruleDao().flowAll(), db.channelDao().flowAll()) { rules, channels ->
                rules to channels.associateBy { it.id }
            }.collect { (rules, channels) ->
                adapter.submit(rules, channels)
                empty.visibility = if (rules.isEmpty()) View.VISIBLE else View.GONE
            }
        }
    }
}