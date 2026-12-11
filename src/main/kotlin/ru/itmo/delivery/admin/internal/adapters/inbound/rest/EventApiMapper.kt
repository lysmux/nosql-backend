package ru.itmo.delivery.admin.internal.adapters.inbound.rest

import ru.itmo.delivery.entrypoint.api.model.UserActionDto
import ru.itmo.delivery.events.api.models.StoredUserAction

fun StoredUserAction.toDto() = UserActionDto(
    eventId = eventId,
    occurredAt = occurredAt,
    userId = userId,
    objectType = objectType.name,
    objectId = objectId,
    eventType = eventType.name,
    payload = payload,
)
