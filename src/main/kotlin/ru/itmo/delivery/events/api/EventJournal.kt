package ru.itmo.delivery.events.api

import ru.itmo.delivery.events.api.models.EventPage
import ru.itmo.delivery.events.api.models.EventPage.EventCursor
import ru.itmo.delivery.events.api.models.EventQuery
import ru.itmo.delivery.events.api.models.EventType
import ru.itmo.delivery.shared.events.EntityChanged
import java.time.Instant

interface EventJournal {
    fun append(event: EntityChanged<*>, type: EventType, payload: Any? = null)

    fun read(query: EventQuery, from: Instant, until: Instant, size: Int, cursor: EventCursor?): EventPage
}
