package dev.lewischan.weatherbot.core.configuration

import org.springframework.boot.context.properties.ConfigurationProperties
import java.util.Base64

// Not a data class, so that the key is not exposed through toString().
@ConfigurationProperties(prefix = "user-identity")
class UserIdentityProperties(hmacKey: String) {

    /** Key used to hash external user IDs, decoded from Base64. */
    val hmacKey: ByteArray = decodeKey(hmacKey)

    private fun decodeKey(encodedKey: String): ByteArray {
        // The cause is omitted because its message can reveal characters of the key.
        val decodedKey = runCatching { Base64.getDecoder().decode(encodedKey.trim()) }.getOrNull()
        require(decodedKey?.size == KEY_SIZE_BYTES) {
            "user-identity.hmac-key must be a Base64-encoded $KEY_SIZE_BYTES-byte key"
        }
        return decodedKey!!
    }

    private companion object {
        const val KEY_SIZE_BYTES = 32
    }
}
