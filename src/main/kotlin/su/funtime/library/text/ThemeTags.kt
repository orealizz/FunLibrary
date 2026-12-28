package su.funtime.library.text

import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver
import java.util.UUID

object ThemeTags {
    @Volatile var provider: ((UUID) -> TagResolver)? = null
}
