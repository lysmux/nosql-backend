package ru.itmo.delivery.graph.internal

import io.micrometer.core.instrument.Gauge
import io.micrometer.core.instrument.LongTaskTimer
import io.micrometer.core.instrument.MeterRegistry
import io.micrometer.core.instrument.Timer
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import ru.itmo.delivery.events.api.models.EventObjectType
import ru.itmo.delivery.graph.api.GraphSyncResult
import java.util.concurrent.TimeUnit

@Component
class GraphImportMetrics(
    private val registry: MeterRegistry,
) {
    private val active = LongTaskTimer.builder("delivery.graph.import.active").register(registry)
    private val success = registry.timer("delivery.graph.import", "outcome", "success")
    private val failure = registry.timer("delivery.graph.import", "outcome", "failure")
    private val pages = EventObjectType.entries.associateWith {
        registry.timer("delivery.graph.import.page", "type", it.name.lowercase())
    }

    @Volatile
    private var last: GraphSyncResult? = null

    init {
        Gauge.builder("delivery.graph.import.last.duration", this) {
            it.last?.elapsedMillis?.div(MILLIS_PER_SECOND) ?: Double.NaN
        }.baseUnit("seconds").register(registry)
        registry.gauge("delivery.graph.import.last.vertices", this) {
            it.last?.verticesProcessed?.toDouble() ?: Double.NaN
        }
        registry.gauge("delivery.graph.import.last.edges", this) {
            it.last?.edgesProcessed?.toDouble() ?: Double.NaN
        }
    }

    fun measure(batchSize: Int, action: () -> GraphSyncResult): GraphSyncResult {
        val running = active.start()
        val sample = Timer.start(registry)
        try {
            val result = action()
            last = result
            success.record(result.elapsedMillis, TimeUnit.MILLISECONDS)
            log.atInfo()
                .addKeyValue("batch_size", batchSize)
                .addKeyValue("duration_ms", result.elapsedMillis)
                .addKeyValue("vertices", result.verticesProcessed)
                .addKeyValue("edges", result.edgesProcessed)
                .addKeyValue("batches", result.batches)
                .log("graph_import_completed")
            return result
        } catch (exception: Exception) {
            val elapsed = sample.stop(failure)
            log.atWarn()
                .addKeyValue("batch_size", batchSize)
                .addKeyValue("duration_ms", TimeUnit.NANOSECONDS.toMillis(elapsed))
                .addKeyValue("reason", exception.javaClass.simpleName)
                .log("graph_import_failed")
            throw exception
        } finally {
            running.stop()
        }
    }

    fun measurePage(type: EventObjectType, action: () -> Unit) {
        pages.getValue(type).record(Runnable(action))
    }

    private companion object {
        const val MILLIS_PER_SECOND = 1_000.0
        val log = LoggerFactory.getLogger(GraphImportMetrics::class.java)
    }
}
