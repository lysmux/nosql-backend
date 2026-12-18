package ru.itmo.delivery.graph.internal.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "app.graph")
data class GraphConfig(
    val host: String,
    val port: Int,
    val minConnectionPoolSize: Int,
    val maxConnectionPoolSize: Int,
) {
    init {
        require(host.isNotBlank()) { "Expected a non-blank JanusGraph host" }
        require(port in 1..MAX_PORT) { "Invalid JanusGraph port" }
        require(maxConnectionPoolSize > 0) { "Expected a positive maximum JanusGraph pool size" }
        require(minConnectionPoolSize in 0..maxConnectionPoolSize) {
            "Expected the minimum JanusGraph pool size to be between 0 and $maxConnectionPoolSize"
        }
    }

    private companion object {
        const val MAX_PORT = 65_535
    }
}
