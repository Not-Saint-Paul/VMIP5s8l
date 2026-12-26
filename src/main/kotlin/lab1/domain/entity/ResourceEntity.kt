package lab1.domain.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.FetchType
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.OneToMany
import jakarta.persistence.Table

@Entity
@Table(name = "access_resources")
open class ResourceEntity(
    @field:Column(name = "resource_path", nullable = false, unique = true, columnDefinition = "VARCHAR")
    open var title: String,
    @field:Column(name = "max_volume", nullable = false)
    open var maxVolume: Int,
    @field:ManyToOne(fetch = FetchType.LAZY)
    @field:JoinColumn(name = "parent_id")
    open var parent: ResourceEntity? = null
) {
    @field:Id
    @field:GeneratedValue(strategy = GenerationType.IDENTITY)
    open var id: Long? = null
        protected set

    @field:OneToMany(mappedBy = "resource")
    open var permissions: MutableList<PermissionEntity> = mutableListOf()
        protected set
}
