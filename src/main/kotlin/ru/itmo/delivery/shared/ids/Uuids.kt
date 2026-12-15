package ru.itmo.delivery.shared.ids

import java.util.UUID
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlin.uuid.toJavaUuid
import kotlin.uuid.toKotlinUuid

object Uuids {
    @OptIn(ExperimentalUuidApi::class)
    fun next(): UUID = Uuid.generateV7().toJavaUuid()

    fun compare(left: UUID, right: UUID): Int =
        left.toKotlinUuid().compareTo(right.toKotlinUuid())
}
