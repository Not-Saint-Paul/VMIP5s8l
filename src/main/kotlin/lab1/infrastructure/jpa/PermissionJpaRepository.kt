package lab1.infrastructure.jpa

import lab1.domain.entity.PermissionEntity
import org.springframework.data.jpa.repository.JpaRepository

interface PermissionJpaRepository : JpaRepository<PermissionEntity, Long> {
    fun findAllByUserId(userId: Long): List<PermissionEntity>
}
