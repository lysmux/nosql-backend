package ru.itmo.delivery.events.api.models

import com.fasterxml.jackson.annotation.JsonProperty
import ru.itmo.delivery.shared.ids.Uuids
import tools.jackson.databind.JsonNode
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.UUID

data class UserAction<out P : Any>(
    val userId: UUID,
    val objectId: UUID,
    val eventType: EventType,
    val payload: P? = null,
    val occurredAt: Instant = Instant.now().truncatedTo(ChronoUnit.MILLIS),
    val eventId: UUID = Uuids.next(),
) {
    @get:JsonProperty(access = JsonProperty.Access.READ_ONLY)
    val objectType: EventObjectType get() = eventType.objectType
}

typealias StoredUserAction = UserAction<JsonNode>

data class EventPage(val items: List<StoredUserAction>, val nextCursor: EventCursor?) {
    data class EventCursor(val occurredAt: Instant, val eventId: UUID)
}

sealed interface EventQuery {
    data class ByObject(val objectType: EventObjectType, val objectId: UUID) : EventQuery
    data class ByUser(val userId: UUID) : EventQuery
    data class ByType(val eventType: EventType) : EventQuery
}
