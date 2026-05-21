package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Calendar

@Entity(tableName = "events")
data class Event(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String,
    val initialDateMillis: Long,
    val dueTime: String, // format "HH:mm"
    val categoryId: Int,
    val isRecurring: Boolean = false,
    val recurrenceValue: Int = 1,
    val recurrenceUnit: String = "MONTHS", // "DAYS", "WEEKS", "MONTHS", "YEARS"
    val lastCompletedDateMillis: Long? = null,
    val soundUri: String? = null, // URI of notification sound or sound profile name
    val syncToCalendar: Boolean = false,
    val calendarEventId: Long? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    fun getNextDueDateMillis(): Long {
        if (!isRecurring) {
            return initialDateMillis
        }
        
        val baseDateMillis = lastCompletedDateMillis ?: initialDateMillis
        val calendar = Calendar.getInstance().apply {
            timeInMillis = baseDateMillis
        }
        
        val recurrenceField = when (recurrenceUnit) {
            "DAYS" -> Calendar.DAY_OF_YEAR
            "WEEKS" -> Calendar.WEEK_OF_YEAR
            "MONTHS" -> Calendar.MONTH
            "YEARS" -> Calendar.YEAR
            else -> Calendar.MONTH
        }
        
        if (lastCompletedDateMillis != null) {
            calendar.add(recurrenceField, recurrenceValue)
            return calendar.timeInMillis
        } else {
            val today = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            
            val calendarDateComp = Calendar.getInstance().apply {
                timeInMillis = calendar.timeInMillis
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }

            var safetyCount = 0
            while (calendarDateComp.before(today) && safetyCount < 200) {
                calendar.add(recurrenceField, recurrenceValue)
                calendarDateComp.timeInMillis = calendar.timeInMillis
                calendarDateComp.apply {
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                safetyCount++
            }
            return calendar.timeInMillis
        }
    }
}
