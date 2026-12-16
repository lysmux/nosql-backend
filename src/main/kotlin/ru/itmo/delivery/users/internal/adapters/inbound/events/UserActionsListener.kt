package ru.itmo.delivery.users.internal.adapters.inbound.events

import org.springframework.modulith.events.ApplicationModuleListener
import org.springframework.stereotype.Component
import ru.itmo.delivery.events.api.EventJournal
import ru.itmo.delivery.events.api.models.EventType
import ru.itmo.delivery.shared.events.EntityChanged
import ru.itmo.delivery.users.api.events.CourierModeChangedPayload
import ru.itmo.delivery.users.api.models.User

@Component
class UserActionsListener(
    private val journal: EventJournal,
) {
    @ApplicationModuleListener(id = "scylla-user-changed")
    fun on(event: EntityChanged<User>) {
        val before = event.before
        val after = event.after
        if (before == null) {
            journal.append(event, EventType.USER_REGISTERED)
        } else if (before.courierModeEnabled != after.courierModeEnabled) {
            journal.append(
                event,
                EventType.COURIER_MODE_CHANGED,
                CourierModeChangedPayload(before.courierModeEnabled, after.courierModeEnabled),
            )
        }
    }
}
