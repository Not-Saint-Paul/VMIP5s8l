package lab1

import java.nio.file.InvalidPathException
import java.nio.file.Path
import lab1.presentation.cli.HelpPrinter
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.autoconfigure.jdbc.JdbcConnectionDetails
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration

@Configuration(proxyBeanMethods = false)
class AccessConfiguration {
    @Bean
    fun h2ConnectionDetails(@Value("\${lab.db.path}") path: String): JdbcConnectionDetails {
        if (path.isBlank()) throw InvalidDatabasePath()
        val absolutePath = try {
            Path.of(path).toAbsolutePath().normalize().toString()
        } catch (problem: InvalidPathException) {
            throw InvalidDatabasePath(problem)
        }
        if (';' in absolutePath) throw InvalidDatabasePath()

        return object : JdbcConnectionDetails {
            override fun getJdbcUrl(): String = "jdbc:h2:file:$absolutePath"
            override fun getUsername(): String = "sa"
            override fun getPassword(): String = ""
        }
    }

    @Bean
    fun helpPrinter(): HelpPrinter = HelpPrinter(System.out)
}
