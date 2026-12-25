# Weather Bot for Telegram - Agent Instructions

Telegram bot that replies with current weather, forecasts and air quality for a location. This guide covers what agents and developers need to know that is not obvious from the code.

## 🛠️ Technical Stack

- **Language / runtime**: Kotlin on Java 25 (`.java-version`)
- **Framework**: Spring Boot 4 on Jetty (Tomcat is excluded), with virtual threads enabled
- **Build**: Gradle with Kotlin DSL, a version catalog and strict dependency locking
- **Database**: PostgreSQL, migrated with Flyway
- **Testing**: Kotest, MockK and WireMock
- **Integrations**: Telegram (`kotlin-telegram-bot`), Google Maps (geocoding and places), OpenMeteo and PirateWeather (REST)

Exact versions live in `gradle/libs.versions.toml` and the lockfiles. Do not duplicate them here.

## 🚀 Commands

| Task | Command |
| --- | --- |
| Full verification (same as CI) | `./gradlew build` |
| All tests | `./gradlew test` |
| One test class | `./gradlew test --tests "dev.lewischan.weatherbot.core.weather.model.ConditionTest"` |
| Run locally | `make dev-run` |
| Build local image | `make build-dev-image` |

- **Integration tests need Docker running**: Spring Boot starts PostgreSQL from `docker-compose.yml`. WireMock binds to port 8080, so that port must be free.
- **`make dev-run` starts a real bot**: it reads `.env.development` (see `.env.example`), connects to Telegram with that token and overwrites the bot's published command list. Ask the user before running it.
- **CI** builds every PR and runs a SonarCloud scan. Pushes to `main` also publish a container image.

## 🏗️ Architecture

Packages under `dev.lewischan.weatherbot` are organized by ownership:

| Package | Contents |
| --- | --- |
| `core` | Entry point, domain, repositories, services and infrastructure. Platform-independent. |
| `core.location`, `core.weather` | `LocationService` and `WeatherService` contracts and their shared models |
| `platforms.telegram` | Bot setup, webhook controller, command handlers and Telegram extensions |
| `providers.location.googlemaps` | Google Maps implementation of `LocationService` |
| `providers.weather.openmeteo`, `providers.weather.pirateweather` | Weather API configuration, response models and `WeatherService` implementations |

- `core` must not depend on `platforms` or `providers`.
- Telegram handlers inject concrete weather services (e.g. `OpenMeteoWeatherService`), because `WeatherService` has more than one implementation.
- Tests mirror the production packages. Shared test infrastructure is in `core.test`.

### Adding a Telegram command

1. Extend the abstract class `CommandHandler`, or `BaseCurrentWeatherCommandHandler` / `BaseForecastWeatherCommandHandler` for weather commands.
2. Annotate it with `@Component`. It is then registered with the dispatcher and published in the command list automatically.
3. Check the ordering in `HelpCommandHandler`, which sorts some commands explicitly.

## 🔑 Key Conventions

- **Telegram replies**: use the `Bot.replyMessage` extension, not `sendMessage`. It throws on API errors instead of silently ignoring them.
- **Repositories**: use Spring `JdbcClient` with manual `ResultSet` mapping. Do not introduce an ORM.
- **REST clients**: follow the `RestClient` setup in `OpenMeteoApiConfiguration`, including timeouts.
- **Google Maps**: use the official SDKs, `google-maps-services` for geocoding and `google-maps-places` for places. Reading a new place field also requires adding it to the field mask in `GoogleMapsServicesConfiguration`. Check current documentation before changing API usage.
- **Configuration**: bind settings through `@ConfigurationProperties` classes and `ENV_*` variables. Never hardcode API keys, and never print or commit `.env.development`. Add new variables to `.env.example`, and to `application-test.yaml` if tests need them.
- **Migrations**: add `V<N>__<description>.sql` to `src/main/resources/db/migration/`. Never edit an existing migration.
- **Tests**: unit tests are named `*Test`. Integration tests are named `*IntTest` and extend `BaseIntTest` when they need the shared Spring context. Mocked API responses (JSON) are in `src/test/resources/`. Tests must not call real external APIs.

## 📦 Dependency Updates

Most catalog versions are dynamic (e.g. `4.+`), and the lockfiles pin what is actually used. An update within a range therefore changes only the lockfiles, while a version outside the range is never reported. Check both.

### 1. Check for updates within the allowed ranges

This resolves the committed build in a temporary copy, leaving the working tree untouched. Run it from the repository root:

```shell
tmp=$(mktemp -d)
git archive HEAD | tar -x -C "$tmp"
"$tmp/gradlew" -p "$tmp" dependencies --write-locks --refresh-dependencies -q > /dev/null
for f in *.lockfile; do diff "$f" "$tmp/$f"; done
```

No diff output from a successful run means everything is current within its range. `--refresh-dependencies` matters: Gradle otherwise caches dynamic versions for 24 hours.

### 2. Check for updates outside the ranges

- **Catalog versions**: compare each entry in `[versions]` with the versions listed in its `maven-metadata.xml` on Maven Central (JitPack for `kotlin-telegram-bot`). Do not rely on the `<latest>` or `<release>` fields, which can name a pre-release. `kotlin-lang` is held to a minor version, so new Kotlin minors only show up here.
- **Gradle**: compare `gradle-wrapper.properties` with <https://services.gradle.org/versions/current>, which also provides the `checksum`.
- **GitHub Actions**: compare the major versions in `.github/workflows/` with each action's latest release.
- **Container images**: check the PostgreSQL tag in `docker-compose.yml` and the Temurin tags in `Dockerfile`.

If asked only to check, stop here. Report current version, available version, and whether each update is a patch, minor or major.

### 3. Apply updates

- **All updates within the ranges**: `make update-dependencies`. If step 1 found updates that this misses, run `./gradlew dependencies --write-locks --refresh-dependencies` instead.
- **One dependency**: `./gradlew dependencies --update-locks 'io.mockk:*'`
- **Outside a range**: read the release notes and migration guide, edit `gradle/libs.versions.toml`, then run `make update-dependencies`. Get the user's approval before a major upgrade, and keep it separate from routine updates.
- **Gradle**: `make update-gradle new-version=<version> checksum=<sha256>`. Both arguments are required.

Rules:

- Never edit lockfiles by hand. Commit every lockfile that changed.
- Catalog entries without a version are managed by the Spring Boot BOM. Do not pin them individually unless there is a specific reason, such as a security fix.
- Keep each section of the catalog in alphabetical order.
- `build.gradle.kts` rejects pre-releases with the pattern `Beta|Alpha|RC|M`, which ignores case and matches **any version containing the letter "m"**. If a stable version is unexpectedly rejected, add an exemption next to the existing ones instead of removing the filter.

### 4. Verify

Run `./gradlew build`, then review the lockfile diff for unexpected downgrades, removals or major version changes. Summarize notable changes for the user.

## ⚠️ Git & Source Control Rules

- **Never commit or push** unless the user explicitly asks.
- **Never change files on `main`**. Create a focused branch first, or continue on the user's existing feature branch.
- **Preserve unrelated user changes**. Do not overwrite or revert files outside the requested scope.
- **No destructive Git commands**, such as `git reset --hard` or `git checkout --`, unless the user explicitly requests them.
- **Show the diff** before asking to commit.
- **Commit messages** use a conventional prefix, e.g. `feat:`, `refactor:`, `chore:`.

## 🤖 Agent Workflow

1. **Research** the relevant services and handlers, and propose a plan for non-trivial changes.
2. **Implement** the change, adding or updating Kotest specs for any change in behavior.
3. **Verify** with the narrowest relevant tests while iterating, then run `./gradlew build` before finishing any code or dependency change. Documentation-only changes need neither tests nor a build.
4. **Report** what changed and what was verified. If a check could not run (e.g. Docker is unavailable), say so.
5. **Update this file** when a change makes it inaccurate.
