package example

import io.micronaut.objectstorage.{ObjectStorageEntry, ObjectStorageOperations}
import io.micronaut.objectstorage.request.{ListObjectsRequest, UploadRequest}
import jakarta.inject.Singleton
import org.slf4j.LoggerFactory

import java.io.{IOException, InputStream}
import java.nio.file.{Files, Path, StandardCopyOption}
import scala.jdk.CollectionConverters.*
import scala.jdk.OptionConverters.*
import scala.util.Using

//tag::beginclass[]
@Singleton
class ProfileService(objectStorage: ObjectStorageOperations[?, ?, ?]) {

  private val log = LoggerFactory.getLogger(classOf[ProfileService])
//end::beginclass[]

  //tag::upload[]
  def saveProfilePicture(userId: String, path: Path): String =
    val request = UploadRequest.fromPath(path, userId) // <1>
    val response = objectStorage.upload(request) // <2>
    response.getKey // <3>
  //end::upload[]

  //tag::input-stream-upload[]
  def saveProfilePicture(userId: String, inputStream: InputStream, contentLength: Long): String =
    val request = UploadRequest.fromInputStream(
      inputStream,
      s"$userId/profile.jpg",
      "image/jpeg",
      contentLength // <1>
    )
    request.setMetadata(Map("source" -> "validated-upload").asJava) // <2>
    objectStorage.upload(request).getKey
  //end::input-stream-upload[]

  //tag::retrieve[]
  def retrieveProfilePicture(userId: String, fileName: String): Option[Path] =
    val key = s"$userId/$fileName"
    try
      objectStorage.retrieve[ObjectStorageEntry[?]](key).toScala // <1>
        .map { entry =>
          val destination = Files.createTempFile(userId, "temp")
          Using.resource(entry.getInputStream) { stream =>
            Files.copy(stream, destination, StandardCopyOption.REPLACE_EXISTING)
          }
          destination
        }
    catch
      case e: IOException =>
        log.error("Error while trying to save profile picture [{}] to a local file: {}", key, e.getMessage)
        None
  //end::retrieve[]

  //tag::delete[]
  def deleteProfilePicture(userId: String, fileName: String): Unit =
    val key = s"$userId/$fileName"
    objectStorage.delete(key) // <1>
  //end::delete[]

  //tag::paginated-listing[]
  def listProfilePicturesByPage(userId: String): Unit =
    val prefix = s"$userId/" // raw prefix filtering

    def listPage(continuation: Option[String]): Unit =
      val request = ListObjectsRequest(2, prefix, continuation.orNull) // <1>
      val response = objectStorage.listObjects(request)

      // Process the keys in this page
      response.getKeys.forEach(key => println(s"Found: $key")) // <2>

      // Replay the continuation token returned by the provider for the next page
      val next = response.getContinuationToken.toScala // <3>
      if next.isDefined then listPage(next)

    listPage(None)
  //end::paginated-listing[]

//tag::endclass[]
}
//end::endclass[]
