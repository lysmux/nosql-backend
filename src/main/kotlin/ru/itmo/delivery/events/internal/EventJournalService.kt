package ru.itmo.delivery.events.internal

import org.springframework.stereotype.Service
import ru.itmo.delivery.events.api.EventJournal
import ru.itmo.delivery.events.api.models.EventPage
import ru.itmo.delivery.events.api.models.EventPage.EventCursor
import ru.itmo.delivery.events.api.models.EventQuery
import ru.itmo.delivery.events.api.models.EventType
import ru.itmo.delivery.events.api.models.StoredUserAction
import ru.itmo.delivery.events.api.models.UserAction
import ru.itmo.delivery.events.internal.adapters.outbound.dao.EventJournalDAO
import ru.itmo.delivery.shared.events.EntityChanged
import ru.itmo.delivery.shared.exceptions.ValidationException
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@Service
class EventJournalService(
    private val dao: EventJournalDAO,
) : EventJournal {
    override fun append(event: EntityChanged<*>, type: EventType, payload: Any?) {
        val userId = event.actorId ?: return
        dao.append(
            UserAction(
                userId = userId,
                objectId = event.objectId,
                eventType = type,
                payload = payload,
                occurredAt = event.occurredAt,
                eventId = event.eventId,
            ),
        )
    }

    override fun read(query: EventQuery, from: Instant, until: Instant, size: Int, cursor: EventCursor?): EventPage {
        validatePageRequest(from, until, size)

        val lastSeen = cursor?.let {
            if (it.occurredAt !in from..<until) {
                throw ValidationException("Invalid event cursor")
            }
            UserActionPosition(it.occurredAt, it.eventId)
        }
        val before = lastSeen ?: UserActionPosition.startOf(until)
        val latestDay = EventBuckets.date(lastSeen?.occurredAt ?: until.minusMillis(1))

        val events = readNewest(query, from, before, latestDay, limit = size + 1)
        if (events.size <= size) return EventPage(events, nextCursor = null)

        val page = events.take(size)
        val last = page.last()
        return EventPage(page, EventCursor(last.occurredAt, last.eventId))
    }

    private fun validatePageRequest(from: Instant, until: Instant, size: Int) {
        if (from >= until || Duration.between(from, until) > MAX_PERIOD || size !in 1..MAX_SIZE) {
            throw ValidationException("Expected from < until, period <= 31 days and size between 1 and 100")
        }
        if (from != from.truncatedTo(ChronoUnit.MILLIS) || until != until.truncatedTo(ChronoUnit.MILLIS)) {
            throw ValidationException("Event period must use millisecond precision")
        }
    }

    private fun readNewest(
        query: EventQuery,
        from: Instant,
        before: UserActionPosition,
        latestDay: LocalDate,
        limit: Int,
    ): List<StoredUserAction> {
        val start = UserActionPosition.startOf(from)
        val earliestDay = EventBuckets.date(from)

        val buckets = when (query) {
            is EventQuery.ByObject -> listOf(EventBuckets.hash(query.objectId))
            else -> (0 until EventBuckets.COUNT).toList()
        }

        val events = mutableListOf<StoredUserAction>()
        var date = latestDay

        while (date >= earliestDay && events.size < limit) {
            val remaining = limit - events.size

            val day = buckets.flatMap { bucket ->
                when (query) {
                    is EventQuery.ByUser -> dao.findByUser(
                        query.userId,
                        date,
                        bucket,
                        start,
                        before,
                        remaining
                    )
                    is EventQuery.ByObject -> dao.findByObject(
                        query.objectType,
                        query.objectId,
                        date,
                        bucket,
                        start,
                        before,
                        remaining
                    )
                    is EventQuery.ByType -> dao.findByType(
                        query.eventType,
                        date,
                        bucket,
                        start,
                        before,
                        remaining
                    )
                }
            }

            events.addAll(day.sortedWith(NEWEST_FIRST).take(remaining))
            date = date.minusDays(1)
        }

        return events
    }

    companion object {
        val NEWEST_FIRST: Comparator<StoredUserAction> = compareByDescending { UserActionPosition.of(it) }
        private val MAX_PERIOD: Duration = Duration.ofDays(31)
        private const val MAX_SIZE = 100
    }
}
