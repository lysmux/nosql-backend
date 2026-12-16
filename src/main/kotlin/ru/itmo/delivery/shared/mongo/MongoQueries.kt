package ru.itmo.delivery.shared.mongo

import org.springframework.data.domain.Sort
import org.springframework.data.mongodb.core.query.Criteria
import org.springframework.data.mongodb.core.query.Query
import java.util.UUID

fun afterId(after: UUID?, limit: Int): Query {
    require(limit > 0) { "Expected a positive page size" }
    val query = Query().with(Sort.by(Sort.Direction.ASC, "_id")).limit(limit)
    after?.let { query.addCriteria(Criteria.where("_id").gt(it)) }
    return query
}

fun byIds(ids: Collection<UUID>) = Query(Criteria.where("_id").`in`(ids))
