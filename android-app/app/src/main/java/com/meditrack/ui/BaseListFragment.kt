package com.meditrack.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.meditrack.databinding.FragmentListBinding

/** Shared list screen: RecyclerView + "+" button, long-press a row to delete it. */
abstract class BaseListFragment : Fragment() {
    private var _b: FragmentListBinding? = null
    private val b get() = _b!!

    protected abstract val emptyText: String
    protected abstract suspend fun load(): List<Row>
    protected abstract fun onAdd()
    protected abstract suspend fun remove(id: Long)

    private val adapter = RowAdapter { row ->
        AlertDialog.Builder(requireContext()).setTitle("Delete?").setMessage(row.title)
            .setPositiveButton("Delete") { _, _ -> launchApi { remove(row.id); refresh() } }
            .setNegativeButton("Cancel", null).show()
    }

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentListBinding.inflate(i, c, false)
        return b.root
    }

    override fun onViewCreated(v: View, s: Bundle?) {
        b.list.layoutManager = LinearLayoutManager(requireContext())
        b.list.adapter = adapter
        b.empty.text = emptyText
        b.fab.setOnClickListener { onAdd() }
    }

    override fun onResume() { super.onResume(); refresh() }
    override fun onDestroyView() { super.onDestroyView(); _b = null }

    protected fun refresh() = launchApi {
        adapter.rows = load()
        adapter.notifyDataSetChanged()
        b.empty.visibility = if (adapter.rows.isEmpty()) View.VISIBLE else View.GONE
    }
}
