package ru.itmo.delivery.graph.internal.models

import ru.itmo.delivery.events.api.models.EventObjectType
import java.util.UUID

data class VertexKey(val type: EventObjectType, val id: UUID) {
    val externalId: String get() = "${type.name.lowercase()}:$id"

    val label: String
        get() = when (type) {
            EventObjectType.USER -> "User"
            EventObjectType.RESTAURANT -> "Restaurant"
            EventObjectType.MENU_ITEM -> "MenuItem"
            EventObjectType.ORDER -> "Order"
        }
}

data class Dependency(val from: String, val to: String)

data class GraphVertex(
    val key: VertexKey,
    val version: Long,
    val properties: Map<String, Any>,
    val edges: List<GraphEdge> = emptyList(),
)

data class GraphEdge(
    val label: String,
    val from: VertexKey,
    val to: VertexKey,
    val properties: Map<String, Any>,
) {
    val externalId: String get() = "$label:${from.externalId}:${to.externalId}"
}
