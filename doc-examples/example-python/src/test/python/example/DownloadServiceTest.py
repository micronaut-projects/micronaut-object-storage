from typing import Annotated

from jakarta.inject import Inject
from java.io import ByteArrayOutputStream
from micronaut.objectstorage import ObjectStorageOperations
from micronaut.objectstorage.request import UploadRequest
from micronaut.test.extensions.junit5.annotation import MicronautTest
from org.junit.jupiter.api import Test

from example.DownloadService import DownloadService

KEY = "downloads/file.txt"


# The LocalStack container and its S3 properties come from the Java example.LocalStackTestConfigurer
# (@ContextConfigurer, src/test/java) of the "ec2" environment.
@MicronautTest(environments=["ec2"])
class DownloadServiceTest:
    object_storage: Annotated[ObjectStorageOperations, Inject]
    service: Annotated[DownloadService, Inject]

    @Test
    def test_it_reads_the_end_of_an_object(self):
        self.object_storage.upload(UploadRequest.fromBytes("micronaut".encode("utf-8"), KEY))

        assert self.service.read_end(KEY, 4) == "naut"
        assert self.service.read_end("missing", 4) is None

    @Test
    def test_it_downloads_an_object_in_parts(self):
        self.object_storage.upload(UploadRequest.fromBytes("micronaut".encode("utf-8"), KEY))

        for part_length in [2, 3, 100]:
            target = ByteArrayOutputStream()
            assert self.service.download(KEY, part_length, target)
            assert target.toString() == "micronaut"
            assert not self.service.download("missing", part_length, target)
