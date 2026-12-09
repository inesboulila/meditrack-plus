package com.meditrack.reminder

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.google.gson.Gson
import com.meditrack.App
import com.meditrack.data.ApiClient
import com.meditrack.data.Medication
import com.meditrack.data.Session
import com.meditrack.ui.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/** Schedules one daily alarm per medication. The alarm re-arms itself after firing. */
object ReminderScheduler {
    private fun pending(ctx: Context, id: Long, med: Medication?): PendingIntent {
        val i = Intent(ctx, ReminderReceiver::class.java)
        if (med != null) i.putExtra("med", Gson().toJson(med))
        return PendingIntent.getBroadcast(
            ctx, id.toInt(), i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun schedule(ctx: Context, m: Medication) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        val pi = pending(ctx, m.id, m)
        if (!m.active) { am.cancel(pi); return }

        val first = maxOf(LocalDate.now(), LocalDate.parse(m.startDate))
        var next = first.atTime(LocalTime.parse(m.timeOfDay))
        if (next.isBefore(LocalDateTime.now().plusMinutes(1))) next = next.plusDays(1)
        if (m.endDate != null && next.toLocalDate().isAfter(LocalDate.parse(m.endDate))) { am.cancel(pi); return }

        val at = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms())
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        else
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
    }

    fun scheduleAll(ctx: Context, meds: List<Medication>) = meds.forEach { schedule(ctx, it) }

    fun cancel(ctx: Context, id: Long) =
        ctx.getSystemService(AlarmManager::class.java).cancel(pending(ctx, id, null))
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        if (Session.token == null) return // logged out
        val med = Gson().fromJson(intent.getStringExtra("med"), Medication::class.java) ?: return

        val canNotify = Build.VERSION.SDK_INT < 33 ||
            ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (canNotify) {
            val open = PendingIntent.getActivity(
                ctx, 0, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
            )
            val n = NotificationCompat.Builder(ctx, App.CHANNEL)
                .setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setContentTitle("Time to take ${med.name}")
                .setContentText(med.dosage ?: "")
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(open).setAutoCancel(true).build()
            NotificationManagerCompat.from(ctx).notify(med.id.toInt(), n)
        }
        ReminderScheduler.schedule(ctx, med) // arm tomorrow's alarm
    }
}

/** Alarms are wiped on reboot, so re-arm them from the server. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED || Session.token == null) return
        val result = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try { ReminderScheduler.scheduleAll(ctx, ApiClient.api.medications()) }
            catch (_: Exception) { }
            finally { result.finish() }
        }
    }
}
