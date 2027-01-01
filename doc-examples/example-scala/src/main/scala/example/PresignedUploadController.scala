package example

import io.micronaut.http.{HttpResponse, MediaType}
import io.micronaut.http.annotation.{Body, Controller, Post}
import io.micronaut.objectstorage.ObjectStorageOperations
import io.micronaut.objectstorage.request.CreatePresignedUploadRequest
import io.micronaut.serde.annotation.Serdeable

import java.time.{Duration, Instant}
import scala.jdk.CollectionConverters.*
import scala.jdk.OptionConverters.*

@Controller("/uploads")
class PresignedUploadController(objectStorage: ObjectStorageOperations[?, ?, ?]):

  //tag::presigned-upload[]
  @Post(uri = "/signed", consumes = Array(MediaType.APPLICATION_JSON), produces = Array(MediaType.APPLICATION_JSON))
  def create(@Body command: CreateUploadCommand): HttpResponse[PresignedUploadResponse] =
    val request = CreatePresignedUploadRequest(s"profiles/${command.userId}.png", Duration.ofMinutes(5)) // <1>
    request.setContentType(MediaType.IMAGE_PNG)
    request.setMetadata(Map("owner" -> command.userId).asJava)

    val signedUpload = objectStorage.createPresignedUpload(request).toScala
      .getOrElse(throw IllegalStateException("This provider does not support pre-signed uploads"))

    HttpResponse.ok(PresignedUploadResponse( // <2>
      signedUpload.getUri.toString,
      signedUpload.getMethod,
      signedUpload.getHeaders.asScala.view.mapValues(_.asScala.toList).toMap,
      signedUpload.getExpiration
    ))
  //end::presigned-upload[]

@Serdeable
case class CreateUploadCommand(userId: String)

@Serdeable
case class PresignedUploadResponse(
  url: String,
  method: String,
  headers: Map[String, List[String]],
  expiresAt: Instant
)
