package ru.itmo.delivery.graph.internal.adapters.outbound.dao

import ru.itmo.delivery.graph.internal.models.GraphVertex
import ru.itmo.delivery.graph.internal.models.VertexKey

interface GraphWriter {
    fun upsert(vertices: List<GraphVertex>): Set<VertexKey>
}
