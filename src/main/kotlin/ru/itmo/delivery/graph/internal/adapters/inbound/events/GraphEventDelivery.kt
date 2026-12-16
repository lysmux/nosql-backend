package ru.itmo.delivery.graph.internal.adapters.inbound.events

import org.springframework.modulith.events.ApplicationModuleListener
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Propagation
import ru.itmo.delivery.graph.internal.GraphProjectionService
import ru.itmo.delivery.graph.internal.models.toVertex
import ru.itmo.delivery.menu.api.models.MenuItem
import ru.itmo.delivery.orders.api.events.OrderChanged
import ru.itmo.delivery.restaurants.api.models.Restaurant
import ru.itmo.delivery.shared.events.EntityChanged
import ru.itmo.delivery.users.api.models.User

@Component
class GraphEventDelivery(
    private val projection: GraphProjectionService,
) {
    @ApplicationModuleListener(id = "graph-user-changed", propagation = Propagation.NOT_SUPPORTED)
    fun onUser(event: EntityChanged<User>) = projection.project(event.after.toVertex())

    @ApplicationModuleListener(id = "graph-restaurant-changed", propagation = Propagation.NOT_SUPPORTED)
    fun onRestaurant(event: EntityChanged<Restaurant>) = projection.project(event.after.toVertex())

    @ApplicationModuleListener(id = "graph-menu-item-changed", propagation = Propagation.NOT_SUPPORTED)
    fun onMenuItem(event: EntityChanged<MenuItem>) = projection.project(event.after.toVertex())

    @ApplicationModuleListener(id = "graph-order-changed", propagation = Propagation.NOT_SUPPORTED)
    fun onOrder(event: OrderChanged) = projection.project(event.change.after.toVertex())
}
