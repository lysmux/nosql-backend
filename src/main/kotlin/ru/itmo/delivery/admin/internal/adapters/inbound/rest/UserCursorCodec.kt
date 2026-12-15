package ru.itmo.delivery.admin.internal.adapters.inbound.rest

import org.springframework.stereotype.Component
import ru.itmo.delivery.shared.exceptions.ValidationException
import ru.itmo.delivery.users.api.models.UserPage.UserCursor
import tools.jackson.databind.json.JsonMapper
import java.util.Base64

@Component
class UserCursorCodec(private val json: JsonMapper) {
    fun encode(position: UserCursor): String =
        Base64.getUrlEncoder().withoutPadding().encodeToString(json.writeValueAsBytes(position))

    fun decode(value: String): UserCursor = try {
        require(value.length <= MAX_LENGTH)
        json.readValue(Base64.getUrlDecoder().decode(value), UserCursor::class.java)
    } catch (_: Exception) {
        throw ValidationException("Invalid users cursor")
    }

    private companion object {
        const val MAX_LENGTH = 2048
    }
}
