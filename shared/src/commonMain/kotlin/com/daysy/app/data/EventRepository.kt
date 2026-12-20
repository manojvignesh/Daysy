package com.daysy.app.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.daysy.app.db.DaysyDatabase
import com.daysy.app.db.Events
import com.daysy.app.domain.DirectionMode
import com.daysy.app.domain.Event
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDateTime

interface EventRepository {
    fun observeAll(): Flow<List<Event>>
    suspend fun getById(id: String): Event?
    suspend fun upsert(event: Event)
    suspend fun delete(id: String)
}

class SqlDelightEventRepository(
    private val database: DaysyDatabase,
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO
) : EventRepository {

    private val queries get() = database.daysyQueries

    override fun observeAll(): Flow<List<Event>> =
        queries.selectAllEvents()
            .asFlow()
            .mapToList(dispatcher)
            .map { rows -> rows.map { it.toDomain() } }

    override suspend fun getById(id: String): Event? = withContext(dispatcher) {
        queries.selectEventById(id).executeAsOneOrNull()?.toDomain()
    }

    override suspend fun upsert(event: Event): Unit = withContext(dispatcher) {
        database.transaction {
            val existing = queries.selectEventById(event.id).executeAsOneOrNull()
            if (existing == null) {
                queries.insertEvent(
                    id = event.id,
                    title = event.title,
                    subtitle = event.subtitle,
                    target_date_time = event.targetDateTime.toString(),
                    has_explicit_hour = if (event.hasExplicitHour) 1L else 0L,
                    start_date_time = event.startDateTime?.toString(),
                    direction_mode = event.directionMode.name,
                    created_at = event.createdAt.toString(),
                    updated_at = event.updatedAt.toString()
                )
            } else {
                queries.updateEvent(
                    title = event.title,
                    subtitle = event.subtitle,
                    target_date_time = event.targetDateTime.toString(),
                    has_explicit_hour = if (event.hasExplicitHour) 1L else 0L,
                    start_date_time = event.startDateTime?.toString(),
                    direction_mode = event.directionMode.name,
                    created_at = event.createdAt.toString(),
                    updated_at = event.updatedAt.toString(),
                    id = event.id
                )
            }
        }
    }

    override suspend fun delete(id: String): Unit = withContext(dispatcher) {
        queries.deleteEventById(id)
    }

    private fun Events.toDomain(): Event = Event(
        id = id,
        title = title,
        subtitle = subtitle,
        targetDateTime = LocalDateTime.parse(target_date_time),
        hasExplicitHour = has_explicit_hour != 0L,
        startDateTime = start_date_time?.let(LocalDateTime::parse),
        directionMode = DirectionMode.valueOf(direction_mode),
        createdAt = Instant.parse(created_at),
        updatedAt = Instant.parse(updated_at)
    )
}
