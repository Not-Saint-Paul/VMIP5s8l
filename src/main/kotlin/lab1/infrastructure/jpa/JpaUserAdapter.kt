package lab1.infrastructure.jpa

import lab1.application.port.UserRepository
import lab1.domain.model.User
import org.springframework.stereotype.Repository

@Repository
class JpaUserAdapter(private val users: UserJpaRepository) : UserRepository {
    override fun findByLogin(login: String): User? =
        users.findByUsername(login)?.let { User(it.username, it.saltHex, it.passwordHashHex) }
}
