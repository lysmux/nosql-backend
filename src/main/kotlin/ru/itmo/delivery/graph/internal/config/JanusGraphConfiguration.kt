package ru.itmo.delivery.graph.internal.config

import org.apache.tinkerpop.gremlin.driver.Cluster
import org.apache.tinkerpop.gremlin.driver.remote.DriverRemoteConnection
import org.apache.tinkerpop.gremlin.process.traversal.AnonymousTraversalSource.traversal
import org.apache.tinkerpop.gremlin.process.traversal.dsl.graph.GraphTraversalSource
import org.apache.tinkerpop.gremlin.util.Tokens
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Lazy

@Configuration
@Lazy
class JanusGraphConfiguration {
    @Bean(destroyMethod = "close")
    fun gremlinCluster(config: GraphConfig): Cluster = Cluster.build(config.host)
        .port(config.port)
        .minConnectionPoolSize(config.minConnectionPoolSize)
        .maxConnectionPoolSize(config.maxConnectionPoolSize)
        .maxWaitForConnection(POOL_TIMEOUT_MS)
        .connectionSetupTimeoutMillis(CONNECTION_TIMEOUT_MS)
        .create()

    @Bean(destroyMethod = "close")
    fun graphTraversalSource(cluster: Cluster): GraphTraversalSource =
        traversal().with(DriverRemoteConnection.using(cluster, "g"))
            .with(Tokens.ARGS_EVAL_TIMEOUT, REQUEST_TIMEOUT_MS)

    private companion object {
        const val POOL_TIMEOUT_MS = 2_000
        const val CONNECTION_TIMEOUT_MS = 5_000L
        const val REQUEST_TIMEOUT_MS = 35_000L
    }
}
