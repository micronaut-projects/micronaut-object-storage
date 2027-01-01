package example

import io.micronaut.objectstorage.range.ByteRange
import io.micronaut.objectstorage.range.RangedObjectStorageOperations
import io.micronaut.objectstorage.range.RetrieveRangeRequest
import jakarta.inject.Singleton

@Singleton
class DownloadService {

    private final RangedObjectStorageOperations<?> objectStorage

    DownloadService(RangedObjectStorageOperations<?> objectStorage) {
        this.objectStorage = objectStorage
    }

    //tag::end[]
    Optional<String> readEnd(String key, long length) {
        def range = objectStorage.retrieveRange(new RetrieveRangeRequest(key, ByteRange.last(length))) // <1>
        if (range.empty) {
            return Optional.empty() // <2>
        }
        range.get().inputStream.withCloseable { content -> // <3>
            Optional.of(content.getText('UTF-8'))
        }
    }
    //end::end[]

    //tag::parts[]
    boolean download(String key, long partLength, OutputStream target) {
        long position = 0
        long objectSize = 0
        String eTag = null
        while (position == 0 || position < objectSize) {
            def request = new RetrieveRangeRequest(key, ByteRange.of(position, partLength), eTag) // <1>
            def range = objectStorage.retrieveRange(request).orElse(null)
            if (range == null) {
                return false
            }
            range.inputStream.withCloseable { content ->
                position += content.transferTo(target)
            }
            objectSize = range.contentRange.objectSize() // <2>
            eTag = range.ETag.orElse(null) // <3>
        }
        true
    }
    //end::parts[]
}
