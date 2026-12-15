package ru.itmo.delivery.events.internal.adapters.inbound.events

import org.springframework.beans.factory.annotation.Value
import org.springframework.modulith.events.ApplicationModuleListener
import org.springframework.modulith.events.FailedEventPublications
import org.springframework.modulith.events.ResubmissionOptions
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component
import ru.itmo.delivery.events.api.models.UserAction
import ru.itmo.delivery.events.internal.adapters.outbound.dao.EventJournalDAO

@Component
class ScyllaEventDelivery(
    private val dao: EventJournalDAO,
    private val failedPublications: FailedEventPublications,
    @Value("\${app.events.retry-batch-size}")
    private val retryBatchSize: Int,
) {
    @ApplicationModuleListener(id = "scylla-event-delivery")
    fun deliver(event: UserAction<*>) = dao.append(event)

    @Scheduled(fixedDelayString = "\${app.events.retry-interval}")
    fun retryFailed() {
        failedPublications.resubmit(ResubmissionOptions.defaults().withBatchSize(retryBatchSize))
    }
}
