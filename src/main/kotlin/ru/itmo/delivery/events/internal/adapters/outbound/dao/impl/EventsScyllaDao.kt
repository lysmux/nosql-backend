package ru.itmo.delivery.events.internal.adapters.outbound.dao.impl

import org.springframework.dao.DataAccessException
import org.springframework.data.cassandra.CassandraConnectionFailureException
import org.springframework.data.cassandra.CassandraInsufficientReplicasAvailableException
import org.springframework.data.cassandra.core.cql.CqlTemplate
import org.springframework.data.cassandra.core.cql.RowMapper
import org.springframework.stereotype.Repository
import ru.itmo.delivery.events.api.models.EventObjectType
import ru.itmo.delivery.events.api.models.EventType
import ru.itmo.delivery.events.api.models.StoredUserAction
import ru.itmo.delivery.events.api.models.UserAction
import ru.itmo.delivery.events.internal.EventBuckets
import ru.itmo.delivery.events.internal.UserActionPosition
import ru.itmo.delivery.events.internal.adapters.outbound.dao.EventJournalDAO
import ru.itmo.delivery.shared.exceptions.ServiceUnavailableException
import tools.jackson.databind.DeserializationFeature
import tools.jackson.databind.JsonNode
import tools.jackson.databind.json.JsonMapper
import java.time.LocalDate
import java.util.UUID

@Repository
class EventsScyllaDao(
    private val cql: CqlTemplate,
    private val json: JsonMapper,
) : EventJournalDAO {
    private val payloadReader = json.readerFor(JsonNode::class.java)
        .with(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS)

    private val eventRowMapper = RowMapper { row, _ ->
        UserAction(
            userId = checkNotNull(row.getUuid("user_id")),
            objectId = checkNotNull(row.getUuid("object_id")),
            eventType = EventType.valueOf(checkNotNull(row.getString("event_type"))),
            payload = row.getString("payload_json")?.let { payloadReader.readValue<JsonNode>(it) },
            occurredAt = checkNotNull(row.getInstant("occurred_at")),
            eventId = checkNotNull(row.getUuid("event_id")),
        )
    }

    override fun append(event: UserAction<*>) {
        val values = arrayOf<Any?>(
            event.eventId, event.occurredAt, event.userId, event.eventType.objectType.name, event.objectId,
            event.eventType.name, event.payload?.let(json::writeValueAsString), EventBuckets.date(event.occurredAt),
            EventBuckets.hash(event.objectId),
        )
        cql.execute(INSERT_EVENT_BATCH) { statement ->
            statement.bind(*values, *values, *values)
        }
    }

    override fun findByUser(
        userId: UUID,
        date: LocalDate,
        bucket: Int,
        start: UserActionPosition,
        before: UserActionPosition,
        limit: Int,
    ): List<StoredUserAction> = read(
        SELECT_BY_USER, date, bucket, start, before, limit, userId,
    )

    override fun findByObject(
        objectType: EventObjectType,
        objectId: UUID,
        date: LocalDate,
        bucket: Int,
        start: UserActionPosition,
        before: UserActionPosition,
        limit: Int,
    ): List<StoredUserAction> = read(
        SELECT_BY_OBJECT, date, bucket, start, before, limit, objectType.name, objectId,
    )

    override fun findByType(
        eventType: EventType,
        date: LocalDate,
        bucket: Int,
        start: UserActionPosition,
        before: UserActionPosition,
        limit: Int,
    ): List<StoredUserAction> = read(
        SELECT_BY_TYPE, date, bucket, start, before, limit, eventType.name,
    )

    private fun read(
        query: String,
        date: LocalDate,
        bucket: Int,
        start: UserActionPosition,
        before: UserActionPosition,
        limit: Int,
        vararg keys: Any,
    ): List<StoredUserAction> = try {
        cql.query(
            query, eventRowMapper, *keys,
            date, bucket, start.occurredAt, start.eventId, before.occurredAt, before.eventId, limit,
        )
    } catch (failure: DataAccessException) {
        when (failure) {
            is CassandraConnectionFailureException, is CassandraInsufficientReplicasAvailableException ->
                throw ServiceUnavailableException("Event journal is unavailable").apply { initCause(failure) }
            else -> throw failure
        }
    }

    private companion object {
        const val SELECT_COLUMNS = "event_id, occurred_at, user_id, object_id, event_type, payload_json"

        const val INSERT_EVENT_BATCH = """
            BEGIN BATCH
                INSERT INTO events_by_user
                    (event_id, occurred_at, user_id, object_type, object_id, event_type, payload_json, event_date, hash_bucket)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?);
                INSERT INTO events_by_object
                    (event_id, occurred_at, user_id, object_type, object_id, event_type, payload_json, event_date, hash_bucket)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?);
                INSERT INTO events_by_type
                    (event_id, occurred_at, user_id, object_type, object_id, event_type, payload_json, event_date, hash_bucket)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?);
            APPLY BATCH
        """

        const val SELECT_BY_USER = """
            SELECT $SELECT_COLUMNS FROM events_by_user
            WHERE user_id = ? AND event_date = ? AND hash_bucket = ?
                AND (occurred_at, event_id) >= (?, ?)
                AND (occurred_at, event_id) < (?, ?)
            LIMIT ?
        """

        const val SELECT_BY_OBJECT = """
            SELECT $SELECT_COLUMNS FROM events_by_object
            WHERE object_type = ? AND object_id = ? AND event_date = ? AND hash_bucket = ?
                AND (occurred_at, event_id) >= (?, ?)
                AND (occurred_at, event_id) < (?, ?)
            LIMIT ?
        """

        const val SELECT_BY_TYPE = """
            SELECT $SELECT_COLUMNS FROM events_by_type
            WHERE event_type = ? AND event_date = ? AND hash_bucket = ?
                AND (occurred_at, event_id) >= (?, ?)
                AND (occurred_at, event_id) < (?, ?)
            LIMIT ?
        """
    }
}
