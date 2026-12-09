package com.meditrack.ui

import com.meditrack.data.ApiClient
import com.meditrack.data.Medication
import com.meditrack.reminder.ReminderScheduler
import java.time.LocalDate
import java.time.LocalTime

class MedicationsFragment : BaseListFragment() {
    override val emptyText = "No medications yet.\nTap + to add one.\nLong-press an item to delete."

    override suspend fun load(): List<Row> {
        val meds = ApiClient.api.medications()
        ReminderScheduler.scheduleAll(requireContext(), meds) // keep alarms in sync with the server
        return meds.map {
            Row(it.id, "${it.name}${it.dosage?.let { d -> " – $d" } ?: ""}",
                "Daily at ${it.timeOfDay.take(5)} • from ${it.startDate}${it.endDate?.let { e -> " to $e" } ?: ""}")
        }
    }

    override fun onAdd() {
        requireContext().formDialog(
            "New medication",
            listOf("Name", "Dosage (e.g. 500 mg)", "Daily time (HH:mm)", "Start date (yyyy-MM-dd, blank = today)",
                "End date (optional)", "Notes (optional)")
        ) { f ->
            launchApi {
                val med = Medication(
                    name = f[0].ifBlank { error("Name is required") },
                    dosage = f[1].ifBlank { null }, notes = f[5].ifBlank { null },
                    timeOfDay = LocalTime.parse(f[2]).toString(),
                    startDate = LocalDate.parse(f[3].ifBlank { LocalDate.now().toString() }).toString(),
                    endDate = f[4].ifBlank { null }?.let { LocalDate.parse(it).toString() },
                )
                ApiClient.api.createMedication(med)
                refresh() // reloads and schedules the reminder
            }
        }
    }

    override suspend fun remove(id: Long) {
        ReminderScheduler.cancel(requireContext(), id)
        ApiClient.api.deleteMedication(id)
    }
}
