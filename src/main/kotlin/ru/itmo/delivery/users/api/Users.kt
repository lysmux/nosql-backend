package ru.itmo.delivery.users.api

import ru.itmo.delivery.users.api.models.User
import ru.itmo.delivery.users.api.models.UserPage
import ru.itmo.delivery.users.api.models.UserPage.UserCursor
import java.util.UUID

interface Users {
    fun findAfter(after: UUID?, limit: Int): List<User>

    fun register(name: String, email: String, password: String): User

    fun authenticate(email: String, password: String): UUID

    fun get(id: UUID): User?

    fun list(size: Int, cursor: UserCursor?, query: String?): UserPage

    fun getAll(ids: Collection<UUID>): Map<UUID, User>

    fun exists(id: UUID): Boolean

    fun setCourierMode(userId: UUID, enabled: Boolean): User

    fun courierIds(): List<UUID>

    fun assignActiveOrder(courierId: UUID, orderId: UUID)

    fun clearActiveOrder(courierId: UUID)
}
