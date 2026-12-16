package ru.itmo.delivery.orders.internal

import org.springframework.context.ApplicationEventPublisher
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional
import ru.itmo.delivery.orders.api.events.OrderChanged
import ru.itmo.delivery.orders.internal.adapters.outbound.dao.OrdersDAO
import ru.itmo.delivery.users.api.Users
import java.util.UUID

@Component
class CourierAssigner(
    private val dao: OrdersDAO,
    private val users: Users,
    private val events: ApplicationEventPublisher,
) {
    @Transactional
    fun assignOne(couriers: Collection<UUID>): Boolean {
        val (before, after) = dao.assignFreeCourier(couriers) ?: return false
        users.assignActiveOrder(checkNotNull(after.courierId), after.id)
        events.publishEvent(OrderChanged(before, after, entry = null))
        return true
    }
}
