package dev.lewischan.weatherbot.core.repository

import dev.lewischan.weatherbot.core.domain.ExternalPlatform
import dev.lewischan.weatherbot.core.domain.User

interface UserRepository {

    fun findByExternalUserIdHash(externalPlatform: ExternalPlatform, externalUserIdHash: ByteArray): User?

    /**
     * Creates a user together with its first identity.
     *
     * @throws org.springframework.dao.DuplicateKeyException if the identity already exists
     */
    fun createUser(externalPlatform: ExternalPlatform, externalUserIdHash: ByteArray): User
}
