package dev.lewischan.weatherbot.core.service

import dev.lewischan.weatherbot.core.domain.ExternalPlatform
import dev.lewischan.weatherbot.core.domain.User
import dev.lewischan.weatherbot.core.helper.ExternalUserIdHasher
import dev.lewischan.weatherbot.core.repository.UserRepository
import org.springframework.dao.DuplicateKeyException
import org.springframework.stereotype.Service

@Service
class UserService(
    private val userRepository: UserRepository,
    private val externalUserIdHasher: ExternalUserIdHasher
) {

    fun findByExternalUserId(externalPlatform: ExternalPlatform, externalUserId: String): User? {
        val hash = externalUserIdHasher.hash(externalPlatform, externalUserId)
        return userRepository.findByExternalUserIdHash(externalPlatform, hash)
    }

    fun findOrCreateUser(externalPlatform: ExternalPlatform, externalUserId: String): User {
        val hash = externalUserIdHasher.hash(externalPlatform, externalUserId)
        return userRepository.findByExternalUserIdHash(externalPlatform, hash)
            ?: try {
                userRepository.createUser(externalPlatform, hash)
            } catch (exception: DuplicateKeyException) {
                // Another request created the same user after the lookup.
                userRepository.findByExternalUserIdHash(externalPlatform, hash) ?: throw exception
            }
    }
}
