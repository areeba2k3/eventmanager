package com.example.util

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.example.data.model.Event
import com.example.receiver.AlarmReceiver
import java.util.Calendar

object AlarmSchedulerHelper {
    private const val TAG = "AlarmSchedulerHelper"

    fun scheduleAlarm(context: Context, event: Event) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        
        val triggerTime = getExactTriggerTimeMillis(event)
        if (triggerTime <= System.currentTimeMillis()) {
            Log.d(TAG, "Not scheduling alarm for ID ${event.id} because trigger time is in the past.")
            return
        }

        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra("EVENT_ID", event.id)
            putExtra("EVENT_TITLE", event.title)
            putExtra("EVENT_DESC", event.description)
            putExtra("EVENT_SOUND", event.soundUri ?: "default")
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            event.id.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    if (alarmManager.canScheduleExactAlarms()) {
                        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent)
                    } else {
                        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent)
                    }
                } else {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent)
                }
            } else {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent)
            }
            Log.d(TAG, "Alarm scheduled successfully for Event ID ${event.id} at $triggerTime")
        } catch (e: SecurityException) {
            Log.e(TAG, "SecurityException while scheduling exact alarm, falling back to inexact.", e)
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent)
        }
    }

    fun cancelAlarm(context: Context, eventId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, AlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            eventId.toInt(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
            Log.d(TAG, "Alarm cancelled successfully for Event ID $eventId")
        }
    }

    fun getExactTriggerTimeMillis(event: Event): Long {
        val dateMillis = event.getNextDueDateMillis()
        val calendar = Calendar.getInstance().apply {
            timeInMillis = dateMillis
        }

        val parts = event.dueTime.split(":")
        val hours = parts.getOrNull(0)?.toIntOrNull() ?: 9
        val minutes = parts.getOrNull(1)?.toIntOrNull() ?: 0

        calendar.set(Calendar.HOUR_OF_DAY, hours)
        calendar.set(Calendar.MINUTE, minutes)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)

        // If the calculated absolute trigger time in millis is before "now", and the event is recurring,
        // it means we should roll it over to the next recurrence so it schedules in the future.
        val now = System.currentTimeMillis()
        if (calendar.timeInMillis <= now && event.isRecurring) {
            val recurrenceField = when (event.recurrenceUnit) {
                "DAYS" -> Calendar.DAY_OF_YEAR
                "WEEKS" -> Calendar.WEEK_OF_YEAR
                "MONTHS" -> Calendar.MONTH
                "YEARS" -> Calendar.YEAR
                else -> Calendar.MONTH
            }
            var safetyCount = 0
            while (calendar.timeInMillis <= now && safetyCount < 100) {
                calendar.add(recurrenceField, event.recurrenceValue)
                safetyCount++
            }
        }

        return calendar.timeInMillis
    }
}
