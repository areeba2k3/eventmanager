package com.example.ui.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.database.AppDatabase
import com.example.data.model.Category
import com.example.data.model.Event
import com.example.data.repository.EventRepository
import com.example.util.AlarmSchedulerHelper
import com.example.util.CalendarSyncHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class EventViewModel(application: Application) : AndroidViewModel(application) {
    private val TAG = "EventViewModel"
    private val database = AppDatabase.getDatabase(application, viewModelScope)
    private val repository = EventRepository(database.eventDao(), database.categoryDao())

    val allEvents: StateFlow<List<Event>> = repository.allEvents
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val allCategories: StateFlow<List<Category>> = repository.allCategories
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun saveEvent(
        id: Long = 0,
        title: String,
        description: String,
        initialDateMillis: Long,
        dueTime: String,
        categoryId: Int,
        isRecurring: Boolean,
        recurrenceValue: Int,
        recurrenceUnit: String,
        soundUri: String,
        syncToCalendar: Boolean
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                // Cancel previous alarm if updating
                if (id != 0L) {
                    AlarmSchedulerHelper.cancelAlarm(getApplication(), id)
                }

                var existingEvent = if (id != 0L) repository.getEventById(id) else null
                var calendarEventId: Long? = existingEvent?.calendarEventId

                // Handle calendar sync adjustments
                if (syncToCalendar) {
                    val eventForSync = Event(
                        id = id,
                        title = title,
                        description = description,
                        initialDateMillis = initialDateMillis,
                        dueTime = dueTime,
                        categoryId = categoryId,
                        isRecurring = isRecurring,
                        recurrenceValue = recurrenceValue,
                        recurrenceUnit = recurrenceUnit,
                        lastCompletedDateMillis = existingEvent?.lastCompletedDateMillis,
                        calendarEventId = calendarEventId,
                        soundUri = soundUri,
                        syncToCalendar = true
                    )
                    calendarEventId = CalendarSyncHelper.syncToSystemCalendar(getApplication(), eventForSync)
                } else {
                    if (calendarEventId != null) {
                        CalendarSyncHelper.deleteFromSystemCalendar(getApplication(), calendarEventId)
                        calendarEventId = null
                    }
                }

                val eventToSave = Event(
                    id = id,
                    title = title,
                    description = description,
                    initialDateMillis = initialDateMillis,
                    dueTime = dueTime,
                    categoryId = categoryId,
                    isRecurring = isRecurring,
                    recurrenceValue = recurrenceValue,
                    recurrenceUnit = recurrenceUnit,
                    lastCompletedDateMillis = existingEvent?.lastCompletedDateMillis,
                    soundUri = soundUri,
                    syncToCalendar = syncToCalendar,
                    calendarEventId = calendarEventId
                )

                val savedId = repository.insertEvent(eventToSave)
                val finalEvent = if (id == 0L) eventToSave.copy(id = savedId) else eventToSave

                // Schedule the alarm alert
                AlarmSchedulerHelper.scheduleAlarm(getApplication(), finalEvent)
                Log.d(TAG, "Successfully saved event: $title with calendarEventId $calendarEventId")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to save event: $title", e)
            }
        }
    }

    fun deleteEvent(event: Event) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                AlarmSchedulerHelper.cancelAlarm(getApplication(), event.id)
                if (event.calendarEventId != null) {
                    CalendarSyncHelper.deleteFromSystemCalendar(getApplication(), event.calendarEventId)
                }
                repository.deleteEvent(event)
                Log.d(TAG, "Successfully deleted event: ${event.title}")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to delete event: ${event.title}", e)
            }
        }
    }

    fun completeEvent(event: Event) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                // Cancel previous alarm
                AlarmSchedulerHelper.cancelAlarm(getApplication(), event.id)

                val completedEvent = event.copy(
                    lastCompletedDateMillis = System.currentTimeMillis()
                )

                // Sync new rescheduled date time to system calendar if enabled
                var calendarEventId = event.calendarEventId
                if (event.syncToCalendar) {
                    calendarEventId = CalendarSyncHelper.syncToSystemCalendar(getApplication(), completedEvent)
                }

                val updatedEvent = completedEvent.copy(calendarEventId = calendarEventId)
                repository.updateEvent(updatedEvent)

                // Reschedule new alarm for the next computed due date
                AlarmSchedulerHelper.scheduleAlarm(getApplication(), updatedEvent)
                Log.d(TAG, "Completed event: ${event.title}, advanced to next due date.")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to complete event: ${event.title}", e)
            }
        }
    }

    fun createCustomCategory(name: String, colorHex: String, iconName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                repository.insertCategory(Category(name = name, colorHex = colorHex, iconName = iconName))
            } catch (e: Exception) {
                Log.e(TAG, "Failed to insert custom category: $name", e)
            }
        }
    }
}
