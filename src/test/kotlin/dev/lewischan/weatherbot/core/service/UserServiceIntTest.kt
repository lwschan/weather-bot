package dev.lewischan.weatherbot.core.service

import dev.lewischan.weatherbot.core.domain.ExternalPlatform
import dev.lewischan.weatherbot.core.test.BaseIntTest
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.longs.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import java.security.SecureRandom
import java.util.concurrent.Callable
import java.util.concurrent.Executors

class UserServiceIntTest(
    private val userService: UserService
) : BaseIntTest({

    val random = SecureRandom()

    fun randomExternalUserId() = random.nextLong(1, Long.MAX_VALUE).toString()

    test("findByExternalUserId should return null for an unknown user") {
        userService.findByExternalUserId(ExternalPlatform.TELEGRAM, randomExternalUserId()) shouldBe null
    }

    test("findOrCreateUser should create a user once and then return it") {
        val externalUserId = randomExternalUserId()
        val user = userService.findOrCreateUser(ExternalPlatform.TELEGRAM, externalUserId)

        user.id shouldBeGreaterThan 0
        userService.findOrCreateUser(ExternalPlatform.TELEGRAM, externalUserId) shouldBe user
        userService.findByExternalUserId(ExternalPlatform.TELEGRAM, externalUserId) shouldBe user
    }

    test("concurrent findOrCreateUser calls should return the same user") {
        val externalUserId = randomExternalUserId()
        val users = Executors.newVirtualThreadPerTaskExecutor().use { executor ->
            executor.invokeAll(List(20) { Callable { userService.findOrCreateUser(ExternalPlatform.TELEGRAM, externalUserId) } })
                .map { it.get() }
        }

        users.toSet() shouldHaveSize 1
    }

})
