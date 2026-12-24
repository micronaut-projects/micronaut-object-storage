package example

import io.micronaut.context.annotation.Property
import io.micronaut.objectstorage.bucket.BucketOperations
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import org.junit.jupiter.api.Assertions.{assertEquals, assertFalse, assertNotNull}
import org.junit.jupiter.api.Test

import java.io.ByteArrayOutputStream

@Property(name = "micronaut.object-storage.local.default.enabled", value = "true")
@MicronautTest(startApplication = false)
class BucketServiceTest(
  service: BucketService,
  reactiveService: ReactiveProfileService,
  bucketOperations: BucketOperations[?]
):

  @Test
  def itCreatesRetrievesAndDeletesABucket(): Unit =
    val output = ByteArrayOutputStream()
    Console.withOut(output)(service.manageBucket("logos"))

    assertEquals("logos", output.toString.strip)
    assertFalse(bucketOperations.exists("logos"))

  @Test
  def theReactiveOperationsAreInjected(): Unit =
    service.manageBucketReactive("logos")
    assertNotNull(reactiveService)
