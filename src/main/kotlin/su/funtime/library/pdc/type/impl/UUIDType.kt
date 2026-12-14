package su.funtime.library.pdc.type.impl

import org.bukkit.persistence.PersistentDataAdapterContext
import org.bukkit.persistence.PersistentDataType
import java.nio.ByteBuffer
import java.util.UUID

object UUIDType : PersistentDataType<ByteArray, UUID> {
    override fun getPrimitiveType() = ByteArray::class.java
    override fun getComplexType() = UUID::class.java

    override fun toPrimitive(complex: UUID, context: PersistentDataAdapterContext): ByteArray =
        ByteBuffer.allocate(16).putLong(complex.mostSignificantBits).putLong(complex.leastSignificantBits).array()

    override fun fromPrimitive(primitive: ByteArray, context: PersistentDataAdapterContext): UUID {
        require(primitive.size == 16) { "Для UUID ожидается 16 байт, получено ${primitive.size}" }
        val bytes = ByteBuffer.wrap(primitive)
        return UUID(bytes.long, bytes.long)
    }
}
