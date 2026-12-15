package ru.itmo.delivery.users.api.events

data class CourierModeChangedPayload(
    val oldEnabled: Boolean,
    val newEnabled: Boolean,
)
