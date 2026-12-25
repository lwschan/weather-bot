package dev.lewischan.weatherbot.core.migration

import dev.lewischan.weatherbot.core.test.BaseIntTest
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import org.flywaydb.core.Flyway
import org.springframework.jdbc.core.simple.JdbcClient
import java.util.UUID
import javax.sql.DataSource

class UserIdentitiesMigrationIntTest(
    private val dataSource: DataSource,
    private val jdbcClient: JdbcClient
) : BaseIntTest({

    val schema = "migration_test_${UUID.randomUUID().toString().replace("-", "")}"

    fun migrateTo(version: String) {
        Flyway.configure()
            .dataSource(dataSource)
            .schemas(schema)
            .target(version)
            .load()
            .migrate()
    }

    fun rows(table: String): List<Map<String, Any?>> =
        jdbcClient.sql("SELECT * FROM $schema.$table").query().listOfRows()

    afterSpec {
        jdbcClient.sql("DROP SCHEMA IF EXISTS $schema CASCADE").update()
    }

    test("V5 should drop the old identity columns and keep existing users and default locations") {
        val externalUserId = UUID.randomUUID()
        migrateTo("4")
        jdbcClient.sql(
            "INSERT INTO $schema.users (external_platform, external_user_id, external_id) " +
                    "VALUES ('TELEGRAM', :externalUserId, 'external-id')"
        ).param("externalUserId", externalUserId).update()
        jdbcClient.sql(
            "INSERT INTO $schema.user_default_locations (user_id, address, latitude, longitude) " +
                    "SELECT id, 'Address', 1, 2 FROM $schema.users"
        ).update()
        val usersBefore = rows("users")
        val locationsBefore = rows("user_default_locations")

        migrateTo("5")

        usersBefore shouldHaveSize 1
        locationsBefore shouldHaveSize 1
        rows("users") shouldBe usersBefore.map { user ->
            user.filterKeys { it in setOf("id", "created_on") }
        }
        rows("user_default_locations") shouldBe locationsBefore
        rows("user_identities") shouldHaveSize 0
    }

})
