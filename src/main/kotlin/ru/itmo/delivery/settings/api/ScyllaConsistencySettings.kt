package ru.itmo.delivery.settings.api

enum class ScyllaConsistency {
    QUORUM,
    ALL,
}

interface ScyllaConsistencySettings {
    fun getScyllaConsistency(): ScyllaConsistency

    fun setScyllaConsistency(consistency: ScyllaConsistency): ScyllaConsistency
}
