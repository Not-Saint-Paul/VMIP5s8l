package db.migration

import org.flywaydb.core.api.FlywayException
import org.flywaydb.core.api.migration.BaseJavaMigration
import org.flywaydb.core.api.migration.Context

class V3__Import_legacy_data : BaseJavaMigration() {
    override fun migrate(context: Context) {
        context.connection.createStatement().use { statement ->
            val legacyTables = statement.executeQuery(
                """
                SELECT COUNT(*) FROM information_schema.tables
                WHERE table_schema = 'PUBLIC'
                    AND table_name IN ('APP_USER', 'ACCESS_RESOURCE', 'RESOURCE_PERMISSION')
                """.trimIndent()
            ).use { rows ->
                rows.next()
                rows.getInt(1)
            }
            if (legacyTables == 0) return
            if (legacyTables != 3) throw FlywayException("Incomplete legacy access-control schema")

            statement.executeUpdate(
                """
                INSERT INTO access_users (username, salt_hex, password_hash_hex)
                SELECT login, salt_hex, password_hash_hex FROM app_user
                """.trimIndent()
            )
            statement.executeUpdate(
                """
                INSERT INTO access_resources (resource_path, max_volume)
                SELECT resource_path, max_volume FROM access_resource
                """.trimIndent()
            )
            statement.executeUpdate(
                """
                UPDATE access_resources new_resource
                SET parent_id = (
                    SELECT parent.id FROM access_resource legacy
                    JOIN access_resources parent ON parent.resource_path = legacy.parent_path
                    WHERE legacy.resource_path = new_resource.resource_path
                )
                """.trimIndent()
            )
            statement.executeUpdate(
                """
                INSERT INTO access_permissions (resource_id, user_id, action_name)
                SELECT resource.id, account.id, legacy.action_name FROM resource_permission legacy
                JOIN access_resources resource ON resource.resource_path = legacy.resource_path
                JOIN access_users account ON account.username = legacy.user_login
                """.trimIndent()
            )
        }
    }
}
