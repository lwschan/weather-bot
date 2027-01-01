package dev.lewischan.weatherbot.platforms.telegram.handler

import com.github.kotlintelegrambot.Bot
import com.github.kotlintelegrambot.entities.ChatId
import com.github.kotlintelegrambot.entities.Message
import com.github.kotlintelegrambot.entities.ReplyParameters
import dev.lewischan.weatherbot.core.domain.ExternalPlatform
import dev.lewischan.weatherbot.core.service.UserDefaultLocationService
import dev.lewischan.weatherbot.core.service.UserService
import dev.lewischan.weatherbot.core.test.BaseIntTest
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.mockk.clearMocks
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.security.SecureRandom

class SetDefaultLocationCommandHandlerIntTest(
    private val setDefaultLocationCommandHandler: CommandHandler,
    private val bot: Bot,
    private val userService: UserService,
    private val userDefaultLocationService: UserDefaultLocationService
) : BaseIntTest({

    val random = SecureRandom()

    beforeEach {
        every { bot.getMe().get().username } returns "test_bot"
    }

    afterEach {
        clearMocks(bot)
    }

    context("when a valid message is received") {
        val chatId = random.nextLong(1, Long.MAX_VALUE)
        val messageId = random.nextLong(1, Long.MAX_VALUE)
        val userId = random.nextLong(1, Long.MAX_VALUE)
        val addressQuery = "Stamford Bridge, London"

        val message = mockk<Message>()
        every { message.chat.id } returns chatId
        every { message.text } returns "/s $addressQuery"
        every { message.messageId } returns messageId
        every { message.from!!.id } returns userId

        test("it should create user and save default location") {
            setDefaultLocationCommandHandler.execute(message)

            val user = userService.findByExternalUserId(ExternalPlatform.TELEGRAM, userId.toString())
            user shouldNotBe null

            val defaultLocation = userDefaultLocationService.findByUserId(user!!.id)
            defaultLocation shouldNotBe null
            defaultLocation!!.location.address shouldBe "Stamford Bridge, York YO41, UK"
            defaultLocation.location.latitude shouldBe 53.990129
            defaultLocation.location.longitude shouldBe -0.9140249

            verify(exactly = 1) {
                bot.sendMessage(
                    chatId = ChatId.fromId(chatId),
                    replyParameters = ReplyParameters(messageId = messageId),
                    text = match {
                        it shouldBe "Saved Stamford Bridge, York YO41, UK as your default location."
                        true
                    }
                )
            }
        }

        test("when user already exists, it should just save default location") {
            val user = userService.findByExternalUserId(ExternalPlatform.TELEGRAM, userId.toString())
            user shouldNotBe null

            setDefaultLocationCommandHandler.execute(message)

            val defaultLocation = userDefaultLocationService.findByUserId(user!!.id)
            defaultLocation shouldNotBe null
            defaultLocation!!.location.address shouldBe "Stamford Bridge, York YO41, UK"
            defaultLocation.location.latitude shouldBe 53.990129
            defaultLocation.location.longitude shouldBe -0.9140249

            verify(exactly = 1) {
                bot.sendMessage(
                    chatId = ChatId.fromId(chatId),
                    replyParameters = ReplyParameters(messageId = messageId),
                    text = match {
                        it shouldBe "Saved Stamford Bridge, York YO41, UK as your default location."
                        true
                    }
                )
            }
        }
    }

    context("when command does not contain an address") {
        val chatId = random.nextLong(1, Long.MAX_VALUE)
        val messageId = random.nextLong(1, Long.MAX_VALUE)
        val userId = random.nextLong(1, Long.MAX_VALUE)

        val message = mockk<Message>()
        every { message.chat.id } returns chatId
        every { message.text } returns "/s"
        every { message.messageId } returns messageId
        every { message.from!!.id } returns userId

        test("it should return an error message") {
            setDefaultLocationCommandHandler.execute(message)

            verify(exactly = 1) {
                bot.sendMessage(
                    chatId = ChatId.fromId(chatId),
                    replyParameters = ReplyParameters(messageId = messageId),
                    text = match {
                        it shouldBe "Include an address along with this command to set it as your default location for weather requests."
                        true
                    }
                )
            }
        }
    }

    context("when address is invalid") {
        val chatId = random.nextLong(1, Long.MAX_VALUE)
        val messageId = random.nextLong(1, Long.MAX_VALUE)
        val userId = random.nextLong(1, Long.MAX_VALUE)
        val addressQuery = "Random Address"

        val message = mockk<Message>()
        every { message.chat.id } returns chatId
        every { message.text } returns "/s $addressQuery"
        every { message.messageId } returns messageId
        every { message.from!!.id } returns userId

        test("it should return an invalid address error message") {
            setDefaultLocationCommandHandler.execute(message)

            verify(exactly = 1) {
                bot.sendMessage(
                    chatId = ChatId.fromId(chatId),
                    replyParameters = ReplyParameters(messageId = messageId),
                    text = match {
                        it shouldBe "Error: could not find a valid address for $addressQuery."
                        true
                    }
                )
            }
        }
    }

})
