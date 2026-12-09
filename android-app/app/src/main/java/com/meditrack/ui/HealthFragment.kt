package com.meditrack.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.google.android.material.color.MaterialColors
import com.meditrack.data.ApiClient
import com.meditrack.data.HealthRecord
import com.meditrack.data.Session
import com.meditrack.databinding.FragmentHealthBinding
import java.time.LocalDateTime

/** Weight / height / blood-glucose log with a trend chart and a share-as-text action. */
class HealthFragment : Fragment() {
    private var _b: FragmentHealthBinding? = null
    private val b get() = _b!!

    private val types = listOf("WEIGHT", "HEIGHT", "GLUCOSE")
    private val units = mapOf("WEIGHT" to "kg", "HEIGHT" to "cm", "GLUCOSE" to "mg/dL")
    private var records: List<HealthRecord> = emptyList()
    private val type get() = types[b.typeSpinner.selectedItemPosition]

    private val adapter = RowAdapter { row ->
        AlertDialog.Builder(requireContext()).setTitle("Delete?").setMessage(row.title)
            .setPositiveButton("Delete") { _, _ -> launchApi { ApiClient.api.deleteRecord(row.id); refresh() } }
            .setNegativeButton("Cancel", null).show()
    }

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentHealthBinding.inflate(i, c, false)
        return b.root
    }

    override fun onViewCreated(v: View, s: Bundle?) {
        b.list.layoutManager = LinearLayoutManager(requireContext())
        b.list.adapter = adapter
        b.typeSpinner.adapter = ArrayAdapter(requireContext(), android.R.layout.simple_spinner_dropdown_item, types)
        b.typeSpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) = refresh()
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }
        b.fab.setOnClickListener { add() }
        b.share.setOnClickListener { share() }
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }

    private fun refresh() = launchApi {
        records = ApiClient.api.records(type)
        adapter.rows = records.reversed().map {
            Row(it.id, "${it.value} ${it.unit}", it.recordedAt.replace('T', ' ').take(16) + (it.note?.let { n -> " • $n" } ?: ""))
        }
        adapter.notifyDataSetChanged()
        drawChart()
    }

    private fun add() {
        val t = type
        val unit = units.getValue(t)
        requireContext().formDialog(
            "Add $t", listOf("Value ($unit)", "Date & time (yyyy-MM-dd HH:mm, blank = now)", "Note (optional)")
        ) { f ->
            launchApi {
                val at = if (f[1].isBlank()) LocalDateTime.now().withNano(0).withSecond(0)
                         else LocalDateTime.parse(f[1].replace(' ', 'T'))
                ApiClient.api.createRecord(HealthRecord(type = t, value = f[0].toDouble(), unit = unit,
                    recordedAt = at.toString(), note = f[2].ifBlank { null }))
                refresh()
            }
        }
    }

    private fun drawChart() {
        val c = b.chart
        if (records.isEmpty()) { c.clear(); c.invalidate(); return }
        val text = MaterialColors.getColor(c, com.google.android.material.R.attr.colorOnSurface)
        val primary = MaterialColors.getColor(c, com.google.android.material.R.attr.colorPrimary)
        val ds = LineDataSet(records.mapIndexed { i, r -> Entry(i.toFloat(), r.value.toFloat()) }, "$type (${units[type]})")
            .apply { color = primary; setCircleColor(primary); lineWidth = 2f; valueTextColor = text }
        c.data = LineData(ds)
        c.description.isEnabled = false
        c.axisRight.isEnabled = false
        c.axisLeft.textColor = text
        c.legend.textColor = text
        c.xAxis.apply {
            position = XAxis.XAxisPosition.BOTTOM; granularity = 1f; textColor = text
            valueFormatter = IndexAxisValueFormatter(records.map { it.recordedAt.substring(5, 10) })
        }
        c.invalidate()
    }

    /** Plain-text history that can be sent to a doctor via any messaging/email app. */
    private fun share() {
        if (records.isEmpty()) return
        val body = buildString {
            append("MediTrack+ – $type history for ${Session.name ?: "patient"}\n\n")
            records.forEach { append("${it.recordedAt.replace('T', ' ').take(16)}  ${it.value} ${it.unit}\n") }
        }
        startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply {
            this.type = "text/plain"; putExtra(Intent.EXTRA_SUBJECT, "$type history"); putExtra(Intent.EXTRA_TEXT, body)
        }, "Share with doctor"))
    }
}
