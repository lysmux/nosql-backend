package ru.itmo.delivery.graph.internal

import org.springframework.stereotype.Service
import ru.itmo.delivery.events.api.models.EventObjectType
import ru.itmo.delivery.graph.internal.adapters.outbound.dao.GraphWriter
import ru.itmo.delivery.graph.internal.models.GraphVertex
import ru.itmo.delivery.graph.internal.models.toVertex
import ru.itmo.delivery.menu.api.Menu
import ru.itmo.delivery.restaurants.api.Restaurants
import ru.itmo.delivery.shared.exceptions.ServiceUnavailableException
import ru.itmo.delivery.users.api.Users
import java.util.UUID

@Service
class GraphProjectionService(
    private val writer: GraphWriter,
    private val users: Users,
    private val restaurants: Restaurants,
    private val menu: Menu,
) {
    fun project(vertex: GraphVertex) = project(listOf(vertex))

    fun project(vertices: List<GraphVertex>) {
        val missing = writer.upsert(vertices)
        if (missing.isEmpty()) return

        if (vertices.any { it.key in missing }) {
            throw ServiceUnavailableException("Projected vertex is not yet visible in JanusGraph")
        }

        for ((type, keys) in missing.groupBy { it.type }) {
            project(loadDependencies(type, keys.map { it.id }))
        }
        if (writer.upsert(vertices).isNotEmpty()) {
            throw ServiceUnavailableException("Unresolved graph dependencies")
        }
    }

    private fun loadDependencies(type: EventObjectType, ids: List<UUID>): List<GraphVertex> {
        val vertices = when (type) {
            EventObjectType.USER -> users.getAll(ids).values.map { it.toVertex() }
            EventObjectType.RESTAURANT -> restaurants.getAll(ids).values.map { it.toVertex() }
            EventObjectType.MENU_ITEM -> menu.getAll(ids).values.map { it.toVertex() }
            else -> throw ServiceUnavailableException("Unexpected $type dependency")
        }
        if (vertices.size != ids.size) throw ServiceUnavailableException("Missing $type references")
        return vertices
    }
}
