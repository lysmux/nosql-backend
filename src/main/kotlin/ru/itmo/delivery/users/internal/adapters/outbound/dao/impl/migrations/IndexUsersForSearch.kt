package ru.itmo.delivery.users.internal.adapters.outbound.dao.impl.migrations

import io.mongock.api.annotations.ChangeUnit
import io.mongock.api.annotations.Execution
import io.mongock.api.annotations.RollbackExecution
import org.springframework.data.domain.Sort
import org.springframework.data.mongodb.core.MongoTemplate
import org.springframework.data.mongodb.core.index.Index
import org.springframework.data.mongodb.core.indexOps
import org.springframework.data.mongodb.core.query.Criteria
import org.springframework.data.mongodb.core.query.Query
import org.springframework.data.mongodb.core.query.Update
import org.springframework.data.mongodb.core.stream
import ru.itmo.delivery.users.internal.adapters.outbound.dao.impl.UserDocument
import java.util.Locale

@ChangeUnit(id = "004-index-users-for-search", order = "004", author = "delivery", transactional = false)
class IndexUsersForSearch {
    @Execution
    fun execute(mongo: MongoTemplate) {
        mongo.stream<UserDocument>(Query()).use { users ->
            users.forEach { user ->
                mongo.updateFirst(
                    Query(Criteria.where("_id").`is`(user.id)),
                    Update().set(
                        "searchName",
                        user.name.lowercase(Locale.ROOT)),
                    UserDocument::class.java
                )
            }
        }
        mongo.indexOps<UserDocument>().createIndex(
            Index()
                .on("searchName", Sort.Direction.ASC)
                .on("_id", Sort.Direction.ASC)
                .named(INDEX_NAME),
        )
    }

    @RollbackExecution
    fun rollback(mongo: MongoTemplate) {
        mongo.indexOps<UserDocument>().dropIndex(INDEX_NAME)
    }

    private companion object {
        const val INDEX_NAME = "users_search_name_id"
    }
}
