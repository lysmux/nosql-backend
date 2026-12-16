package ru.itmo.delivery.menu.internal

import org.springframework.stereotype.Component
import org.springframework.transaction.event.TransactionalEventListener
import ru.itmo.delivery.menu.api.models.MenuItem
import ru.itmo.delivery.menu.internal.adapters.outbound.cache.MenuCache
import ru.itmo.delivery.shared.events.EntityChanged

@Component
class MenuCacheInvalidation(
    private val cache: MenuCache,
) {
    @TransactionalEventListener(fallbackExecution = true)
    fun onMenuItemChanged(event: EntityChanged<MenuItem>) {
        cache.invalidate(event.after.restaurantId)
    }
}
