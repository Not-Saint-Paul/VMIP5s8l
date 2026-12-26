package lab1

import kotlin.system.exitProcess
import lab1.presentation.cli.ExitCodeMapper
import org.springframework.boot.SpringApplication
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.context.ApplicationContextInitializer
import org.springframework.context.ConfigurableApplicationContext

@SpringBootApplication(proxyBeanMethods = false)
class AccessApplication

fun main(args: Array<String>) {
    val application = SpringApplication(AccessApplication::class.java).apply {
        setRegisterShutdownHook(false)
        // The CLI parser owns the raw arguments, including values that begin with "--".
        addInitializers(ApplicationContextInitializer<ConfigurableApplicationContext> { context ->
            context.beanFactory.registerSingleton("cliInvocation", CliInvocation(args.copyOf()))
        })
    }

    val result = try {
        SpringApplication.exit(application.run())
    } catch (problem: Exception) {
        databaseExitCode(problem) ?: ExitCodeMapper.APPLICATION_ERROR
    }
    exitProcess(result)
}

internal class CliInvocation(val arguments: Array<String>)
