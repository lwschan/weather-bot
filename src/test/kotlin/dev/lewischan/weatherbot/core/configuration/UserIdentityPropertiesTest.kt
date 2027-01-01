package dev.lewischan.weatherbot.core.configuration

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.FunSpec
import io.kotest.datatest.withData
import io.kotest.matchers.shouldBe
import java.util.Base64

class UserIdentityPropertiesTest : FunSpec({

    test("key should be decoded from Base64") {
        val key = ByteArray(32) { it.toByte() }

        UserIdentityProperties(Base64.getEncoder().encodeToString(key)).hmacKey shouldBe key
    }

    context("invalid keys should be rejected without exposing them") {
        withData(
            nameFn = { (description, _) -> description },
            "empty" to "",
            "not Base64" to "not-a-valid-key!",
            "too short" to Base64.getEncoder().encodeToString(ByteArray(31)),
            "too long" to Base64.getEncoder().encodeToString(ByteArray(33))
        ) { (_, key) ->
            val exception = shouldThrow<IllegalArgumentException> { UserIdentityProperties(key) }

            exception.message shouldBe "user-identity.hmac-key must be a Base64-encoded 32-byte key"
            exception.cause shouldBe null
        }
    }
})
