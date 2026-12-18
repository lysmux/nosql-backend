package ru.itmo.delivery.graph.internal.adapters.outbound.dao

import ru.itmo.delivery.graph.api.GraphCycle
import ru.itmo.delivery.graph.internal.models.Dependency

interface GraphReader {
    fun findCycles(maxLength: Int): List<GraphCycle>

    fun findDependencies(): List<Dependency>
}
