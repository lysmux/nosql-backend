package ru.itmo.delivery.shared.cassandra

import org.springframework.boot.cassandra.autoconfigure.CassandraProperties
import org.springframework.boot.jdbc.autoconfigure.JdbcConnectionDetails
import org.springframework.boot.liquibase.autoconfigure.LiquibaseConnectionDetails
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration(proxyBeanMethods = false)
class ScyllaLiquibaseConfiguration {
    @Bean
    fun liquibaseConnectionDetails(
        cassandra: CassandraProperties,
    ): ScyllaLiquibaseConnectionDetails = ScyllaLiquibaseConnectionDetails(
        contactPoints = checkNotNull(cassandra.contactPoints)
            .map { withDefaultPort(it, cassandra.port) },
        keyspace = checkNotNull(cassandra.keyspaceName),
        localDatacenter = checkNotNull(cassandra.localDatacenter),
        username = cassandra.username,
        password = cassandra.password,
    )

    private fun withDefaultPort(contactPoint: String, port: Int): String =
        if (contactPoint.substringAfterLast(':').toIntOrNull() != null) contactPoint else "$contactPoint:$port"
}

class ScyllaLiquibaseConnectionDetails(
    contactPoints: List<String>,
    keyspace: String,
    localDatacenter: String,
    private val username: String?,
    private val password: String?,
) : JdbcConnectionDetails, LiquibaseConnectionDetails {
    private val jdbcUrl =
        "jdbc:cassandra://${contactPoints.joinToString("--")}/$keyspace?compliancemode=Liquibase&localdatacenter=$localDatacenter"

    override fun getJdbcUrl(): String = jdbcUrl

    override fun getUsername(): String? = username

    override fun getPassword(): String? = password

    override fun getDriverClassName(): String = "com.ing.data.cassandra.jdbc.CassandraDriver"
}
