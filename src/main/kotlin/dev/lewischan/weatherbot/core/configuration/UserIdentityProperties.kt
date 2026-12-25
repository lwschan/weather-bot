package dev.lewischan.weatherbot.core.configuration

import org.springframework.boot.context.properties.ConfigurationProperties

// Not a data class, so that the key is not exposed through toString().
@ConfigurationProperties(prefix = "user-identity")
class UserIdentityProperties(
    /** Base64-encoded 32-byte key used to hash external user IDs. */
    val hmacKey: String
)
