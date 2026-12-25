package dev.lewischan.weatherbot.core.configuration

import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Configuration

@Configuration
@EnableConfigurationProperties(UserIdentityProperties::class)
class UserIdentityConfiguration
