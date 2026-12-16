package ru.itmo.delivery.menu.internal.adapters.inbound.events

import org.springframework.modulith.events.ApplicationModuleListener
import org.springframework.stereotype.Component
import ru.itmo.delivery.events.api.EventJournal
import ru.itmo.delivery.events.api.models.EventType
import ru.itmo.delivery.menu.api.events.MenuItemArchivedPayload
import ru.itmo.delivery.menu.api.events.MenuItemCreatedPayload
import ru.itmo.delivery.menu.api.events.MenuItemUpdatedPayload
import ru.itmo.delivery.menu.api.models.MenuItem
import ru.itmo.delivery.shared.events.EntityChanged

@Component
class MenuItemActionsListener(
    private val journal: EventJournal,
) {
    @ApplicationModuleListener(id = "scylla-menu-item-changed")
    fun on(event: EntityChanged<MenuItem>) {
        val before = event.before
        val after = event.after
        when {
            before == null -> journal.append(
                event,
                EventType.MENU_ITEM_CREATED,
                MenuItemCreatedPayload(after.restaurantId, after.name, after.price),
            )

            !before.archived && after.archived -> journal.append(
                event,
                EventType.MENU_ITEM_ARCHIVED,
                MenuItemArchivedPayload(after.restaurantId),
            )

            else -> journal.append(
                event,
                EventType.MENU_ITEM_UPDATED,
                MenuItemUpdatedPayload(
                    restaurantId = after.restaurantId,
                    oldName = before.name,
                    newName = after.name,
                    oldPrice = before.price,
                    newPrice = after.price,
                    oldAvailable = before.available,
                    newAvailable = after.available,
                    oldDescription = before.description,
                    newDescription = after.description,
                ),
            )
        }
    }
}
