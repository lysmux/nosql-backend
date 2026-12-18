package ru.itmo.delivery.graph.internal

import org.apache.tinkerpop.gremlin.process.computer.GraphComputer
import org.apache.tinkerpop.gremlin.process.computer.Memory
import org.apache.tinkerpop.gremlin.process.computer.MemoryComputeKey
import org.apache.tinkerpop.gremlin.process.computer.MessageScope
import org.apache.tinkerpop.gremlin.process.computer.Messenger
import org.apache.tinkerpop.gremlin.process.computer.VertexComputeKey
import org.apache.tinkerpop.gremlin.process.computer.util.StaticVertexProgram
import org.apache.tinkerpop.gremlin.structure.Vertex
import org.apache.tinkerpop.gremlin.structure.VertexProperty.Cardinality.single
import org.apache.tinkerpop.gremlin.process.traversal.dsl.graph.`__` as Gremlin

private typealias PathCounts = Map<String, Double>

internal class BetweennessProgram(
    private val sources: Set<String>,
) : StaticVertexProgram<PathCounts>() {
    private val forward = MessageScope.Local.of<PathCounts> { Gremlin.outE() }
    private val backward = MessageScope.Local.of<PathCounts> { Gremlin.inE() }

    override fun setup(memory: Memory) {
        memory.set(DEPTH, 0)
        memory.set(REVERSE, false)
    }

    override fun execute(vertex: Vertex, messenger: Messenger<PathCounts>, memory: Memory) {
        when {
            memory.isInitialIteration -> {
                val id = vertex.id() as String
                vertex.property(single, PATHS, ShortestPaths(id))
                vertex.property(single, SCORE, 0.0)
                if (id in sources) messenger.sendMessage(forward, mapOf(id to 1.0))
            }

            memory.get(REVERSE) -> accumulate(vertex, messenger, memory.get(DEPTH))

            else -> discover(vertex.value(PATHS), messenger, memory)
        }
    }

    private fun discover(paths: ShortestPaths, messenger: Messenger<PathCounts>, memory: Memory) {
        val counts = mutableMapOf<String, Double>()
        for (message in messenger.receiveMessages()) {
            for ((source, count) in message) {
                if (source !in paths.seen) counts.merge(source, count, Double::plus)
            }
        }
        if (counts.isEmpty()) return

        paths.seen += counts.keys
        paths.layers[memory.iteration] = counts
        memory.add(DEPTH, memory.iteration)
        messenger.sendMessage(forward, counts)
    }

    private fun accumulate(vertex: Vertex, messenger: Messenger<PathCounts>, depth: Int) {
        val counts = vertex.value<ShortestPaths>(PATHS).layers[depth] ?: return
        val successors = messenger.receiveMessages().asSequence().toList()
        var score = vertex.value<Double>(SCORE)
        val contributions = counts.mapValues { (source, count) ->
            val share = successors.sumOf { it[source] ?: 0.0 }
            score += count * share
            1.0 / count + share
        }
        vertex.property(single, SCORE, score)
        if (depth > 1) messenger.sendMessage(backward, contributions)
    }

    override fun terminate(memory: Memory): Boolean {
        val depth = memory.get<Int>(DEPTH)
        if (memory.get<Boolean>(REVERSE)) {
            if (depth == 1) return true
            memory.set(DEPTH, depth - 1)
        } else if (memory.iteration > depth) {
            if (depth < 2) return true
            memory.set(REVERSE, true)
        }
        return false
    }

    override fun getMessageScopes(memory: Memory): Set<MessageScope> = setOf(forward, backward)

    override fun getVertexComputeKeys() = setOf(
        VertexComputeKey.of(PATHS, true),
        VertexComputeKey.of(SCORE, false),
    )

    override fun getMemoryComputeKeys(): Set<MemoryComputeKey<*>> = setOf(
        MemoryComputeKey.of<Int>(DEPTH, ::maxOf, true, true),
        MemoryComputeKey.of<Boolean>(REVERSE, { _, value -> value }, true, true),
    )

    override fun getPreferredResultGraph() = GraphComputer.ResultGraph.NEW

    override fun getPreferredPersist() = GraphComputer.Persist.VERTEX_PROPERTIES

    private class ShortestPaths(id: String) {
        val seen = mutableSetOf(id)
        val layers = mutableMapOf<Int, PathCounts>()
    }

    companion object {
        const val SCORE = "betweenness"
        private const val PATHS = "shortestPaths"
        private const val DEPTH = "depth"
        private const val REVERSE = "reverse"
    }
}
