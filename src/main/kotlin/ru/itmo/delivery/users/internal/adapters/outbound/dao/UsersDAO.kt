package ru.itmo.delivery.users.internal.adapters.outbound.dao

import ru.itmo.delivery.users.api.models.User
import ru.itmo.delivery.users.api.models.UserPage.UserCursor
import java.util.UUID

interface UsersDAO {
    fun findAfter(after: UUID?, limit: Int): List<User>

    fun save(user: User, passwordHash: String): User

    fun get(id: UUID): User?

    fun findAfter(query: String, cursor: UserCursor?, limit: Int): List<User>

    fun findCredentials(email: String): UserCredentials?

    fun getAll(ids: Collection<UUID>): Map<UUID, User>

    fun exists(id: UUID): Boolean

    fun existsByEmail(email: String): Boolean

    fun updateCourierMode(id: UUID, enabled: Boolean): User?

    fun findCourierIds(): List<UUID>

    fun setActiveOrder(id: UUID, orderId: UUID?)
}

data class UserCredentials(val userId: UUID, val passwordHash: String)
