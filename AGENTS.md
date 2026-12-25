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

Use the `Makefile` target when one exists (`make help` lists them). Call `./gradlew` directly only for tasks without a target.

| Task | Command |
| --- | --- |
| Full verification (same as CI) | `make build` |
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

Goal: stay on the latest stable version of everything, **including new major versions**. The exception is Kotlin and every other dependency managed by Spring Boot: these stay on the version Spring Boot bundles.

`gradle/libs.versions.toml` limits each dependency to a range (e.g. `4.+`), and the lockfiles pin the exact version. `make update-dependencies` only updates within those ranges, so check everything below when asked to check for or apply updates.

### Libraries within their ranges

```shell
make update-dependencies
git diff -- '*.lockfile'
```

No diff means everything is current within its range. Gradle caches dynamic versions for 24 hours, so very recent releases may not appear yet. If asked only to check, report the changes and ask before keeping them.

### New major versions

For each entry in `[versions]`, list the latest stable releases and compare them with the range. For example, for WireMock:

```shell
curl -fsS https://repo.maven.apache.org/maven2/org/wiremock/wiremock-standalone/maven-metadata.xml \
  | grep -oE '<version>[^<]+' | cut -d'>' -f2 | grep -viE 'alpha|beta|rc|-M[0-9]' | sort -V | tail -3
```

- The URL path is the module's group (dots become slashes) followed by its artifact name. `kotlin-telegram-bot` is on `https://jitpack.io` instead of Maven Central.
- Do not use the `<latest>` or `<release>` fields, which can name a pre-release.
- To upgrade, read the release notes and migration guide, widen the range in `gradle/libs.versions.toml`, then run `make update-dependencies`. Get the user's approval first, and keep major upgrades separate from routine updates.

### Spring Boot managed dependencies

**Never override a version managed by Spring Boot**, not even for a newer release or a security fix. These dependencies are updated only by updating Spring Boot. If one needs a fix sooner, tell the user instead of overriding it.

- Managed dependencies have no version in `gradle/libs.versions.toml` (e.g. Flyway, Jackson, PostgreSQL driver). Do not add one there, in `build.gradle.kts`, or through a version property or resolution rule.
- When adding a dependency, declare it without a version first. If it resolves, Spring Boot manages it, so leave the version out.

### Kotlin

Kotlin is also managed by Spring Boot, but its Gradle plugins need an explicit version. Keep `kotlin-lang`, which sets both the Kotlin plugins and the language version, in sync with the default of the Spring Boot version in use. Do not move to a newer Kotlin minor or major version before Spring Boot does. Check this after every Spring Boot or Kotlin update:

```shell
boot=$(grep -oE 'spring-boot-gradle-plugin:[^=]+' buildscript-gradle.lockfile | cut -d: -f2)
curl -fsS "https://repo.maven.apache.org/maven2/org/springframework/boot/spring-boot-dependencies/$boot/spring-boot-dependencies-$boot.pom" | grep '<kotlin.version>'
grep 'kotlin-gradle-plugin:' buildscript-gradle.lockfile
```

If the versions differ, change `kotlin-lang` to match Spring Boot and run `make update-dependencies`.

### Gradle

Compare `distributionUrl` in `gradle/wrapper/gradle-wrapper.properties` with the current release:

```shell
curl -fsS https://services.gradle.org/versions/current | grep -E '"(version|checksum)"'
```

To upgrade, pass both values: `make update-gradle new-version=<version> checksum=<checksum>`.

### GitHub Actions workflows

List each action used in `.github/workflows/` next to its latest release:

```shell
grep -rhoE 'uses: [^ ]+' .github/workflows | sort -u | while read -r _ ref; do
  echo "$ref -> $(gh api "repos/$(echo "${ref%@*}" | cut -d/ -f1,2)/releases/latest" --jq .tag_name </dev/null)"
done
```

Workflows pin major versions (e.g. `@v7`), so only a new major needs a change. Read its release notes for breaking changes before updating the workflow.

### Container images

Check Docker Hub for newer PostgreSQL tags (`docker-compose.yml`) and Temurin tags (`Dockerfile`). Keep the Temurin major version in line with `.java-version`.

### Rules and verification

- Never edit lockfiles by hand. Include every lockfile that changed.
- Keep each section of the catalog in alphabetical order.
- `build.gradle.kts` rejects pre-releases with the pattern `Beta|Alpha|RC|M`, which ignores case and matches **any version containing the letter "m"**. If a stable version is unexpectedly rejected, add an exemption next to the existing ones instead of removing the filter.
- After updating, run `make build` and review the lockfile diff for unexpected downgrades or removals. Summarize notable changes for the user.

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
3. **Verify** with the narrowest relevant tests while iterating, then run `make build` before finishing any code or dependency change. Documentation-only changes need neither tests nor a build.
4. **Report** what changed and what was verified. If a check could not run (e.g. Docker is unavailable), say so.
5. **Update this file** when a change makes it inaccurate.
