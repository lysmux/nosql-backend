package ru.itmo.delivery.events.internal

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID

object EventBuckets {
    const val COUNT = 16

    fun date(instant: Instant): LocalDate = instant.atOffset(ZoneOffset.UTC).toLocalDate()

    fun hash(id: UUID): Int = Math.floorMod(id.hashCode(), COUNT)
}
