package dev.lewischan.weatherbot.platforms.telegram.service

import dev.lewischan.weatherbot.core.domain.ExternalPlatform
import dev.lewischan.weatherbot.core.domain.User
import dev.lewischan.weatherbot.core.service.UserService
import org.springframework.stereotype.Service

@Service
class TelegramUserService(
    private val userService: UserService
) {

    fun findByExternalUserId(externalUserId: Long): User? =
        userService.findByExternalUserId(ExternalPlatform.TELEGRAM, externalUserId.toString())

    fun findOrCreateUser(externalUserId: Long): User =
        userService.findOrCreateUser(ExternalPlatform.TELEGRAM, externalUserId.toString())
}
