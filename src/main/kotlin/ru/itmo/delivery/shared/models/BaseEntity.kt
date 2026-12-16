package ru.itmo.delivery.shared.models

import ru.itmo.delivery.shared.ids.Uuids
import java.time.Instant
import java.time.temporal.ChronoUnit.MILLIS
import java.util.UUID

abstract class BaseEntity {
    var id: UUID = Uuids.next()
        private set
    var createdAt: Instant = Instant.now().truncatedTo(MILLIS)
        private set
    var updatedAt: Instant = createdAt
        private set
    var version: Long = 0
        private set

    internal fun restore(id: UUID, createdAt: Instant, updatedAt: Instant, version: Long) {
        this.id = id
        this.createdAt = createdAt
        this.updatedAt = updatedAt
        this.version = version
    }

    final override fun equals(other: Any?): Boolean =
        other is BaseEntity && javaClass == other.javaClass && id == other.id && version == other.version

    final override fun hashCode(): Int = 31 * id.hashCode() + version.hashCode()
}
