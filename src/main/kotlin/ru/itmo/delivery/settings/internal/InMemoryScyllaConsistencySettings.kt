package ru.itmo.delivery.settings.internal

import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import ru.itmo.delivery.settings.api.ScyllaConsistency
import ru.itmo.delivery.settings.api.ScyllaConsistencySettings
import java.util.concurrent.atomic.AtomicReference

@Service
class InMemoryScyllaConsistencySettings(
    @Value("\${app.scylla.consistency:QUORUM}") initialConsistency: ScyllaConsistency,
) : ScyllaConsistencySettings {
    private val consistency = AtomicReference(initialConsistency)

    override fun getScyllaConsistency(): ScyllaConsistency = consistency.get()

    override fun setScyllaConsistency(consistency: ScyllaConsistency): ScyllaConsistency {
        this.consistency.set(consistency)
        return consistency
    }
}
