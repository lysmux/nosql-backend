package ru.itmo.delivery.graph.internal

import org.springframework.stereotype.Service
import ru.itmo.delivery.events.api.models.EventObjectType
import ru.itmo.delivery.graph.api.GraphSync
import ru.itmo.delivery.graph.api.GraphSyncResult
import ru.itmo.delivery.graph.internal.models.GraphVertex
import ru.itmo.delivery.graph.internal.models.toVertex
import ru.itmo.delivery.menu.api.Menu
import ru.itmo.delivery.orders.api.Orders
import ru.itmo.delivery.restaurants.api.Restaurants
import ru.itmo.delivery.shared.exceptions.ValidationException
import ru.itmo.delivery.users.api.Users
import java.util.UUID
import kotlin.time.TimeSource

@Service
class GraphImporter(
    private val users: Users,
    private val restaurants: Restaurants,
    private val menu: Menu,
    private val orders: Orders,
    private val projection: GraphProjectionService,
    private val metrics: GraphImportMetrics,
) : GraphSync {
    override fun synchronize(batchSize: Int): GraphSyncResult {
        if (batchSize !in 1..MAX_BATCH_SIZE) {
            throw ValidationException("Expected batchSize between 1 and $MAX_BATCH_SIZE")
        }
        return metrics.measure(batchSize) { importAll(batchSize) }
    }

    private fun importAll(batchSize: Int): GraphSyncResult {
        val started = TimeSource.Monotonic.markNow()
        var vertices = 0L
        var edges = 0L
        var batches = 0L
        for (type in IMPORT_ORDER) {
            var after: UUID? = null
            do {
                val page = findAfter(type, after, batchSize)
                if (page.isEmpty()) break

                metrics.measurePage(type) { projection.project(page) }

                after = page.last().key.id
                vertices += page.size
                edges += page.sumOf { it.edges.size }
                batches++
            } while (page.size == batchSize)
        }
        return GraphSyncResult(vertices, edges, batches, started.elapsedNow().inWholeMilliseconds)
    }

    private fun findAfter(type: EventObjectType, after: UUID?, limit: Int): List<GraphVertex> = when (type) {
        EventObjectType.USER -> users.findAfter(after, limit).map { it.toVertex() }
        EventObjectType.RESTAURANT -> restaurants.findAfter(after, limit).map { it.toVertex() }
        EventObjectType.MENU_ITEM -> menu.findAfter(after, limit).map { it.toVertex() }
        EventObjectType.ORDER -> orders.findAfter(after, limit).map { it.toVertex() }
    }

    private companion object {
        const val MAX_BATCH_SIZE = 500
        val IMPORT_ORDER = listOf(
            EventObjectType.USER,
            EventObjectType.RESTAURANT,
            EventObjectType.MENU_ITEM,
            EventObjectType.ORDER,
        )
    }
}
