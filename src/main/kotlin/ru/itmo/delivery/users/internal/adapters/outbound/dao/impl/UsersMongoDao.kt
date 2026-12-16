package ru.itmo.delivery.users.internal.adapters.outbound.dao.impl

import org.springframework.data.domain.Sort
import org.springframework.data.mongodb.core.FindAndModifyOptions
import org.springframework.data.mongodb.core.MongoTemplate
import org.springframework.data.mongodb.core.query.Criteria
import org.springframework.data.mongodb.core.query.Query
import org.springframework.stereotype.Repository
import ru.itmo.delivery.shared.mongo.afterId
import ru.itmo.delivery.shared.mongo.byIds
import ru.itmo.delivery.shared.mongo.entityUpdate
import ru.itmo.delivery.users.api.models.User
import ru.itmo.delivery.users.api.models.UserPage.UserCursor
import ru.itmo.delivery.users.internal.adapters.outbound.dao.UserCredentials
import ru.itmo.delivery.users.internal.adapters.outbound.dao.UsersDAO
import java.util.UUID
import java.util.regex.Pattern

@Repository
class UsersMongoDao(
    private val template: MongoTemplate,
) : UsersDAO {
    override fun findAfter(after: UUID?, limit: Int): List<User> =
        template.find(afterId(after, limit), UserDocument::class.java).map { it.toDomain() }

    override fun save(user: User, passwordHash: String): User =
        template.insert(
            UserDocument(
                name = user.name,
                email = user.email,
                passwordHash = passwordHash,
                courierModeEnabled = user.courierModeEnabled,
            ).apply { initialize(user) },
        ).toDomain()

    override fun get(id: UUID): User? = template.findById(id, UserDocument::class.java)?.toDomain()

    override fun findAfter(query: String, cursor: UserCursor?, limit: Int): List<User> {
        val id = runCatching { UUID.fromString(query) }.getOrNull()
        val nameSearch = query.isNotEmpty() && '@' !in query && id == null
        val filters = mutableListOf<Criteria>()
        when {
            id != null -> filters.add(Criteria.where("_id").`is`(id))
            '@' in query -> filters.add(Criteria.where("email").`is`(query))
            nameSearch -> filters.add(Criteria.where("searchName").regex("^" + Pattern.quote(query)))
        }
        cursor?.let {
            filters.add(if (nameSearch) Criteria().orOperator(
                Criteria.where("searchName").gt(it.name),
                Criteria.where("searchName").`is`(it.name).and("_id").gt(it.id),
            ) else Criteria.where("_id").gt(it.id))
        }
        val mongoQuery = if (filters.isEmpty()) Query() else Query(Criteria().andOperator(*filters.toTypedArray()))
        val sort = if (nameSearch) Sort.by(Sort.Direction.ASC, "searchName", "_id")
            else Sort.by(Sort.Direction.ASC, "_id")
        mongoQuery.with(sort).limit(limit)
        return template.find(mongoQuery, UserDocument::class.java).map { it.toDomain() }
    }

    override fun findCredentials(email: String): UserCredentials? =
        template.findOne(byEmail(email), UserDocument::class.java)
            ?.let { UserCredentials(it.id, it.passwordHash) }

    override fun getAll(ids: Collection<UUID>): Map<UUID, User> =
        template.find(byIds(ids), UserDocument::class.java)
            .associate { it.id to it.toDomain() }

    override fun exists(id: UUID): Boolean =
        template.exists(Query(Criteria.where("_id").`is`(id)), UserDocument::class.java)

    override fun existsByEmail(email: String): Boolean =
        template.exists(byEmail(email), UserDocument::class.java)

    override fun updateCourierMode(id: UUID, enabled: Boolean): User? =
        template.findAndModify(
            Query(Criteria.where("_id").`is`(id)),
            entityUpdate().set("courierModeEnabled", enabled),
            FindAndModifyOptions.options().returnNew(true),
            UserDocument::class.java,
        )?.toDomain()

    override fun findCourierIds(): List<UUID> =
        template.find(
            Query(Criteria.where("courierModeEnabled").`is`(true)),
            UserDocument::class.java,
        ).map { it.id }

    override fun setActiveOrder(id: UUID, orderId: UUID?) {
        template.updateFirst(
            Query(Criteria.where("_id").`is`(id)),
            entityUpdate().set("activeOrderId", orderId),
            UserDocument::class.java,
        )
    }

    private fun byEmail(email: String) = Query(Criteria.where("email").`is`(email))

    private fun UserDocument.toDomain() = restore(
        User(
            name = name,
            email = email,
            courierModeEnabled = courierModeEnabled,
        ),
    )
}
