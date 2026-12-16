package ru.itmo.delivery.menu.internal.adapters.outbound.dao

import ru.itmo.delivery.menu.api.models.MenuItem
import ru.itmo.delivery.menu.api.models.MenuItemPatch
import ru.itmo.delivery.menu.api.models.OrderMenuItem
import java.util.UUID

interface MenuDAO {
    fun findAfter(after: UUID?, limit: Int): List<MenuItem>

    fun getAll(ids: Collection<UUID>): Map<UUID, MenuItem>

    fun save(item: MenuItem): MenuItem

    fun updateActive(restaurantId: UUID, menuItemId: UUID, patch: MenuItemPatch): MenuItem?

    fun findActive(restaurantId: UUID, menuItemId: UUID): MenuItem?

    fun findAll(restaurantId: UUID, onlyAvailable: Boolean): List<MenuItem>

    fun findForOrder(menuItemIds: Collection<UUID>): List<OrderMenuItem>

    fun archive(restaurantId: UUID, menuItemId: UUID): MenuItem?
}
