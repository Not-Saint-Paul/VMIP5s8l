package lab1

import jakarta.persistence.PersistenceException
import java.sql.SQLException
import java.sql.SQLNonTransientConnectionException
import java.sql.SQLTransientConnectionException
import lab1.presentation.cli.ExitCodeMapper
import org.flywaydb.core.api.FlywayException
import org.springframework.dao.DataAccessException
import org.springframework.transaction.TransactionException

internal class InvalidDatabasePath(cause: Throwable? = null) : IllegalArgumentException("Invalid H2 file path", cause)

internal fun databaseExitCode(failure: Throwable): Int? {
    val causes = generateSequence(failure) { it.cause }.toList()
    if (causes.any {
        it is InvalidDatabasePath || it is SQLNonTransientConnectionException ||
            it is SQLTransientConnectionException || (it is SQLException && it.sqlState?.startsWith("08") == true)
    }) {
        return ExitCodeMapper.DATABASE_CONNECTION_ERROR
    }
    if (causes.any {
        it is SQLException || it is FlywayException || it is DataAccessException ||
            it is TransactionException || it is PersistenceException
    }) {
        return ExitCodeMapper.DATABASE_QUERY_ERROR
    }
    return null
}
