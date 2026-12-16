package ru.itmo.delivery.restaurants.internal

import org.springframework.stereotype.Component
import org.springframework.transaction.event.TransactionalEventListener
import ru.itmo.delivery.restaurants.api.models.Restaurant
import ru.itmo.delivery.restaurants.internal.adapters.outbound.cache.RestaurantCatalogCache
import ru.itmo.delivery.shared.events.EntityChanged

@Component
class RestaurantCatalogInvalidation(
    private val cache: RestaurantCatalogCache,
) {
    @Suppress("UnusedParameter")
    @TransactionalEventListener(fallbackExecution = true)
    fun onRestaurantChanged(event: EntityChanged<Restaurant>) {
        cache.invalidate()
    }
}
