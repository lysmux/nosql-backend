package ru.itmo.delivery.restaurants.api.events

data class RestaurantCreatedPayload(
    val name: String,
)

data class RestaurantUpdatedPayload(
    val oldName: String,
    val newName: String,
)
