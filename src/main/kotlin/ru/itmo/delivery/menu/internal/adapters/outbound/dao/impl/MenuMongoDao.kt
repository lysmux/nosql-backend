package ru.itmo.delivery.menu.internal.adapters.outbound.dao.impl

import org.springframework.data.domain.Sort
import org.springframework.data.mongodb.core.FindAndModifyOptions
import org.springframework.data.mongodb.core.MongoTemplate
import org.springframework.data.mongodb.core.query.Criteria
import org.springframework.data.mongodb.core.query.Query
import org.springframework.stereotype.Repository
import ru.itmo.delivery.menu.api.models.MenuItem
import ru.itmo.delivery.menu.api.models.MenuItemPatch
import ru.itmo.delivery.menu.api.models.OrderMenuItem
import ru.itmo.delivery.menu.internal.adapters.outbound.dao.MenuDAO
import ru.itmo.delivery.shared.mongo.afterId
import ru.itmo.delivery.shared.mongo.byIds
import ru.itmo.delivery.shared.mongo.entityUpdate
import java.util.UUID

@Repository
class MenuMongoDao(
    private val template: MongoTemplate,
) : MenuDAO {
    override fun findAfter(after: UUID?, limit: Int): List<MenuItem> =
        template.find(afterId(after, limit), MenuItemDocument::class.java).map { it.toMenuItem() }

    override fun getAll(ids: Collection<UUID>): Map<UUID, MenuItem> =
        template.find(byIds(ids), MenuItemDocument::class.java).associate { it.id to it.toMenuItem() }

    override fun save(item: MenuItem): MenuItem =
        template.save(
            MenuItemDocument(
                restaurantId = item.restaurantId,
                name = item.name,
                description = item.description,
                price = item.price,
                available = item.available,
                archived = false,
            ).apply { initialize(item) },
        ).toMenuItem()

    override fun updateActive(restaurantId: UUID, menuItemId: UUID, patch: MenuItemPatch): MenuItem? {
        val update = entityUpdate()
        patch.name?.let { update.set("name", it) }
        if (patch.descriptionPresent) update.set("description", patch.description)
        patch.price?.let { update.set("price", it) }
        patch.available?.let { update.set("available", it) }

        return template.findAndModify(
            active(restaurantId, menuItemId),
            update,
            FindAndModifyOptions.options().returnNew(true),
            MenuItemDocument::class.java,
        )?.toMenuItem()
    }

    override fun findActive(restaurantId: UUID, menuItemId: UUID): MenuItem? =
        template.findOne(active(restaurantId, menuItemId), MenuItemDocument::class.java)?.toMenuItem()

    override fun findAll(restaurantId: UUID, onlyAvailable: Boolean): List<MenuItem> {
        val listed = Criteria.where("restaurantId").`is`(restaurantId).and("archived").`is`(false)
        if (onlyAvailable) listed.and("available").`is`(true)

        return template.find(
            Query(listed).with(Sort.by(Sort.Direction.ASC, "name", "_id")),
            MenuItemDocument::class.java,
        ).map { it.toMenuItem() }
    }

    override fun findForOrder(menuItemIds: Collection<UUID>): List<OrderMenuItem> =
        getAll(menuItemIds).values.map {
            OrderMenuItem(
                menuItemId = it.id,
                restaurantId = it.restaurantId,
                name = it.name,
                price = it.price,
                available = it.available,
                archived = it.archived,
            )
        }

    override fun archive(restaurantId: UUID, menuItemId: UUID): MenuItem? =
        template.findAndModify(
            active(restaurantId, menuItemId),
            entityUpdate().set("archived", true),
            FindAndModifyOptions.options().returnNew(true),
            MenuItemDocument::class.java,
        )?.toMenuItem()

    private fun active(restaurantId: UUID, menuItemId: UUID) = Query(
        Criteria.where("restaurantId").`is`(restaurantId)
            .and("_id").`is`(menuItemId)
            .and("archived").`is`(false),
    )

    private fun MenuItemDocument.toMenuItem() = restore(
        MenuItem(
            restaurantId = restaurantId,
            name = name,
            description = description,
            price = price,
            available = available,
            archived = archived,
        ),
    )
}
