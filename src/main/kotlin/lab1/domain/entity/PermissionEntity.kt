package lab1.domain.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.FetchType
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import jakarta.persistence.UniqueConstraint
import lab1.domain.model.Action
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.type.SqlTypes

@Entity
@Table(
    name = "access_permissions",
    uniqueConstraints = [
        UniqueConstraint(name = "uq_access_permissions_grant", columnNames = ["resource_id", "user_id", "action_name"])
    ]
)
open class PermissionEntity(
    @field:ManyToOne(fetch = FetchType.LAZY, optional = false)
    @field:JoinColumn(name = "resource_id", nullable = false)
    open var resource: ResourceEntity,
    @field:ManyToOne(fetch = FetchType.LAZY, optional = false)
    @field:JoinColumn(name = "user_id", nullable = false)
    open var user: UserEntity,
    @field:Enumerated(EnumType.STRING)
    @field:JdbcTypeCode(SqlTypes.VARCHAR)
    @field:Column(name = "action_name", nullable = false, length = 7)
    open var action: Action
) {
    @field:Id
    @field:GeneratedValue(strategy = GenerationType.IDENTITY)
    open var id: Long? = null
        protected set
}
