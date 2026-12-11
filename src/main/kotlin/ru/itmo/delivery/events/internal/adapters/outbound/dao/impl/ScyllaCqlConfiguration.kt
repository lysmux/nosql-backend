package ru.itmo.delivery.events.internal.adapters.outbound.dao.impl

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.context.annotation.Primary
import org.springframework.data.cassandra.SessionFactory
import ru.itmo.delivery.settings.api.ScyllaConsistencySettings

@Configuration
class ScyllaCqlConfiguration {
    @Bean
    @Primary
    fun cqlTemplate(
        sessionFactory: SessionFactory,
        settings: ScyllaConsistencySettings,
    ): ConsistencyAwareCqlTemplate = ConsistencyAwareCqlTemplate(sessionFactory, settings)
}
