package ru.itmo.delivery.restaurants.internal.adapters.inbound.events

import org.springframework.modulith.events.ApplicationModuleListener
import org.springframework.stereotype.Component
import ru.itmo.delivery.events.api.EventJournal
import ru.itmo.delivery.events.api.models.EventType
import ru.itmo.delivery.restaurants.api.events.RestaurantCreatedPayload
import ru.itmo.delivery.restaurants.api.events.RestaurantUpdatedPayload
import ru.itmo.delivery.restaurants.api.models.Restaurant
import ru.itmo.delivery.shared.events.EntityChanged

@Component
class RestaurantActionsListener(
    private val journal: EventJournal,
) {
    @ApplicationModuleListener(id = "scylla-restaurant-changed")
    fun on(event: EntityChanged<Restaurant>) {
        val before = event.before
        val after = event.after
        if (before == null) {
            journal.append(event, EventType.RESTAURANT_CREATED, RestaurantCreatedPayload(after.name))
        } else {
            journal.append(event, EventType.RESTAURANT_UPDATED, RestaurantUpdatedPayload(before.name, after.name))
        }
    }
}
