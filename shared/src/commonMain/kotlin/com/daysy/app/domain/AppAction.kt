package com.daysy.app.domain

import com.daysy.app.data.EventRepository
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlin.random.Random

/**
 * Platform-agnostic actions that can be invoked via deep links, App Actions,
 * shortcuts, or AI agent bridges.
 */
sealed interface AppAction {
    data class CreateEvent(
        val title: String? = null,
        val subtitle: String? = null,
        val targetDate: LocalDate? = null,
        val targetHour: Int? = null,
        val startDate: LocalDate? = null,
        val directionMode: DirectionMode = DirectionMode.AUTO,
        val saveImmediately: Boolean = false,
        val pinWidget: Boolean = false
    ) : AppAction

    data class OpenEvent(val eventId: String) : AppAction

    data class ConfigureWidget(
        val appWidgetId: Int? = null,
        val eventId: String? = null
    ) : AppAction

    data class PinWidget(
        val eventId: String? = null,
        val surfaceStyle: SurfaceStyle = SurfaceStyle.DYNAMIC,
        val alignment: WidgetAlignment = WidgetAlignment.START
    ) : AppAction
}

sealed interface CreateEventResult {
    data class Success(val event: Event) : CreateEventResult
    data class Invalid(val errors: List<EventValidationError>) : CreateEventResult
}

object AppActionParser {
    const val SCHEME = "daysy"

    fun parseUri(rawUri: String?): AppAction? {
        if (rawUri.isNullOrBlank()) return null

        val withoutFragment = rawUri.substringBefore('#')
        val schemeSplit = withoutFragment.split("://", limit = 2)
        if (schemeSplit.size != 2 || !schemeSplit[0].equals(SCHEME, ignoreCase = true)) {
            return null
        }

        val rest = schemeSplit[1]
        val pathPart = rest.substringBefore('?')
        val queryPart = rest.substringAfter('?', missingDelimiterValue = "")
        val segments = pathPart.split('/').filter { it.isNotBlank() }.map { percentDecode(it) }
        if (segments.isEmpty()) return null

        val host = segments[0].lowercase()
        val path = segments.drop(1)
        val params = parseQuery(queryPart)

        return when (host) {
            "event" -> parseEventAction(path, params)
            "widget" -> parseWidgetAction(path, params)
            else -> null
        }
    }

    private fun parseEventAction(path: List<String>, params: Map<String, String>): AppAction? {
        val action = path.firstOrNull()?.lowercase()
        return when {
            action == null || action == "new" || action == "create" -> AppAction.CreateEvent(
                title = params["title"]?.takeIf { it.isNotBlank() },
                subtitle = params["subtitle"]?.takeIf { it.isNotBlank() },
                targetDate = params["date"]?.let(::parseLocalDate),
                targetHour = params["hour"]?.toIntOrNull()?.takeIf { it in 0..23 },
                startDate = params["startDate"]?.let(::parseLocalDate)
                    ?: params["startdate"]?.let(::parseLocalDate),
                directionMode = params["direction"]?.let(::parseDirectionMode) ?: DirectionMode.AUTO,
                saveImmediately = params["save"]?.let(::parseBoolean) ?: false,
                pinWidget = params["pinWidget"]?.let(::parseBoolean)
                    ?: params["pinwidget"]?.let(::parseBoolean)
                    ?: false
            )
            action == "open" -> {
                val id = params["id"]?.takeIf { it.isNotBlank() } ?: return null
                AppAction.OpenEvent(id)
            }
            path.size == 1 -> AppAction.OpenEvent(path[0])
            else -> null
        }
    }

    private fun parseWidgetAction(path: List<String>, params: Map<String, String>): AppAction? {
        val action = path.firstOrNull()?.lowercase()
        return when (action) {
            null, "config", "configure" -> AppAction.ConfigureWidget(
                appWidgetId = params["widgetId"]?.toIntOrNull()
                    ?: params["widgetid"]?.toIntOrNull()
                    ?: params["appWidgetId"]?.toIntOrNull(),
                eventId = params["eventId"]?.takeIf { it.isNotBlank() }
                    ?: params["eventid"]?.takeIf { it.isNotBlank() }
            )
            "pin", "new", "create" -> AppAction.PinWidget(
                eventId = params["eventId"]?.takeIf { it.isNotBlank() }
                    ?: params["eventid"]?.takeIf { it.isNotBlank() },
                surfaceStyle = params["surface"]?.let(::parseSurfaceStyle) ?: SurfaceStyle.DYNAMIC,
                alignment = params["alignment"]?.let(::parseAlignment) ?: WidgetAlignment.START
            )
            else -> null
        }
    }

    private fun parseQuery(query: String): Map<String, String> {
        if (query.isBlank()) return emptyMap()
        val map = LinkedHashMap<String, String>()
        query.split('&').forEach { pair ->
            if (pair.isBlank()) return@forEach
            val key = percentDecode(pair.substringBefore('='))
            val value = if ('=' in pair) percentDecode(pair.substringAfter('=')) else ""
            if (key.isNotBlank()) {
                map[key] = value
            }
        }
        return map
    }

    private fun parseLocalDate(raw: String): LocalDate? {
        val datePart = raw.trim().substringBefore('T')
        return runCatching { LocalDate.parse(datePart) }.getOrNull()
    }

    private fun parseDirectionMode(raw: String): DirectionMode? =
        DirectionMode.entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) }

    private fun parseSurfaceStyle(raw: String): SurfaceStyle? =
        SurfaceStyle.entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) }

    private fun parseAlignment(raw: String): WidgetAlignment? =
        WidgetAlignment.entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) }

    private fun parseBoolean(raw: String): Boolean =
        raw.trim().equals("true", ignoreCase = true) || raw.trim() == "1"

    internal fun percentDecode(input: String): String {
        val bytes = ArrayList<Byte>(input.length)
        var i = 0
        while (i < input.length) {
            val ch = input[i]
            when {
                ch == '+' -> {
                    bytes.add(' '.code.toByte())
                    i++
                }
                ch == '%' && i + 2 < input.length -> {
                    val hi = input[i + 1].digitToIntOrNull(16)
                    val lo = input[i + 2].digitToIntOrNull(16)
                    if (hi != null && lo != null) {
                        bytes.add(((hi shl 4) or lo).toByte())
                        i += 3
                    } else {
                        bytes.add(ch.code.toByte())
                        i++
                    }
                }
                else -> {
                    bytes.addAll(ch.toString().encodeToByteArray().toList())
                    i++
                }
            }
        }
        return bytes.toByteArray().decodeToString()
    }
}

class AppActionExecutor(
    private val eventRepository: EventRepository,
    private val clock: () -> LocalDateTime,
    private val instantClock: () -> Instant = { Clock.System.now() },
    private val idGenerator: () -> String = ::defaultActionId
) {
    suspend fun createEvent(request: AppAction.CreateEvent): CreateEventResult {
        val title = request.title?.trim().orEmpty()
        val now = clock()
        val targetDate = request.targetDate
            ?: return CreateEventResult.Invalid(
                if (title.isBlank()) listOf(EventValidationError.EmptyTitle) else emptyList()
            )
        val hasExplicitHour = request.targetHour != null
        val targetDateTime = LocalDateTime(
            date = targetDate,
            time = LocalTime(hour = request.targetHour?.coerceIn(0, 23) ?: 0, minute = 0)
        )
        val startDateTime = request.startDate?.let { LocalDateTime(it, LocalTime(0, 0)) }

        val errors = EventValidator.validate(
            title = title,
            targetDateTime = targetDateTime,
            hasExplicitHour = hasExplicitHour,
            startDateTime = startDateTime,
            directionMode = request.directionMode,
            now = now
        )
        if (errors.isNotEmpty()) {
            return CreateEventResult.Invalid(errors)
        }

        val timestamp = instantClock()
        val event = Event(
            id = idGenerator(),
            title = title,
            subtitle = request.subtitle?.trim()?.takeIf { it.isNotEmpty() },
            targetDateTime = targetDateTime,
            hasExplicitHour = hasExplicitHour,
            startDateTime = startDateTime,
            directionMode = request.directionMode,
            createdAt = timestamp,
            updatedAt = timestamp
        )
        eventRepository.upsert(event)
        return CreateEventResult.Success(event)
    }

    companion object {
        fun buildDefaultWidgetConfig(
            appWidgetId: Int,
            eventId: String?,
            surfaceStyle: SurfaceStyle = SurfaceStyle.DYNAMIC,
            alignment: WidgetAlignment = WidgetAlignment.START,
            slotIdGenerator: () -> String = ::defaultActionId
        ): WidgetConfig = WidgetConfig(
            appWidgetId = appWidgetId,
            eventId = eventId,
            surfaceStyle = surfaceStyle,
            showTitle = true,
            showTargetDate = true,
            showProgressBar = true,
            formatSlots = listOf(
                FormatSlot(
                    id = slotIdGenerator(),
                    pattern = FormatPreset.WEEKS_DAYS.pattern,
                    displayStyle = DisplayStyle.AUTO,
                    showDecimals = false,
                    order = 0
                )
            ),
            alignment = alignment
        )
    }
}

private fun defaultActionId(): String = buildString(16) {
    val chars = "0123456789abcdef"
    repeat(16) { append(chars[Random.nextInt(chars.length)]) }
}
