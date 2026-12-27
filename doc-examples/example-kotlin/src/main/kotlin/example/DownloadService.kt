package example

import io.micronaut.objectstorage.range.ByteRange
import io.micronaut.objectstorage.range.RangedObjectStorageOperations
import io.micronaut.objectstorage.range.RetrieveRangeRequest
import jakarta.inject.Singleton
import java.io.OutputStream

@Singleton
open class DownloadService(private val objectStorage: RangedObjectStorageOperations<*>) {

    //tag::end[]
    open fun readEnd(key: String, length: Long): String? {
        val range = objectStorage.retrieveRange(RetrieveRangeRequest(key, ByteRange.last(length))) // <1>
        if (range.isEmpty) {
            return null // <2>
        }
        return range.get().inputStream.use { content -> // <3>
            content.readAllBytes().decodeToString()
        }
    }
    //end::end[]

    //tag::parts[]
    open fun download(key: String, partLength: Long, target: OutputStream): Boolean {
        var position = 0L
        var eTag: String? = null
        do {
            val request = RetrieveRangeRequest(key, ByteRange.of(position, partLength), eTag) // <1>
            val range = objectStorage.retrieveRange(request).orElse(null) ?: return false
            range.inputStream.use { content ->
                position += content.transferTo(target)
            }
            val objectSize = range.contentRange.objectSize // <2>
            eTag = range.eTag.orElse(null) // <3>
        } while (position < objectSize)
        return true
    }
    //end::parts[]
}
