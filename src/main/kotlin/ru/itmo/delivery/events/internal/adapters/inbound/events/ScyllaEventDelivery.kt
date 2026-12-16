package ru.itmo.delivery.events.internal.adapters.inbound.events

import org.springframework.modulith.events.ApplicationModuleListener
import org.springframework.stereotype.Component
import ru.itmo.delivery.events.api.models.UserAction
import ru.itmo.delivery.events.internal.adapters.outbound.dao.EventJournalDAO

@Component
class ScyllaEventDelivery(
    private val dao: EventJournalDAO,
) {
    @ApplicationModuleListener(id = "scylla-event-delivery")
    fun deliver(event: UserAction<*>) = dao.append(event)
}
