from jakarta.inject import Singleton
from java.io import OutputStream
from java.lang import String
from micronaut.objectstorage.range import (
    ByteRange,
    RangedObjectStorageOperations,
    RetrieveRangeRequest,
)


@Singleton
class DownloadService:

    def __init__(self, object_storage: RangedObjectStorageOperations):
        self.object_storage = object_storage

    # tag::end[]
    def read_end(self, key: str, length: int) -> str | None:
        found = self.object_storage.retrieveRange(RetrieveRangeRequest(key, ByteRange.last(length)))  # <1>
        if found.isEmpty():
            return None  # <2>
        content = found.get().getInputStream()  # <3>
        try:
            return String(content.readAllBytes(), "UTF-8")
        finally:
            content.close()
    # end::end[]

    # tag::parts[]
    def download(self, key: str, part_length: int, target: OutputStream) -> bool:
        position = 0
        object_size = None
        e_tag = None
        while object_size is None or position < object_size:
            request = RetrieveRangeRequest(key, ByteRange.of(position, part_length), e_tag)  # <1>
            found = self.object_storage.retrieveRange(request)
            if found.isEmpty():
                return False
            part = found.get()
            content = part.getInputStream()
            try:
                position += content.transferTo(target)
            finally:
                content.close()
            object_size = part.getContentRange().objectSize()  # <2>
            e_tag = part.getETag().orElse(None)  # <3>
        return True
    # end::parts[]
