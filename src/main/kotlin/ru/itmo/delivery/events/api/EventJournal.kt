package ru.itmo.delivery.events.api

import ru.itmo.delivery.events.api.models.EventPage
import ru.itmo.delivery.events.api.models.EventPage.EventCursor
import ru.itmo.delivery.events.api.models.EventQuery
import ru.itmo.delivery.events.api.models.UserAction
import java.time.Instant

interface EventJournal {
    fun record(event: UserAction<*>)

    fun read(query: EventQuery, from: Instant, until: Instant, size: Int, cursor: EventCursor?): EventPage
}
