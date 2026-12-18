package ru.itmo.delivery.graph.internal

import org.apache.tinkerpop.gremlin.structure.T
import org.apache.tinkerpop.gremlin.structure.Vertex
import org.apache.tinkerpop.gremlin.tinkergraph.structure.TinkerGraph
import org.springframework.stereotype.Service
import ru.itmo.delivery.graph.api.GraphAnalytics
import ru.itmo.delivery.graph.api.GraphCycle
import ru.itmo.delivery.graph.api.VertexBetweenness
import ru.itmo.delivery.graph.internal.adapters.outbound.dao.GraphReader
import ru.itmo.delivery.shared.exceptions.ValidationException

@Service
class GraphAnalyticsService(
    private val reader: GraphReader,
) : GraphAnalytics {
    override fun cycles(maxLength: Int): List<GraphCycle> {
        if (maxLength !in 1..MAX_CYCLE_LENGTH) {
            throw ValidationException("Expected maxLength between 1 and $MAX_CYCLE_LENGTH")
        }
        return reader.findCycles(maxLength)
            .distinct()
            .sortedWith(compareBy({ it.length }, { it.path.joinToString() }))
    }

    override fun betweenness(limit: Int): List<VertexBetweenness> {
        if (limit !in 1..MAX_LIMIT) {
            throw ValidationException("Expected limit between 1 and $MAX_LIMIT")
        }

        return TinkerGraph.open().use { graph ->
            val vertices = mutableMapOf<String, Vertex>()
            fun vertex(id: String) = vertices.getOrPut(id) { graph.addVertex(T.id, id) }

            for (edge in reader.findDependencies().distinct()) {
                vertex(edge.from).addEdge("dependsOn", vertex(edge.to))
            }

            val scores = vertices.keys.associateWith { 0.0 }.toMutableMap()
            for (sources in vertices.keys.chunked(SOURCES_PER_BATCH)) {
                val result = graph.compute().program(BetweennessProgram(sources.toSet())).submit().get()
                result.graph().use { computed ->
                    for (node in computed.vertices()) {
                        val id = node.id() as String
                        scores[id] = scores.getValue(id) + node.value<Double>(BetweennessProgram.SCORE)
                    }
                }
            }

            scores.map { (id, score) -> VertexBetweenness(id, score) }
                .sortedWith(compareByDescending<VertexBetweenness> { it.score }.thenBy { it.externalId })
                .take(limit)
        }
    }

    private companion object {
        const val MAX_CYCLE_LENGTH = 12
        const val MAX_LIMIT = 100
        const val SOURCES_PER_BATCH = 512
    }
}
