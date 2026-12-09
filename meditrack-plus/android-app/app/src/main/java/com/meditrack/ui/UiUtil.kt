package com.meditrack.ui

import android.content.Context
import android.content.Intent
import android.text.InputType
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.RecyclerView
import com.meditrack.data.Session
import com.meditrack.databinding.ItemRowBinding
import kotlinx.coroutines.launch
import retrofit2.HttpException

data class Row(val id: Long, val title: String, val subtitle: String)

class RowAdapter(private val onLongClick: (Row) -> Unit) : RecyclerView.Adapter<RowAdapter.VH>() {
    var rows: List<Row> = emptyList()
    class VH(val b: ItemRowBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(p: ViewGroup, t: Int) =
        VH(ItemRowBinding.inflate(LayoutInflater.from(p.context), p, false))

    override fun onBindViewHolder(h: VH, i: Int) {
        val r = rows[i]
        h.b.title.text = r.title
        h.b.subtitle.text = r.subtitle
        h.b.root.setOnLongClickListener { onLongClick(r); true }
    }

    override fun getItemCount() = rows.size
}

fun Context.logout() {
    Session.clear()
    startActivity(Intent(this, LoginActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
}

/** Runs an API call in the fragment's lifecycle; handles expired sessions and network errors. */
fun Fragment.launchApi(block: suspend () -> Unit) {
    viewLifecycleOwner.lifecycleScope.launch {
        try { block() }
        catch (e: HttpException) {
            if (e.code() == 401) requireContext().logout()
            else Toast.makeText(context, "Server error ${e.code()}", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(context, e.message ?: "Network error", Toast.LENGTH_LONG).show()
        }
    }
}

/** Simple dialog with one text field per hint. */
fun Context.formDialog(title: String, hints: List<String>, onOk: (List<String>) -> Unit) {
    val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(56, 24, 56, 0) }
    val fields = hints.map { h ->
        EditText(this).apply { hint = h; inputType = InputType.TYPE_CLASS_TEXT; setSingleLine() }.also { box.addView(it) }
    }
    AlertDialog.Builder(this).setTitle(title).setView(box)
        .setPositiveButton("Save") { _, _ -> onOk(fields.map { it.text.toString().trim() }) }
        .setNegativeButton("Cancel", null).show()
}
