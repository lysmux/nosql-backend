package ru.itmo.delivery.restaurants.api.models

import ru.itmo.delivery.shared.models.BaseEntity
import java.util.UUID

class Restaurant(
    val ownerId: UUID,
    val name: String,
) : BaseEntity()
