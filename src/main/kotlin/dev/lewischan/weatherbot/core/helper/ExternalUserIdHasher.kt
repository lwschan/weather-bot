package dev.lewischan.weatherbot.core.helper

import dev.lewischan.weatherbot.core.configuration.UserIdentityProperties
import dev.lewischan.weatherbot.core.domain.ExternalPlatform
import org.springframework.stereotype.Component
import java.util.Base64
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

@Component
class ExternalUserIdHasher(properties: UserIdentityProperties) {

    private val key = SecretKeySpec(decodeKey(properties.hmacKey), ALGORITHM)

    /**
     * Returns the HMAC-SHA-256 hash in standard Base64 with padding. Stored hashes are matched as text, so the
     * encoding must not change.
     */
    fun hash(externalPlatform: ExternalPlatform, externalUserId: String): String {
        // Mac is not thread-safe, so a new instance is used for each hash.
        val mac = Mac.getInstance(ALGORITHM)
        mac.init(key)
        val hash = mac.doFinal("${externalPlatform.name}:$externalUserId".toByteArray())
        return Base64.getEncoder().encodeToString(hash)
    }

    private fun decodeKey(encodedKey: String): ByteArray {
        // The cause is omitted because its message can reveal characters of the key.
        val decodedKey = runCatching { Base64.getDecoder().decode(encodedKey.trim()) }.getOrNull()
        require(decodedKey?.size == KEY_SIZE_BYTES) {
            "user-identity.hmac-key must be a Base64-encoded $KEY_SIZE_BYTES-byte key"
        }
        return decodedKey!!
    }

    private companion object {
        const val ALGORITHM = "HmacSHA256"
        const val KEY_SIZE_BYTES = 32
    }
}
