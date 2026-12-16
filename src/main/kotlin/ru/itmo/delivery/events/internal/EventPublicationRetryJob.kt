package ru.itmo.delivery.events.internal

import org.springframework.beans.factory.annotation.Value
import org.springframework.modulith.events.FailedEventPublications
import org.springframework.modulith.events.ResubmissionOptions
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component

@Component
class EventPublicationRetryJob(
    private val failedPublications: FailedEventPublications,
    @Value("\${app.events.retry-batch-size}")
    private val retryBatchSize: Int,
) {
    @Scheduled(fixedDelayString = "\${app.events.retry-interval}")
    fun retryFailed() {
        failedPublications.resubmit(ResubmissionOptions.defaults().withBatchSize(retryBatchSize))
    }
}
