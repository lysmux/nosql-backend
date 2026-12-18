package ru.itmo.delivery.graph.internal.adapters.outbound.dao.impl

import org.apache.tinkerpop.gremlin.process.traversal.P.eq
import org.apache.tinkerpop.gremlin.process.traversal.P.gte
import org.apache.tinkerpop.gremlin.process.traversal.dsl.graph.GraphTraversalSource
import org.apache.tinkerpop.gremlin.structure.Vertex
import org.slf4j.LoggerFactory
import org.springframework.context.annotation.Lazy
import org.springframework.core.NestedExceptionUtils.getMostSpecificCause
import org.springframework.stereotype.Repository
import ru.itmo.delivery.graph.api.GraphCycle
import ru.itmo.delivery.graph.internal.adapters.outbound.dao.GraphReader
import ru.itmo.delivery.graph.internal.models.Dependency
import ru.itmo.delivery.shared.exceptions.ServiceUnavailableException
import org.apache.tinkerpop.gremlin.process.traversal.dsl.graph.`__` as Gremlin

@Repository
class JanusGraphReader(
    @Lazy private val g: GraphTraversalSource,
) : GraphReader {
    override fun findCycles(maxLength: Int): List<GraphCycle> = read {
        g.V().`as`("start")
            .repeat(Gremlin.simplePath<Vertex>().out(*DEPENDENCIES).where(gte("start")).by(EXTERNAL_ID))
            .until(Gremlin.or<Vertex>(Gremlin.where<Vertex>(eq("start")), Gremlin.loops<Vertex>().`is`(gte(maxLength))))
            .where(eq("start"))
            .path().by(EXTERNAL_ID)
            .toList()
            .map { path -> GraphCycle(path.objects().map { it as String }) }
    }

    override fun findDependencies(): List<Dependency> = read {
        g.V().outE(*DEPENDENCIES)
            .project<String>("from", "to")
            .by(Gremlin.outV().values<String>(EXTERNAL_ID))
            .by(Gremlin.inV().values<String>(EXTERNAL_ID))
            .toList()
            .map { Dependency(it.getValue("from"), it.getValue("to")) }
    }

    private fun <T> read(query: () -> T): T = try {
        query()
    } catch (exception: Exception) {
        log.atError()
            .addKeyValue("reason", getMostSpecificCause(exception).javaClass.simpleName)
            .setCause(exception)
            .log("graph_query_failed")
        throw ServiceUnavailableException("Could not read the graph")
    }

    private companion object {
        val DEPENDENCIES = arrayOf("AWAITS", "NEEDS_PREPARATION", "NEEDS_COURIER", "OPERATED_BY")
        val log = LoggerFactory.getLogger(JanusGraphReader::class.java)
    }
}
