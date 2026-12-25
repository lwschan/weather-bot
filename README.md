# Weather Bot for Telegram

## Dependency Management

Dependencies are locked using gradle. To update a dependency, modify the version in 
[/gradle/libs.versions.toml](/gradle/libs.versions.toml), and update the lock files using the following command.

```shell
make update-dependencies
```

## Gradle

To update Gradle, replace `$(NEW-VERSION)` with the version to update to.

```shell
make update-gradle new-version=$(NEW-VERSION)
```

## Environment Variables

These variables must be set for the bot to function normally.

```dotenv
# Google Maps API Key
ENV_GOOGLE_MAPS_PLATFORM_API_KEY=google-maps-geocoding-api-key

# Database Configuration
ENV_DB_HOST=postgres-database-host
ENV_DB_PORT=postgres-database-port
ENV_DB_NAME=postgres-database-name
ENV_DB_USERNAME=postgres-database-username
ENV_DB_PASSWORD=postgres-database-password

# Telegram Bot Configuration
ENV_TELEGRAM_BOT_API_TOKEN=telegram-bot-api-token
ENV_TELEGRAM_BOT_SERVER_HOSTNAME=telegram-bot-server-hostname
ENV_TELEGRAM_BOT_USE_WEBHOOK=true-or-false
ENV_TELEGRAM_BOT_WEBHOOK_SECRET_TOKEN=secret-token

# User Identity Configuration
ENV_USER_ID_HMAC_KEY=base64-encoded-32-byte-key
```

### User ID HMAC key

External user IDs (e.g. Telegram user IDs) are only stored as HMAC-SHA-256 hashes. Generate a separate key for each
environment:

```shell
openssl rand -base64 32
```

Back up the production key separately from the database, and do not change it. If the key is lost or changed, existing
users can no longer be matched to their saved data.
