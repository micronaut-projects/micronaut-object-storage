package example

import io.micronaut.context.ApplicationContext
import io.micronaut.context.annotation.Requires
import io.micronaut.http.{HttpRequest, HttpResponse, MediaType}
import io.micronaut.http.annotation.{Body, Controller, PathVariable, Put}
import io.micronaut.runtime.server.EmbeddedServer
import io.micronaut.scheduling.TaskExecutors
import io.micronaut.scheduling.annotation.ExecuteOn

import java.util.concurrent.ConcurrentHashMap

/** An upload that the S3 client of the application made. */
case class S3Upload(acl: Option[String], body: String)

/** Stands in for the part of Amazon S3 that the examples use, so that the tests need no container. */
@Requires(property = "spec.name", value = "FakeS3")
@Controller("/profile-pictures-bucket")
class FakeS3:

  val uploads = ConcurrentHashMap[String, S3Upload]()

  @ExecuteOn(TaskExecutors.BLOCKING)
  @Put(uri = "/{+key}", consumes = Array(MediaType.ALL))
  def put(@PathVariable key: String, @Body body: Array[Byte], request: HttpRequest[?]): HttpResponse[Unit] =
    uploads.put(key, S3Upload(Option(request.getHeaders.get("x-amz-acl")), String(body)))
    HttpResponse.ok().header("ETag", "\"etag\"")

object FakeS3:

  def start(): EmbeddedServer =
    ApplicationContext.run(classOf[EmbeddedServer], java.util.Map.of[String, Object]("spec.name", "FakeS3"))
