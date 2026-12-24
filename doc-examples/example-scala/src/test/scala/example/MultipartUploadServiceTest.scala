package example

import io.micronaut.context.annotation.Property
import io.micronaut.objectstorage.{ObjectStorageEntry, ObjectStorageOperations}
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

import scala.util.Using

@Property(name = "micronaut.object-storage.local.default.enabled", value = "true")
@MicronautTest(startApplication = false)
class MultipartUploadServiceTest(service: MultipartUploadService, objectStorage: ObjectStorageOperations[?, ?, ?]):

  @Test
  def itJoinsTheParts(): Unit =
    assertEquals("video.mp4", service.uploadVideo("video.mp4", "micro".getBytes, "naut".getBytes))

    val entry = objectStorage.retrieve[ObjectStorageEntry[?]]("video.mp4").orElseThrow()
    assertEquals("micronaut", Using.resource(entry.getInputStream)(stream => String(stream.readAllBytes())))
