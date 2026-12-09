package com.meditrack.ui

import com.meditrack.data.Appointment
import com.meditrack.data.ApiClient
import java.time.LocalDateTime

class AppointmentsFragment : BaseListFragment() {
    override val emptyText = "No appointments yet.\nTap + to add one.\nLong-press an item to delete."

    override suspend fun load() = ApiClient.api.appointments().map {
        Row(it.id, it.title + (it.doctor?.let { d -> " – $d" } ?: ""),
            it.scheduledAt.replace('T', ' ').take(16) + (it.location?.let { l -> " • $l" } ?: ""))
    }

    override fun onAdd() {
        requireContext().formDialog(
            "New appointment",
            listOf("Title", "Doctor (optional)", "Location (optional)", "Date & time (yyyy-MM-dd HH:mm)", "Notes (optional)")
        ) { f ->
            launchApi {
                ApiClient.api.createAppointment(
                    Appointment(
                        title = f[0].ifBlank { error("Title is required") },
                        doctor = f[1].ifBlank { null }, location = f[2].ifBlank { null }, notes = f[4].ifBlank { null },
                        scheduledAt = LocalDateTime.parse(f[3].replace(' ', 'T')).toString(),
                    )
                )
                refresh()
            }
        }
    }

    override suspend fun remove(id: Long) = ApiClient.api.deleteAppointment(id)
}
