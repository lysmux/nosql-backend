package ru.itmo.delivery.orders.internal.adapters.outbound.dao

import ru.itmo.delivery.orders.api.models.Order
import ru.itmo.delivery.orders.api.models.OrderDetails
import ru.itmo.delivery.orders.api.models.OrderFilter
import ru.itmo.delivery.orders.api.models.OrderScope
import ru.itmo.delivery.orders.api.models.OrderSort
import ru.itmo.delivery.orders.api.models.StatusHistoryEntry
import ru.itmo.delivery.shared.models.Paged
import java.util.UUID

data class CourierAssignment(val before: Order, val after: Order)

interface OrdersDAO {
    fun findAfter(after: UUID?, limit: Int): List<Order>

    fun save(details: OrderDetails): Order

    fun findDetails(orderId: UUID): OrderDetails?

    fun applyTransition(orderId: UUID, entry: StatusHistoryEntry): Order?

    fun assignFreeCourier(couriers: Collection<UUID>): CourierAssignment?

    fun existsActiveByCourier(courierId: UUID): Boolean

    fun findPage(
        scope: OrderScope,
        requesterId: UUID,
        restaurantIds: Collection<UUID>?,
        page: Int,
        size: Int,
        filter: OrderFilter,
        sort: OrderSort,
    ): Paged<Order>
}
