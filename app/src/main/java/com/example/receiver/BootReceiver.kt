package com.example.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.data.database.AppDatabase
import com.example.data.repository.EventRepository
import com.example.util.AlarmSchedulerHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    private val TAG = "BootReceiver"

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            Log.d(TAG, "Device booted. Rescheduling all event alarms...")
            val dbScope = CoroutineScope(Dispatchers.IO)
            dbScope.launch {
                try {
                    val db = AppDatabase.getDatabase(context, dbScope)
                    val repository = EventRepository(db.eventDao(), db.categoryDao())
                    val events = repository.allEvents.first()
                    for (event in events) {
                        Log.d(TAG, "Re-scheduling alarm for Event ${event.id}: ${event.title}")
                        AlarmSchedulerHelper.scheduleAlarm(context, event)
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Failed or interrupted during event rescheduled upon boot", e)
                }
            }
        }
    }
}
