package ru.itmo.delivery.admin.internal.adapters.inbound.rest

import org.springframework.stereotype.Component
import ru.itmo.delivery.events.api.models.EventPage.EventCursor
import ru.itmo.delivery.shared.exceptions.ValidationException
import tools.jackson.core.JacksonException
import tools.jackson.databind.json.JsonMapper
import java.util.Base64

@Component
class EventCursorCodec(private val json: JsonMapper) {
    fun encode(cursor: EventCursor): String =
        Base64.getUrlEncoder().withoutPadding().encodeToString(json.writeValueAsBytes(cursor))

    fun decode(value: String): EventCursor = try {
        require(value.length <= MAX_LENGTH)
        json.readValue(Base64.getUrlDecoder().decode(value), EventCursor::class.java)
    } catch (_: IllegalArgumentException) {
        throw ValidationException("Invalid event cursor")
    } catch (_: JacksonException) {
        throw ValidationException("Invalid event cursor")
    }

    private companion object {
        const val MAX_LENGTH = 512
    }
}
