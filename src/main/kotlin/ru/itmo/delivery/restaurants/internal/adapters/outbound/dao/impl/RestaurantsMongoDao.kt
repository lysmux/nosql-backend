package ru.itmo.delivery.restaurants.internal.adapters.outbound.dao.impl

import org.springframework.data.domain.Sort
import org.springframework.data.mongodb.core.FindAndModifyOptions
import org.springframework.data.mongodb.core.MongoTemplate
import org.springframework.data.mongodb.core.query.Criteria
import org.springframework.data.mongodb.core.query.Query
import org.springframework.stereotype.Repository
import ru.itmo.delivery.restaurants.api.models.Restaurant
import ru.itmo.delivery.restaurants.internal.adapters.outbound.dao.RestaurantsDAO
import ru.itmo.delivery.shared.models.Paged
import ru.itmo.delivery.shared.mongo.afterId
import ru.itmo.delivery.shared.mongo.byIds
import ru.itmo.delivery.shared.mongo.entityUpdate
import java.util.UUID

@Repository
class RestaurantsMongoDao(
    private val template: MongoTemplate,
) : RestaurantsDAO {
    private val catalogOrder = Sort.by(Sort.Direction.ASC, "name", "_id")

    override fun findAfter(after: UUID?, limit: Int): List<Restaurant> =
        template.find(afterId(after, limit), RestaurantDocument::class.java).map { it.toDomain() }

    override fun getAll(ids: Collection<UUID>): Map<UUID, Restaurant> =
        template.find(byIds(ids), RestaurantDocument::class.java).associate { it.id to it.toDomain() }

    override fun save(restaurant: Restaurant): Restaurant =
        template.save(
            RestaurantDocument(
                ownerId = restaurant.ownerId,
                name = restaurant.name,
            ).apply { initialize(restaurant) },
        ).toDomain()

    override fun get(id: UUID): Restaurant? =
        template.findById(id, RestaurantDocument::class.java)?.toDomain()

    override fun findPage(ownerId: UUID?, page: Int, size: Int): Paged<Restaurant> {
        val filter = ownerId?.let { Criteria.where("ownerId").`is`(it) } ?: Criteria()
        val total = template.count(Query(filter), RestaurantDocument::class.java)

        val items = template.find(
            Query(filter).with(catalogOrder).skip(page.toLong() * size).limit(size),
            RestaurantDocument::class.java,
        ).map { it.toDomain() }
        return Paged(items, page, size, total)
    }

    override fun findAllOrdered(): List<Restaurant> =
        template.find(Query().with(catalogOrder), RestaurantDocument::class.java).map { it.toDomain() }

    override fun updateName(id: UUID, name: String): Restaurant? =
        template.findAndModify(
            Query(Criteria.where("_id").`is`(id)),
            entityUpdate().set("name", name),
            FindAndModifyOptions.options().returnNew(true),
            RestaurantDocument::class.java,
        )?.toDomain()

    override fun findIdsByOwner(ownerId: UUID): List<UUID> =
        template.find(
            Query(Criteria.where("ownerId").`is`(ownerId)).with(catalogOrder),
            RestaurantDocument::class.java,
        ).map { it.id }

    private fun RestaurantDocument.toDomain() = restore(
        Restaurant(
            ownerId = ownerId,
            name = name,
        ),
    )
}
