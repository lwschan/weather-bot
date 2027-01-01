package dev.lewischan.weatherbot.core.domain

/**
 * Names are stored in the database and are part of the hashed external user ID, so they must not be renamed.
 */
enum class ExternalPlatform {
    TELEGRAM
}
