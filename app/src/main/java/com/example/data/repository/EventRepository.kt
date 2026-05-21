package com.example.data.repository

import com.example.data.database.CategoryDao
import com.example.data.database.EventDao
import com.example.data.model.Category
import com.example.data.model.Event
import kotlinx.coroutines.flow.Flow

class EventRepository(
    private val eventDao: EventDao,
    private val categoryDao: CategoryDao
) {
    val allEvents: Flow<List<Event>> = eventDao.getAllEvents()
    val allCategories: Flow<List<Category>> = categoryDao.getAllCategories()

    suspend fun getEventById(id: Long): Event? {
        return eventDao.getEventById(id)
    }

    fun getEventByIdFlow(id: Long): Flow<Event?> {
        return eventDao.getEventByIdFlow(id)
    }

    suspend fun insertEvent(event: Event): Long {
        return eventDao.insertEvent(event)
    }

    suspend fun updateEvent(event: Event) {
        eventDao.updateEvent(event)
    }

    suspend fun deleteEvent(event: Event) {
        eventDao.deleteEvent(event)
    }

    suspend fun deleteEventById(id: Long) {
        eventDao.deleteEventById(id)
    }

    suspend fun insertCategory(category: Category) {
        categoryDao.insertCategory(category)
    }

    suspend fun getCategoryById(id: Int): Category? {
        return categoryDao.getCategoryById(id)
    }

    suspend fun deleteCategory(category: Category) {
        categoryDao.deleteCategory(category)
    }
}
