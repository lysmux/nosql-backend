package ru.itmo.delivery.notifications.internal.adapters.inbound.events

import org.springframework.context.event.EventListener
import org.springframework.stereotype.Component
import ru.itmo.delivery.notifications.internal.NotificationsService
import ru.itmo.delivery.orders.api.events.OrderChanged

@Component
class OrderEventsListener(
    private val notifications: NotificationsService,
) {
    @EventListener
    fun on(event: OrderChanged) {
        val entry = event.entry ?: return
        notifications.createFor(event.change.after, entry)
    }
}
