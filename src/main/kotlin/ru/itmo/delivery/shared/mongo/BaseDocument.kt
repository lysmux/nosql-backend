package ru.itmo.delivery.shared.mongo

import org.springframework.data.annotation.Id
import org.springframework.data.annotation.Version
import org.springframework.data.mongodb.core.query.Update
import ru.itmo.delivery.shared.models.BaseEntity
import java.time.Instant
import java.time.temporal.ChronoUnit.MILLIS
import java.util.UUID

abstract class BaseDocument {
    @Id
    lateinit var id: UUID
        private set
    lateinit var createdAt: Instant
        private set
    var updatedAt: Instant? = null
        private set

    @Version
    var version: Long? = null
        private set

    internal fun initialize(entity: BaseEntity) {
        id = entity.id
        createdAt = entity.createdAt
        updatedAt = entity.updatedAt
    }

    internal fun <T : BaseEntity> restore(entity: T): T = entity.also {
        it.restore(id, createdAt, updatedAt ?: createdAt, version ?: 0)
    }
}

fun entityUpdate(at: Instant = Instant.now().truncatedTo(MILLIS)): Update = Update().set("updatedAt", at)
