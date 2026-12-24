package example

import io.micronaut.context.ApplicationContext
import io.micronaut.objectstorage.bucket.BucketOperations
import org.junit.jupiter.api.Assertions.{assertEquals, assertFalse, assertNotNull, assertTrue}
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import reactor.core.publisher.Mono

import java.io.ByteArrayOutputStream
import java.nio.file.{Files, Path}
import scala.jdk.CollectionConverters.*
import scala.util.Using

class BucketServiceTest:

  @Test
  def itCreatesRetrievesAndDeletesABucket(@TempDir directory: Path): Unit =
    withBuckets(directory) { context =>
      val output = ByteArrayOutputStream()
      Console.withOut(output)(context.getBean(classOf[BucketService]).manageBucket("logos"))

      assertEquals("logos", output.toString.strip)
      assertFalse(context.getBean(classOf[BucketOperations[?]]).exists("logos"))
    }

  @Test
  def itCreatesABucketReactively(@TempDir directory: Path): Unit =
    withBuckets(directory) { context =>
      assertTrue(Mono.from(context.getBean(classOf[BucketService]).manageBucketReactive("logos")).block())
      assertTrue(context.getBean(classOf[BucketOperations[?]]).exists("logos"))
      assertNotNull(context.getBean(classOf[ReactiveProfileService]))
    }

  /** The local provider keeps the buckets next to the directory of the default one. */
  private def withBuckets(directory: Path)(test: ApplicationContext => Unit): Unit =
    val properties = Map[String, AnyRef](
      "micronaut.object-storage.local.default.enabled" -> "true",
      "micronaut.object-storage.local.default.path" -> Files.createDirectory(directory.resolve("default")).toString
    )
    Using.resource(ApplicationContext.run(properties.asJava))(test)
