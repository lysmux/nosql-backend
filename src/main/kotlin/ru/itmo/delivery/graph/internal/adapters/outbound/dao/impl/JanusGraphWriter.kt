package ru.itmo.delivery.graph.internal.adapters.outbound.dao.impl

import org.apache.tinkerpop.gremlin.driver.exception.ResponseException
import org.slf4j.LoggerFactory
import org.springframework.core.NestedExceptionUtils.getMostSpecificCause
import org.springframework.core.retry.RetryPolicy
import org.springframework.core.retry.RetryTemplate
import org.springframework.stereotype.Repository
import ru.itmo.delivery.graph.internal.adapters.outbound.dao.GraphWriter
import ru.itmo.delivery.graph.internal.models.GraphVertex
import ru.itmo.delivery.graph.internal.models.VertexKey
import ru.itmo.delivery.shared.exceptions.ServiceUnavailableException
import java.time.Duration
import kotlin.jvm.optionals.getOrNull

@Repository
class JanusGraphWriter(
    private val batchWriter: GraphBatchWriter,
) : GraphWriter {
    private val retry = RetryTemplate(
        RetryPolicy.builder()
            .predicate(::isWriteConflict)
            .maxRetries(3)
            .delay(Duration.ofMillis(150))
            .jitter(Duration.ofMillis(50))
            .multiplier(2.0)
            .build(),
    )

    override fun upsert(vertices: List<GraphVertex>): Set<VertexKey> = buildSet {
        val batch = mutableListOf<GraphVertex>()
        var edges = 0
        for (vertex in vertices) {
            val exceedsLimit = batch.size == MAX_VERTICES || edges + vertex.edges.size > MAX_EDGES
            if (batch.isNotEmpty() && exceedsLimit) {
                addAll(writeBatch(batch))
                batch.clear()
                edges = 0
            }
            batch += vertex
            edges += vertex.edges.size
        }
        if (batch.isNotEmpty()) addAll(writeBatch(batch))
    }

    private fun writeBatch(batch: List<GraphVertex>): Set<VertexKey> =
        try {
            retry.execute { batchWriter.write(batch) }
        } catch (exception: Exception) {
            log.atError()
                .addKeyValue("vertices", batch.size)
                .addKeyValue("edges", batch.sumOf { it.edges.size })
                .addKeyValue("reason", getMostSpecificCause(exception).javaClass.simpleName)
                .setCause(exception)
                .log("graph_projection_failed")
            throw ServiceUnavailableException("Could not synchronize the graph")
        }

    private fun isWriteConflict(exception: Throwable): Boolean {
        if (exception is ConcurrentModificationException) return true
        val response = getMostSpecificCause(exception) as? ResponseException ?: return false
        return response.remoteExceptionHierarchy.getOrNull().orEmpty().any { it in WRITE_CONFLICTS }
    }

    private companion object {
        const val MAX_VERTICES = 45
        const val MAX_EDGES = 80

        val WRITE_CONFLICTS = setOf(
            "org.janusgraph.diskstorage.locking.PermanentLockingException",
            "org.janusgraph.diskstorage.locking.TemporaryLockingException",
            "org.janusgraph.core.SchemaViolationException",
        )

        val log = LoggerFactory.getLogger(JanusGraphWriter::class.java)
    }
}
