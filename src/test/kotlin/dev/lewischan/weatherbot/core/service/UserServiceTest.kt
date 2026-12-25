package dev.lewischan.weatherbot.core.service

import dev.lewischan.weatherbot.core.domain.ExternalPlatform
import dev.lewischan.weatherbot.core.domain.User
import dev.lewischan.weatherbot.core.helper.ExternalUserIdHasher
import dev.lewischan.weatherbot.core.repository.UserRepository
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import org.springframework.dao.DuplicateKeyException

class UserServiceTest : FunSpec({

    test("findOrCreateUser should return the existing user when another request creates it first") {
        val hash = ByteArray(32)
        val hasher = mockk<ExternalUserIdHasher>()
        val repository = mockk<UserRepository>()
        every { hasher.hash(ExternalPlatform.TELEGRAM, "1") } returns hash
        every { repository.findByExternalUserIdHash(ExternalPlatform.TELEGRAM, hash) } returnsMany listOf(null, User(42))
        every { repository.createUser(ExternalPlatform.TELEGRAM, hash) } throws DuplicateKeyException("duplicate")

        UserService(repository, hasher).findOrCreateUser(ExternalPlatform.TELEGRAM, "1") shouldBe User(42)
    }
})
