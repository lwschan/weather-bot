package dev.lewischan.weatherbot.core.helper

import dev.lewischan.weatherbot.core.configuration.UserIdentityProperties
import dev.lewischan.weatherbot.core.domain.ExternalPlatform
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.datatest.withData
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import java.util.Base64

class ExternalUserIdHasherTest : FunSpec({

    fun hasher(key: String) = ExternalUserIdHasher(UserIdentityProperties(key))

    val testKey = "dGVzdC11c2VyLWlkLWhtYWMta2V5LTMyLWJ5dGVzISE="

    test("hash should match an HMAC-SHA-256 value computed with OpenSSL") {
        val hash = hasher(testKey).hash(ExternalPlatform.TELEGRAM, "129847128")

        hash shouldBe "7Mokg3n6DMRXamHMCYX934SKAn5bicON9H2PiCP1jck="
    }

    test("hash should depend on the external user ID and the key") {
        val otherKey = Base64.getEncoder().encodeToString(ByteArray(32))
        val hash = hasher(testKey).hash(ExternalPlatform.TELEGRAM, "129847128")

        hasher(testKey).hash(ExternalPlatform.TELEGRAM, "89174194") shouldNotBe hash
        hasher(otherKey).hash(ExternalPlatform.TELEGRAM, "129847128") shouldNotBe hash
    }

    context("invalid keys should be rejected without exposing them") {
        withData(
            nameFn = { (description, _) -> description },
            "empty" to "",
            "not Base64" to "not-a-valid-key!",
            "too short" to Base64.getEncoder().encodeToString(ByteArray(31)),
            "too long" to Base64.getEncoder().encodeToString(ByteArray(33))
        ) { (_, key) ->
            val exception = shouldThrow<IllegalArgumentException> { hasher(key) }

            exception.message shouldBe "user-identity.hmac-key must be a Base64-encoded 32-byte key"
            exception.cause shouldBe null
        }
    }
})
