package ru.itmo.delivery.events.internal.adapters.outbound.dao.impl

import com.datastax.oss.driver.api.core.DefaultConsistencyLevel
import com.datastax.oss.driver.api.core.cql.Statement
import org.springframework.data.cassandra.SessionFactory
import org.springframework.data.cassandra.core.cql.CqlTemplate
import ru.itmo.delivery.settings.api.ScyllaConsistency
import ru.itmo.delivery.settings.api.ScyllaConsistencySettings

class ConsistencyAwareCqlTemplate(
    sessionFactory: SessionFactory,
    private val settings: ScyllaConsistencySettings,
) : CqlTemplate(sessionFactory) {
    override fun applyStatementSettings(statement: Statement<*>): Statement<*> {
        val configuredStatement = super.applyStatementSettings(statement)

        configuredStatement.setConsistencyLevel(
            when (settings.getScyllaConsistency()) {
                ScyllaConsistency.QUORUM -> DefaultConsistencyLevel.QUORUM
                ScyllaConsistency.ALL -> DefaultConsistencyLevel.ALL
            },
        )

        return configuredStatement
    }
}
