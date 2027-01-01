package dev.lewischan.weatherbot.core.repository

import dev.lewischan.weatherbot.core.domain.ExternalPlatform
import dev.lewischan.weatherbot.core.test.BaseIntTest
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.longs.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import org.springframework.dao.DuplicateKeyException
import org.springframework.jdbc.core.simple.JdbcClient
import java.util.UUID

class UserRepositoryIntTest(
    private val userRepository: UserRepository,
    private val jdbcClient: JdbcClient
) : BaseIntTest({

    fun countUsers(): Long = jdbcClient.sql("SELECT COUNT(*) FROM users").query(Long::class.java).single()

    test("created user should be found by its identity") {
        val hash = UUID.randomUUID().toString()
        val createdUser = userRepository.createUser(ExternalPlatform.TELEGRAM, hash)

        createdUser.id shouldBeGreaterThan 0
        userRepository.findByExternalUserIdHash(ExternalPlatform.TELEGRAM, hash) shouldBe createdUser
    }

    test("creating a duplicate identity should fail without leaving behind a user") {
        val hash = UUID.randomUUID().toString()
        userRepository.createUser(ExternalPlatform.TELEGRAM, hash)
        val userCount = countUsers()

        shouldThrow<DuplicateKeyException> {
            userRepository.createUser(ExternalPlatform.TELEGRAM, hash)
        }
        countUsers() shouldBe userCount
    }

    test("identities on different platforms should resolve to the same user") {
        val telegramHash = UUID.randomUUID().toString()
        val otherHash = UUID.randomUUID().toString()
        val user = userRepository.createUser(ExternalPlatform.TELEGRAM, telegramHash)

        // Only one platform exists in the enum, so the second identity is inserted and read directly.
        jdbcClient.sql(
            "INSERT INTO user_identities (user_id, external_platform, external_user_id_hash) " +
                    "VALUES (:userId, 'OTHER', :hash)"
        ).param("userId", user.id).param("hash", otherHash).update()

        jdbcClient.sql("SELECT user_id FROM user_identities WHERE external_platform = 'OTHER' AND external_user_id_hash = :hash")
            .param("hash", otherHash)
            .query(Long::class.java)
            .single() shouldBe user.id
        userRepository.findByExternalUserIdHash(ExternalPlatform.TELEGRAM, telegramHash) shouldBe user
        userRepository.findByExternalUserIdHash(ExternalPlatform.TELEGRAM, otherHash) shouldBe null
    }

    test("unknown identity should return null") {
        userRepository.findByExternalUserIdHash(ExternalPlatform.TELEGRAM, UUID.randomUUID().toString()) shouldBe null
    }

})
