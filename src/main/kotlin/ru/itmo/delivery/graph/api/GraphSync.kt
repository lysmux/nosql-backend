package ru.itmo.delivery.graph.api

interface GraphSync {
    fun synchronize(batchSize: Int): GraphSyncResult
}

data class GraphSyncResult(
    val verticesProcessed: Long,
    val edgesProcessed: Long,
    val batches: Long,
    val elapsedMillis: Long,
)
