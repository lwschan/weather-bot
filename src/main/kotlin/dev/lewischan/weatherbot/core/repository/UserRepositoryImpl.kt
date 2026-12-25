package dev.lewischan.weatherbot.core.repository

import dev.lewischan.weatherbot.core.domain.ExternalPlatform
import dev.lewischan.weatherbot.core.domain.User
import dev.lewischan.weatherbot.core.extension.unwrap
import org.springframework.jdbc.core.simple.JdbcClient
import org.springframework.stereotype.Component
import java.sql.ResultSet

@Component
class UserRepositoryImpl(val jdbcClient: JdbcClient) : UserRepository {

    override fun findByExternalUserIdHash(
        externalPlatform: ExternalPlatform,
        externalUserIdHash: ByteArray
    ): User? {
        return jdbcClient.sql(FIND_USER_BY_IDENTITY)
            .param("externalPlatform", externalPlatform.name)
            .param("externalUserIdHash", externalUserIdHash)
            .query(userMapper())
            .optional()
            .unwrap()
    }

    override fun createUser(externalPlatform: ExternalPlatform, externalUserIdHash: ByteArray): User {
        return jdbcClient.sql(CREATE_USER_WITH_IDENTITY)
            .param("externalPlatform", externalPlatform.name)
            .param("externalUserIdHash", externalUserIdHash)
            .query(userMapper())
            .single()
    }

    companion object {
        const val FIND_USER_BY_IDENTITY = "SELECT user_id FROM user_identities " +
                "WHERE external_platform = :externalPlatform AND external_user_id_hash = :externalUserIdHash"

        // A single statement, so that a duplicate identity does not leave behind a user without identities.
        const val CREATE_USER_WITH_IDENTITY = "WITH new_user AS (INSERT INTO users DEFAULT VALUES RETURNING id) " +
                "INSERT INTO user_identities (user_id, external_platform, external_user_id_hash) " +
                "SELECT id, :externalPlatform, :externalUserIdHash FROM new_user " +
                "RETURNING user_id"

        fun userMapper(): (rs: ResultSet, _: Int) -> User {
            return { rs: ResultSet, _: Int -> User(rs.getLong("user_id")) }
        }
    }
}
