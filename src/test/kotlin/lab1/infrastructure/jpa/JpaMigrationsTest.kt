package lab1.infrastructure.jpa

import java.nio.file.Path
import java.sql.DriverManager
import lab1.AccessApplication
import lab1.domain.entity.PermissionEntity
import lab1.domain.entity.ResourceEntity
import lab1.domain.entity.UserEntity
import lab1.domain.model.Action
import lab1.presentation.cli.CliApplication
import org.flywaydb.core.Flyway
import org.h2.tools.RunScript
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.springframework.boot.builder.SpringApplicationBuilder
import org.springframework.context.ConfigurableApplicationContext
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.support.TransactionTemplate

class JpaMigrationsTest {
    @TempDir
    lateinit var directory: Path

    @Test
    fun `creates a fresh schema and persists new users resources and permissions via JPA`() {
        contextFor(directory.resolve("fresh")).use { context ->
            val flyway = context.getBean(Flyway::class.java)
            val users = context.getBean(UserJpaRepository::class.java)
            val resources = context.getBean(ResourceJpaRepository::class.java)
            val permissions = context.getBean(PermissionJpaRepository::class.java)
            val alice = requireNotNull(users.findByUsername("alice"))
            val aliceId = requireNotNull(alice.id)
            assertEquals("4", flyway.info().current().version.version)
            assertTrue(resources.existsByTitle("A.B.C"))
            assertEquals(3, permissions.findAllByUserId(aliceId).size)
            assertEquals(0, flyway.migrate().migrationsExecuted)
            assertEquals(3L, users.count())

            val user = users.saveAndFlush(UserEntity("new_user", alice.saltHex, alice.passwordHashHex))
            val parent = resources.saveAndFlush(ResourceEntity("Root", 12))
            val child = resources.saveAndFlush(ResourceEntity("Root.Child", 4, parent))
            val grant = permissions.saveAndFlush(PermissionEntity(parent, user, Action.READ))
            assertNotNull(user.id)
            assertNotNull(child.id)
            assertNotNull(grant.id)
            assertTrue(resources.existsByTitle("Root.Child"))
            assertEquals(1, permissions.findAllByUserId(requireNotNull(user.id)).size)

            assertEquals(0, checkAccess(context, "new_user", "read", "Root.Child", 4))
            assertEquals(8, checkAccess(context, "new_user", "read", "Root.Child", 5))
            assertEquals(5, checkAccess(context, "new_user", "write", "Root.Child", 1))
            assertEquals(6, checkAccess(context, "new_user", "read", "Root.Unknown", 1))
        }
    }

    @Test
    fun `imports prior data and does not restore demo settings during later starts`() {
        val database = directory.resolve("legacy")
        val scripts = requireNotNull(javaClass.getResourceAsStream("/lab7-init.sql"))
        DriverManager.getConnection("jdbc:h2:file:$database", "sa", "").use { connection ->
            scripts.bufferedReader().use { RunScript.execute(connection, it)?.close() }
            connection.createStatement().use { statement ->
                statement.executeUpdate("UPDATE access_resource SET max_volume = 6 WHERE resource_path = 'A.B.C'")
                statement.executeUpdate(
                    "INSERT INTO resource_permission (resource_path, user_login, action_name) VALUES ('D', 'alice', 'READ')"
                )
            }
            connection.commit()
        }

        contextFor(database).use { context ->
            val flyway = context.getBean(Flyway::class.java)
            val users = context.getBean(UserJpaRepository::class.java)
            val permissions = context.getBean(PermissionJpaRepository::class.java)
            val aliceId = requireNotNull(users.findByUsername("alice")?.id)

            assertEquals("4", flyway.info().current().version.version)
            assertEquals(3L, users.count())
            assertEquals(4, permissions.findAllByUserId(aliceId).size)
            assertEquals(0, checkAccess(context, "alice", "read", "D", 1))
            assertEquals(0, checkAccess(context, "alice", "read", "A.B.C", 6))
            assertEquals(8, checkAccess(context, "alice", "read", "A.B.C", 7))
            assertEquals(0, flyway.migrate().migrationsExecuted)
            assertEquals(8, checkAccess(context, "alice", "read", "A.B.C", 7))
        }
    }

    private fun contextFor(path: Path): ConfigurableApplicationContext =
        SpringApplicationBuilder(AccessApplication::class.java)
            .registerShutdownHook(false)
            .run(
                "--lab.db.path=$path",
                "--lab.log.file=${directory.resolve("access.log")}",
                "--lab.cli.enabled=false"
            )

    private fun checkAccess(
        context: ConfigurableApplicationContext,
        login: String,
        action: String,
        resource: String,
        volume: Int
    ): Int {
        val cli = context.getBean(CliApplication::class.java)
        val transaction = TransactionTemplate(context.getBean(PlatformTransactionManager::class.java))
        return checkNotNull(transaction.execute {
            cli.execute(arrayOf("-l", login, "-p", "qwerty", "-a", action, "-r", resource, "-v", volume.toString()))
        })
    }
}
