package dev.lewischan.weatherbot.platforms.telegram.service

import dev.lewischan.weatherbot.core.test.BaseIntTest
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.longs.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import java.security.SecureRandom
import java.util.concurrent.Callable
import java.util.concurrent.Executors

class TelegramUserServiceIntTest(
    private val telegramUserService: TelegramUserService
) : BaseIntTest({

    val random = SecureRandom()

    test("findByExternalUserId should return null for an unknown user") {
        telegramUserService.findByExternalUserId(random.nextLong(1, Long.MAX_VALUE)) shouldBe null
    }

    test("findOrCreateUser should create a user once and then return it") {
        val externalUserId = random.nextLong(1, Long.MAX_VALUE)
        val user = telegramUserService.findOrCreateUser(externalUserId)

        user.id shouldBeGreaterThan 0
        telegramUserService.findOrCreateUser(externalUserId) shouldBe user
        telegramUserService.findByExternalUserId(externalUserId) shouldBe user
    }

    test("concurrent findOrCreateUser calls should return the same user") {
        val externalUserId = random.nextLong(1, Long.MAX_VALUE)
        val users = Executors.newVirtualThreadPerTaskExecutor().use { executor ->
            executor.invokeAll(List(20) { Callable { telegramUserService.findOrCreateUser(externalUserId) } })
                .map { it.get() }
        }

        users.toSet() shouldHaveSize 1
    }

})
