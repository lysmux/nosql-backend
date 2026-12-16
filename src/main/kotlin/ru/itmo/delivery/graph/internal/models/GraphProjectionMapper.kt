package ru.itmo.delivery.graph.internal.models

import ru.itmo.delivery.events.api.models.EventObjectType
import ru.itmo.delivery.menu.api.models.MenuItem
import ru.itmo.delivery.orders.api.models.Order
import ru.itmo.delivery.orders.api.models.OrderItem
import ru.itmo.delivery.orders.api.models.OrderStatus
import ru.itmo.delivery.restaurants.api.models.Restaurant
import ru.itmo.delivery.users.api.models.User

fun User.toVertex() = GraphVertex(
    key = VertexKey(EventObjectType.USER, id),
    version = version,
    properties = mapOf("name" to name, "courierModeEnabled" to courierModeEnabled),
)

fun MenuItem.toVertex() = GraphVertex(
    key = VertexKey(EventObjectType.MENU_ITEM, id),
    version = version,
    properties = mapOf("name" to name, "available" to available, "archived" to archived),
)

fun Restaurant.toVertex(): GraphVertex {
    val restaurant = VertexKey(EventObjectType.RESTAURANT, id)
    val owner = VertexKey(EventObjectType.USER, ownerId)
    return GraphVertex(
        key = restaurant,
        version = version,
        properties = mapOf("name" to name),
        edges = listOf(GraphEdge("OPERATED_BY", restaurant, owner, mapOf("since" to createdAt.toEpochMilli()))),
    )
}

fun Order.toVertex(): GraphVertex {
    val order = VertexKey(EventObjectType.ORDER, id)
    val created = createdAt.toEpochMilli()
    return GraphVertex(
        key = order,
        version = version,
        properties = mapOf("status" to status.name, "createdAt" to created),
        edges = buildList {
            items.forEach { add(it.toEdge(order)) }
            if (status == OrderStatus.DELIVERED || status == OrderStatus.CANCELLED) return@buildList

            val buyer = VertexKey(EventObjectType.USER, userId)
            add(GraphEdge("AWAITS", buyer, order, mapOf("since" to created)))
            dependency(order)?.let { add(it) }
        },
    )
}

private fun Order.dependency(order: VertexKey): GraphEdge? {
    val properties = mapOf("status" to status.name)
    return when (status) {
        OrderStatus.CREATED, OrderStatus.COOKING -> {
            val restaurant = VertexKey(EventObjectType.RESTAURANT, restaurantId)
            GraphEdge("NEEDS_PREPARATION", order, restaurant, properties)
        }

        OrderStatus.READY, OrderStatus.IN_DELIVERY -> courierId?.let {
            GraphEdge("NEEDS_COURIER", order, VertexKey(EventObjectType.USER, it), properties)
        }

        OrderStatus.DELIVERED, OrderStatus.CANCELLED -> null
    }
}

private fun OrderItem.toEdge(order: VertexKey) = GraphEdge(
    label = "CONTAINS",
    from = order,
    to = VertexKey(EventObjectType.MENU_ITEM, menuItemId),
    properties = mapOf("quantity" to quantity, "unitPrice" to unitPrice.toPlainString()),
)
