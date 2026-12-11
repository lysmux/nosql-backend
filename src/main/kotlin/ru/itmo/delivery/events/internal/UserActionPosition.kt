package ru.itmo.delivery.events.internal

import ru.itmo.delivery.events.api.models.UserAction
import ru.itmo.delivery.shared.ids.Uuids
import java.time.Instant
import java.util.UUID

data class UserActionPosition(val occurredAt: Instant, val eventId: UUID) : Comparable<UserActionPosition> {
    override fun compareTo(other: UserActionPosition): Int {
        val time = occurredAt.compareTo(other.occurredAt)
        if (time != 0) return time

        return Uuids.compare(eventId, other.eventId)
    }

    companion object {
        fun startOf(instant: Instant) = UserActionPosition(instant, UUID(0, 0))

        fun of(event: UserAction<*>) = UserActionPosition(event.occurredAt, event.eventId)
    }
}
