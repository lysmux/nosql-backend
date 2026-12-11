package ru.itmo.delivery.events.internal.adapters.outbound.dao

import ru.itmo.delivery.events.api.models.EventObjectType
import ru.itmo.delivery.events.api.models.EventType
import ru.itmo.delivery.events.api.models.StoredUserAction
import ru.itmo.delivery.events.api.models.UserAction
import ru.itmo.delivery.events.internal.UserActionPosition
import java.time.LocalDate
import java.util.UUID

interface EventJournalDAO {
    fun append(event: UserAction<*>)

    fun findByUser(
        userId: UUID,
        date: LocalDate,
        bucket: Int,
        start: UserActionPosition,
        before: UserActionPosition,
        limit: Int,
    ): List<StoredUserAction>

    fun findByObject(
        objectType: EventObjectType,
        objectId: UUID,
        date: LocalDate,
        bucket: Int,
        start: UserActionPosition,
        before: UserActionPosition,
        limit: Int,
    ): List<StoredUserAction>

    fun findByType(
        eventType: EventType,
        date: LocalDate,
        bucket: Int,
        start: UserActionPosition,
        before: UserActionPosition,
        limit: Int,
    ): List<StoredUserAction>
}
