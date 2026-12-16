package ru.itmo.delivery.graph.internal.adapters.outbound.dao.impl

import org.apache.tinkerpop.gremlin.process.traversal.P.within
import org.apache.tinkerpop.gremlin.process.traversal.dsl.graph.GraphTraversalSource
import org.apache.tinkerpop.gremlin.structure.Edge
import org.apache.tinkerpop.gremlin.structure.T
import org.apache.tinkerpop.gremlin.structure.Vertex
import ru.itmo.delivery.graph.internal.models.GraphEdge
import ru.itmo.delivery.graph.internal.models.VertexKey
import org.apache.tinkerpop.gremlin.process.traversal.dsl.graph.`__` as Gremlin

internal const val EXTERNAL_ID = "externalId"
internal const val SOURCE_VERSION = "sourceVersion"

internal fun GraphTraversalSource.findVertices(keys: Set<VertexKey>): Map<VertexKey, StoredVertex> {
    val byId = keys.associateBy { it.externalId }
    return V().has(EXTERNAL_ID, within(byId.keys))
        .elementMap<Any>()
        .toList()
        .associate { properties ->
            val key = byId.getValue(properties.getValue(EXTERNAL_ID) as String)
            key to StoredVertex(properties)
        }
}

internal fun GraphTraversalSource.findEdges(ids: List<Any>): Map<Any, List<StoredEdge>> {
    if (ids.isEmpty()) return emptyMap()

    return V(*ids.toTypedArray())
        .`as`("owner")
        .union(Gremlin.outE("CONTAINS", "NEEDS_PREPARATION", "NEEDS_COURIER", "OPERATED_BY"), Gremlin.inE("AWAITS"))
        .project<Any>("ownerId", "id", "label", "from", "to", "properties")
        .by(Gremlin.select<Edge, Vertex>("owner").id())
        .by(Gremlin.id<Edge>().asString())
        .by(T.label)
        .by(Gremlin.outV().id())
        .by(Gremlin.inV().id())
        .by(Gremlin.valueMap<Edge, Any>())
        .toList()
        .map(::StoredEdge)
        .groupBy(StoredEdge::ownerId)
}

internal class StoredVertex(val properties: Map<Any, Any>) {
    val id = properties.getValue(T.id)
    val version = properties[SOURCE_VERSION] as? Long
}

internal class StoredEdge(row: Map<String, Any>) {
    val ownerId: Any by row
    val id: String by row
    val properties: Map<*, *> by row
    private val label: String by row
    private val from: Any by row
    private val to: Any by row

    val externalId: String? get() = properties[EXTERNAL_ID] as? String

    fun matches(edge: GraphEdge, vertices: Map<VertexKey, StoredVertex>): Boolean =
        label == edge.label && from == vertices[edge.from]?.id && to == vertices[edge.to]?.id
}
