package ru.itmo.delivery.graph.api

interface GraphAnalytics {
    fun cycles(maxLength: Int): List<GraphCycle>

    fun betweenness(limit: Int): List<VertexBetweenness>
}

data class GraphCycle(val path: List<String>) {
    val length: Int get() = path.size - 1
}

data class VertexBetweenness(val externalId: String, val score: Double)
