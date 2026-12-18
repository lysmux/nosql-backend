package ru.itmo.delivery.graph.internal.adapters.outbound.dao.impl

import org.apache.tinkerpop.gremlin.process.traversal.dsl.graph.GraphTraversal
import org.apache.tinkerpop.gremlin.process.traversal.dsl.graph.GraphTraversalSource
import org.apache.tinkerpop.gremlin.structure.Vertex
import org.springframework.context.annotation.Lazy
import org.springframework.stereotype.Component
import ru.itmo.delivery.events.api.models.EventObjectType
import ru.itmo.delivery.graph.internal.models.GraphEdge
import ru.itmo.delivery.graph.internal.models.GraphVertex
import ru.itmo.delivery.graph.internal.models.VertexKey
import org.apache.tinkerpop.gremlin.process.traversal.dsl.graph.`__` as Gremlin

@Component
class GraphBatchWriter(
    @Lazy private val g: GraphTraversalSource,
) {
    fun write(batch: List<GraphVertex>): Set<VertexKey> {
        val keys = batch.mapTo(mutableSetOf()) { it.key }
        val stored = g.findVertices(keys + batch.references())
        val pending = batch.filter { vertex ->
            val version = stored[vertex.key]?.version
            version == null || version <= vertex.version
        }

        val missing = pending.references() - keys - stored.keys
        if (missing.isNotEmpty()) return missing

        val ownerIds = pending.filter { it.key.type in EDGE_OWNERS }.mapNotNull { stored[it.key]?.id }
        val edges = g.findEdges(ownerIds)
        val changes = pending.mapNotNull { vertex ->
            val current = stored[vertex.key]
            val links = edgeChanges(vertex.edges, edges[current?.id].orEmpty(), stored)
            vertexChange(vertex, current, links)
        }
        if (changes.isNotEmpty()) applyChanges(changes)
        return emptySet()
    }

    private fun List<GraphVertex>.references(): Set<VertexKey> = buildSet {
        for (vertex in this@references) {
            for (edge in vertex.edges) {
                add(edge.from)
                add(edge.to)
            }
        }
    }

    private fun vertexChange(
        vertex: GraphVertex,
        current: StoredVertex?,
        edges: List<GraphTraversal<*, *>>,
    ): VertexChange? {
        val properties = vertex.properties.changedFrom(current?.properties)
        if (current?.version == vertex.version && properties.isEmpty() && edges.isEmpty()) return null

        val update = if (current == null) {
            Gremlin.addV<Any>(vertex.key.label).property(EXTERNAL_ID, vertex.key.externalId)
        } else {
            Gremlin.V<Any>(current.id)
        }
        update.property(properties).property(SOURCE_VERSION, vertex.version)
        return VertexChange(current, update, edges)
    }

    private fun edgeChanges(
        edges: List<GraphEdge>,
        current: List<StoredEdge>,
        stored: Map<VertexKey, StoredVertex>,
    ): List<GraphTraversal<*, *>> = buildList {
        val remaining = edges.associateByTo(mutableMapOf()) { it.externalId }
        for (edge in current) {
            val expected = remaining[edge.externalId]
            if (expected == null || !edge.matches(expected, stored)) {
                add(Gremlin.E<Any>(edge.id).drop())
                continue
            }

            remaining.remove(expected.externalId)
            val properties = expected.properties.changedFrom(edge.properties)
            val removeAction = "action" in edge.properties && "status" in expected.properties
            if (properties.isNotEmpty() || removeAction) {
                val update = Gremlin.E<Any>(edge.id).property(properties)
                add(if (removeAction) update.properties<Any>("action").drop() else update)
            }
        }

        for (edge in remaining.values) {
            val create = vertex(edge.from, stored).addE(edge.label).to(vertex(edge.to, stored))
            add(create.property(edge.properties + (EXTERNAL_ID to edge.externalId)))
        }
    }

    private fun vertex(key: VertexKey, stored: Map<VertexKey, StoredVertex>): GraphTraversal<Any, Vertex> {
        val current = stored[key] ?: return Gremlin.V<Any>().has(EXTERNAL_ID, key.externalId)
        return Gremlin.V<Any>(current.id)
    }

    private fun Map<String, Any>.changedFrom(current: Map<*, *>?) =
        filterTo(mutableMapOf<Any, Any>()) { (key, value) -> current?.get(key) != value }

    private fun StoredVertex.versionCheck(): GraphTraversal<Any, Vertex> {
        val vertex = Gremlin.V<Any>(id)
        return if (version == null) vertex.hasNot(SOURCE_VERSION) else vertex.has(SOURCE_VERSION, version)
    }

    private fun applyChanges(changes: List<VertexChange>) {
        val write = g.inject(0)
        for (change in changes) {
            if (change.current != null) write.filter(change.current.versionCheck())
        }
        for (change in changes) write.sideEffect(change.vertex)
        for (change in changes) {
            for (edge in change.edges) write.sideEffect(edge)
        }

        if (!write.hasNext()) throw ConcurrentModificationException("Graph changed during projection")
    }

    private data class VertexChange(
        val current: StoredVertex?,
        val vertex: GraphTraversal<*, *>,
        val edges: List<GraphTraversal<*, *>>,
    )

    private companion object {
        val EDGE_OWNERS = setOf(EventObjectType.ORDER, EventObjectType.RESTAURANT)
    }
}
