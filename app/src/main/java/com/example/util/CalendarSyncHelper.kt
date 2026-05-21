package com.example.util

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.provider.CalendarContract
import android.util.Log
import com.example.data.model.Event
import java.util.TimeZone

object CalendarSyncHelper {
    private const val TAG = "CalendarSyncHelper"

    fun isCalendarPermissionGranted(context: Context): Boolean {
        val readPerm = android.Manifest.permission.READ_CALENDAR
        val writePerm = android.Manifest.permission.WRITE_CALENDAR
        val readGranted = context.checkSelfPermission(readPerm) == android.content.pm.PackageManager.PERMISSION_GRANTED
        val writeGranted = context.checkSelfPermission(writePerm) == android.content.pm.PackageManager.PERMISSION_GRANTED
        return readGranted && writeGranted
    }

    private fun getPrimaryCalendarId(context: Context): Long {
        if (!isCalendarPermissionGranted(context)) return -1
        
        val projection = arrayOf(
            CalendarContract.Calendars._ID,
            CalendarContract.Calendars.VISIBLE,
            CalendarContract.Calendars.IS_PRIMARY
        )
        
        var calendarId: Long = -1
        var cursor: Cursor? = null
        try {
            cursor = context.contentResolver.query(
                CalendarContract.Calendars.CONTENT_URI,
                projection,
                null,
                null,
                null
            )
            if (cursor != null && cursor.moveToFirst()) {
                val idIdx = cursor.getColumnIndex(CalendarContract.Calendars._ID)
                var isPrimaryIdx = cursor.getColumnIndex("isPrimary")
                if (isPrimaryIdx == -1) {
                    isPrimaryIdx = cursor.getColumnIndex(CalendarContract.Calendars.IS_PRIMARY)
                }
                
                do {
                    val id = cursor.getLong(idIdx)
                    val isPrimary = if (isPrimaryIdx != -1) cursor.getInt(isPrimaryIdx) == 1 else false
                    if (isPrimary) {
                        calendarId = id
                        break
                    }
                } while (cursor.moveToNext())
                
                if (calendarId == -1L) {
                    cursor.moveToFirst()
                    calendarId = cursor.getLong(idIdx)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error finding calendar ID", e)
        } finally {
            cursor?.close()
        }
        return calendarId
    }

    fun syncToSystemCalendar(context: Context, event: Event): Long? {
        if (!isCalendarPermissionGranted(context)) return null

        val calendarId = getPrimaryCalendarId(context)
        if (calendarId == -1L) {
            Log.e(TAG, "No writable calendar found on device.")
            return null
        }

        try {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(CalendarContract.Events.CALENDAR_ID, calendarId)
                put(CalendarContract.Events.TITLE, event.title)
                put(CalendarContract.Events.DESCRIPTION, event.description)
                
                val startMillis = event.getNextDueDateMillis()
                put(CalendarContract.Events.DTSTART, startMillis)
                put(CalendarContract.Events.EVENT_TIMEZONE, TimeZone.getDefault().id)
                
                if (event.isRecurring) {
                    val rrule = when (event.recurrenceUnit) {
                        "DAYS" -> "FREQ=DAILY;INTERVAL=${event.recurrenceValue}"
                        "WEEKS" -> "FREQ=WEEKLY;INTERVAL=${event.recurrenceValue}"
                        "MONTHS" -> "FREQ=MONTHLY;INTERVAL=${event.recurrenceValue}"
                        "YEARS" -> "FREQ=YEARLY;INTERVAL=${event.recurrenceValue}"
                        else -> "FREQ=MONTHLY;INTERVAL=${event.recurrenceValue}"
                    }
                    put(CalendarContract.Events.RRULE, rrule)
                    put(CalendarContract.Events.DURATION, "PT1H")
                } else {
                    put(CalendarContract.Events.DTEND, startMillis + 60 * 60 * 1000)
                }
            }

            if (event.calendarEventId != null) {
                val updateUri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, event.calendarEventId)
                val rows = resolver.update(updateUri, values, null, null)
                if (rows > 0) {
                    return event.calendarEventId
                }
            }

            val uri = resolver.insert(CalendarContract.Events.CONTENT_URI, values)
            if (uri != null) {
                val newId = ContentUris.parseId(uri)
                Log.d(TAG, "Event synced successfully with system ID: $newId")
                return newId
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to sync event to device calendar", e)
        }
        return null
    }

    fun deleteFromSystemCalendar(context: Context, calendarEventId: Long?): Boolean {
        if (calendarEventId == null || !isCalendarPermissionGranted(context)) return false
        try {
            val resolver = context.contentResolver
            val deleteUri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, calendarEventId)
            val rows = resolver.delete(deleteUri, null, null)
            return rows > 0
        } catch (e: Exception) {
            Log.e(TAG, "Failed to delete event from system calendar", e)
        }
        return false
    }
}
