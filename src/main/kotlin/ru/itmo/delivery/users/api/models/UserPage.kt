package ru.itmo.delivery.users.api.models

import java.util.UUID

data class UserPage(val items: List<User>, val nextCursor: UserCursor?) {
    data class UserCursor(
        val name: String,
        val id: UUID,
    )
}
