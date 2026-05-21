package com.example.receiver

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.data.database.AppDatabase
import com.example.data.repository.EventRepository
import com.example.util.AlarmSchedulerHelper
import com.example.util.SoundPlayerHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlarmReceiver : BroadcastReceiver() {
    private val TAG = "AlarmReceiver"
    private val CHANNEL_ID = "event_reminder_channel"

    override fun onReceive(context: Context, intent: Intent) {
        val eventId = intent.getLongExtra("EVENT_ID", -1)
        val eventTitle = intent.getStringExtra("EVENT_TITLE") ?: "Event Reminder"
        val eventDesc = intent.getStringExtra("EVENT_DESC") ?: "You have an important event due now."
        val eventSound = intent.getStringExtra("EVENT_SOUND") ?: "default"

        Log.d(TAG, "Notification trigger received for Event ID: $eventId")

        if (eventId == -1L) return

        createNotificationChannel(context)
        
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(eventTitle)
            .setContentText(eventDesc)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            
        notificationManager.notify(eventId.toInt(), builder.build())

        SoundPlayerHelper.playAlertSound(context, eventSound)

        val dbScope = CoroutineScope(Dispatchers.IO)
        dbScope.launch {
            try {
                val db = AppDatabase.getDatabase(context, dbScope)
                val repository = EventRepository(db.eventDao(), db.categoryDao())
                val event = repository.getEventById(eventId)
                if (event != null && event.isRecurring) {
                    Log.d(TAG, "Rescheduling recurring alarm for Event ID: ${event.id}")
                    AlarmSchedulerHelper.scheduleAlarm(context, event)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error in database background operation inside AlarmReceiver", e)
            }
        }
    }

    private fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "Event Reminders"
            val descriptionText = "Notifications for due dates and custom reminders"
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(CHANNEL_ID, name, importance).apply {
                description = descriptionText
                enableVibration(true)
            }
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }
}
