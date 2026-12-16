package ru.itmo.delivery.shared.events

import org.springframework.context.ApplicationEventPublisher
import org.springframework.core.ResolvableType
import org.springframework.core.ResolvableTypeProvider
import ru.itmo.delivery.shared.ids.Uuids
import ru.itmo.delivery.shared.models.BaseEntity
import java.time.Instant
import java.util.UUID

data class EntityChanged<T : BaseEntity>(
    val actorId: UUID?,
    val before: T?,
    val after: T,
    val eventId: UUID = Uuids.next(),
) : ResolvableTypeProvider {
    val objectId: UUID get() = after.id
    val occurredAt: Instant get() = after.updatedAt

    override fun getResolvableType(): ResolvableType =
        ResolvableType.forClassWithGenerics(EntityChanged::class.java, after.javaClass)
}

fun <T : BaseEntity> ApplicationEventPublisher.created(actorId: UUID, after: T) =
    publishEvent(EntityChanged(actorId, before = null, after = after))

fun <T : BaseEntity> ApplicationEventPublisher.changed(actorId: UUID, before: T, after: T) =
    publishEvent(EntityChanged(actorId, before, after))
