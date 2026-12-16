package ru.itmo.delivery.users.api.models

import ru.itmo.delivery.shared.models.BaseEntity

class User(
    val name: String,
    val email: String,
    val courierModeEnabled: Boolean,
) : BaseEntity()
