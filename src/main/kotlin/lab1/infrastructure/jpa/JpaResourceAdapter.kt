package lab1.infrastructure.jpa

import lab1.application.port.ResourceRepository
import lab1.domain.model.Permission
import lab1.domain.model.Resource
import lab1.domain.model.ResourcePath
import org.springframework.stereotype.Repository

@Repository
class JpaResourceAdapter(private val resources: ResourceJpaRepository) : ResourceRepository {
    override fun findChain(path: ResourcePath): List<Resource>? {
        val titles = path.prefixes().map(ResourcePath::value)
        val resourcesByTitle = resources.findAllByTitleIn(titles).associateBy { it.title }
        return titles.mapIndexed { index, title ->
            val resource = resourcesByTitle[title] ?: return null
            if (resource.parent?.title != titles.getOrNull(index - 1)) return null

            val grants = resource.permissions
                .groupBy({ it.user.username }, { it.action })
                .mapValues { (_, actions) -> Permission(*actions.toTypedArray()) }
            Resource(resource.maxVolume, grants)
        }
    }
}
