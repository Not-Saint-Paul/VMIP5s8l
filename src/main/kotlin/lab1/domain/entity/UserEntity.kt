package lab1.domain.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.OneToMany
import jakarta.persistence.Table

@Entity
@Table(name = "access_users")
open class UserEntity(
    @field:Column(name = "username", nullable = false, unique = true, columnDefinition = "VARCHAR")
    open var username: String,
    @field:Column(name = "salt_hex", nullable = false, length = 32)
    open var saltHex: String,
    @field:Column(name = "password_hash_hex", nullable = false, length = 64)
    open var passwordHashHex: String
) {
    @field:Id
    @field:GeneratedValue(strategy = GenerationType.IDENTITY)
    open var id: Long? = null
        protected set

    @field:OneToMany(mappedBy = "user")
    open var permissions: MutableList<PermissionEntity> = mutableListOf()
        protected set
}
