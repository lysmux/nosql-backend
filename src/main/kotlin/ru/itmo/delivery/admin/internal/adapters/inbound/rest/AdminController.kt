package ru.itmo.delivery.admin.internal.adapters.inbound.rest

import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.RestController
import ru.itmo.delivery.entrypoint.api.AdminApi
import ru.itmo.delivery.entrypoint.api.model.EventPageDto
import ru.itmo.delivery.entrypoint.api.model.GraphCycleDto
import ru.itmo.delivery.entrypoint.api.model.GraphSyncResultDto
import ru.itmo.delivery.entrypoint.api.model.ScyllaConsistencyDto
import ru.itmo.delivery.entrypoint.api.model.ScyllaConsistencySettingsDto
import ru.itmo.delivery.entrypoint.api.model.UserDto
import ru.itmo.delivery.entrypoint.api.model.UserPageDto
import ru.itmo.delivery.entrypoint.api.model.VertexBetweennessDto
import ru.itmo.delivery.events.api.EventJournal
import ru.itmo.delivery.events.api.models.EventObjectType
import ru.itmo.delivery.events.api.models.EventQuery
import ru.itmo.delivery.events.api.models.EventType
import ru.itmo.delivery.graph.api.GraphAnalytics
import ru.itmo.delivery.graph.api.GraphSync
import ru.itmo.delivery.settings.api.ScyllaConsistency
import ru.itmo.delivery.settings.api.ScyllaConsistencySettings
import ru.itmo.delivery.shared.exceptions.ValidationException
import ru.itmo.delivery.users.api.Users
import ru.itmo.delivery.users.api.exceptions.UserNotFoundException
import ru.itmo.delivery.users.api.models.User
import java.time.Instant
import java.util.UUID

@RestController
class AdminController(
    private val journal: EventJournal,
    private val users: Users,
    private val scyllaConsistencySettings: ScyllaConsistencySettings,
    private val userCursors: UserCursorCodec,
    private val eventCursors: EventCursorCodec,
    private val graph: GraphSync,
    private val graphAnalytics: GraphAnalytics,
) : AdminApi {
    override fun graphSync(batchSize: Int): ResponseEntity<GraphSyncResultDto> {
        val result = graph.synchronize(batchSize)
        return ResponseEntity.ok(
            GraphSyncResultDto(
                verticesProcessed = result.verticesProcessed,
                edgesProcessed = result.edgesProcessed,
                batches = result.batches,
                elapsedMillis = result.elapsedMillis,
            ),
        )
    }

    override fun graphCycles(maxLength: Int): ResponseEntity<List<GraphCycleDto>> =
        ResponseEntity.ok(graphAnalytics.cycles(maxLength).map { GraphCycleDto(it.length, it.path) })

    override fun graphBetweenness(limit: Int): ResponseEntity<List<VertexBetweennessDto>> =
        ResponseEntity.ok(graphAnalytics.betweenness(limit).map { VertexBetweennessDto(it.externalId, it.score) })

    override fun usersList(size: Int, cursor: String?, query: String?): ResponseEntity<UserPageDto> {
        val result = users.list(size, cursor?.let(userCursors::decode), query)
        return ResponseEntity.ok(
            UserPageDto(
                result.items.map { it.toDto() },
                result.nextCursor?.let(userCursors::encode),
            ),
        )
    }

    override fun usersRead(userId: UUID): ResponseEntity<UserDto> {
        val user = users.get(userId) ?: throw UserNotFoundException(userId)
        return ResponseEntity.ok(user.toDto())
    }

    override fun eventsListEventTypes(): ResponseEntity<List<String>> =
        ResponseEntity.ok(EventType.entries.map { it.name })

    override fun eventsListObjectTypes(): ResponseEntity<List<String>> =
        ResponseEntity.ok(EventObjectType.entries.map { it.name })

    override fun eventsByObject(
        objectType: String,
        objectId: UUID,
        from: Instant,
        until: Instant,
        size: Int,
        cursor: String?,
    ): ResponseEntity<EventPageDto> {
        return read(
            EventQuery.ByObject(parseType<EventObjectType>(objectType), objectId),
            from,
            until,
            size,
            cursor,
        )
    }

    override fun eventsByUser(
        userId: UUID,
        from: Instant,
        until: Instant,
        size: Int,
        cursor: String?,
    ): ResponseEntity<EventPageDto> {
        return read(
            EventQuery.ByUser(userId),
            from,
            until,
            size,
            cursor,
        )
    }

    override fun eventsByType(
        eventType: String,
        from: Instant,
        until: Instant,
        size: Int,
        cursor: String?,
    ): ResponseEntity<EventPageDto> {
        return read(
            EventQuery.ByType(parseType<EventType>(eventType)),
            from,
            until,
            size,
            cursor,
        )
    }

    override fun settingsGetScyllaConsistency(): ResponseEntity<ScyllaConsistencySettingsDto> =
        ResponseEntity.ok(scyllaConsistencySettings.getScyllaConsistency().toDto())

    override fun settingsSetScyllaConsistency(
        scyllaConsistencySettingsDto: ScyllaConsistencySettingsDto,
    ): ResponseEntity<ScyllaConsistencySettingsDto> = ResponseEntity.ok(
        scyllaConsistencySettings.setScyllaConsistency(scyllaConsistencySettingsDto.consistency.toDomain()).toDto(),
    )

    private fun User.toDto() = UserDto(
        userId = id,
        name = name,
        email = email,
        courierModeEnabled = courierModeEnabled,
        createdAt = createdAt,
    )

    private fun ScyllaConsistency.toDto() = ScyllaConsistencySettingsDto(
        consistency = ScyllaConsistencyDto.valueOf(name),
    )

    private fun ScyllaConsistencyDto.toDomain() = ScyllaConsistency.valueOf(name)

    private inline fun <reified T : Enum<T>> parseType(value: String): T =
        enumValues<T>().find { it.name == value }
            ?: throw ValidationException("Unsupported ${T::class.simpleName}: $value")

    private fun read(
        query: EventQuery,
        from: Instant,
        until: Instant,
        size: Int,
        cursor: String?,
    ): ResponseEntity<EventPageDto> {
        val page = journal.read(query, from, until, size, cursor?.let(eventCursors::decode))
        return ResponseEntity.ok(
            EventPageDto(
                page.items.map { it.toDto() },
                page.nextCursor?.let(eventCursors::encode),
            ),
        )
    }
}
