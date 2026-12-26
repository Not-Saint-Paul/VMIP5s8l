package lab1.infrastructure.jpa

import lab1.domain.entity.ResourceEntity
import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository

interface ResourceJpaRepository : JpaRepository<ResourceEntity, Long> {
    fun existsByTitle(title: String): Boolean

    @EntityGraph(attributePaths = ["parent", "permissions", "permissions.user"])
    fun findAllByTitleIn(titles: Collection<String>): List<ResourceEntity>
}
