package lab1

import lab1.presentation.cli.CliApplication
import lab1.presentation.cli.ExitCodeMapper
import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.CommandLineRunner
import org.springframework.boot.ExitCodeGenerator
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.stereotype.Component
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.support.TransactionTemplate

@Component
@ConditionalOnProperty(name = ["lab.cli.enabled"], havingValue = "true", matchIfMissing = true)
internal class AccessCommandLineRunner(
    private val cli: CliApplication,
    transactions: PlatformTransactionManager,
    private val invocation: CliInvocation,
    @Value("\${lab.db.initialize-only:false}") private val initializeOnly: Boolean
) : CommandLineRunner, ExitCodeGenerator {
    private val logger = LoggerFactory.getLogger(AccessCommandLineRunner::class.java)
    private val readTransaction = TransactionTemplate(transactions).apply {
        isReadOnly = true
    }
    private var resultCode = ExitCodeMapper.APPLICATION_ERROR

    override fun run(vararg args: String) {
        if (initializeOnly) {
            resultCode = 0
            logger.info("Database migrations checked")
            return
        }

        resultCode = try {
            checkNotNull(readTransaction.execute { cli.execute(invocation.arguments) })
        } catch (problem: RuntimeException) {
            val code = databaseExitCode(problem) ?: throw problem
            logger.warn("Database operation failed with exit code {}", code)
            code
        }
        logger.info("CLI completed with exit code {}", resultCode)
    }

    override fun getExitCode(): Int = resultCode
}
