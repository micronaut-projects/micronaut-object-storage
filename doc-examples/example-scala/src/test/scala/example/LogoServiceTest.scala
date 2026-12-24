package example

import io.micronaut.context.annotation.Property
import io.micronaut.objectstorage.ObjectStorageOperations
import io.micronaut.objectstorage.request.UploadRequest
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

import scala.util.Using

@Property(name = "micronaut.object-storage.local.pictures.enabled", value = "true")
@MicronautTest(startApplication = false)
class LogoServiceTest(logoService: LogoService, pictures: ObjectStorageOperations[?, ?, ?]):

  @Test
  def itResolvesObjectsByUri(): Unit =
    pictures.upload(UploadRequest.fromBytes("micronaut".getBytes, "avatars/logo.png"))

    assertEquals(Some("micronaut"), logoService.retrieveLogo().map(Using.resource(_)(stream => String(stream.readAllBytes()))))
