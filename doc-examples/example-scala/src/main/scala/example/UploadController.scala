package example

import io.micronaut.http.{HttpResponse, MediaType}
import io.micronaut.http.annotation.{Controller, Post}
import io.micronaut.http.multipart.{CompletedFileUpload, StreamingFileUpload}
import io.micronaut.objectstorage.aws.AwsS3Operations
import io.micronaut.objectstorage.request.UploadRequest
import io.micronaut.scheduling.TaskExecutors
import io.micronaut.scheduling.annotation.ExecuteOn
import software.amazon.awssdk.services.s3.model.ObjectCannedACL

//tag::beginclass[]
@ExecuteOn(TaskExecutors.BLOCKING)
@Controller
class UploadController(objectStorage: AwsS3Operations) {
//end::beginclass[]

  @Post(consumes = Array(MediaType.MULTIPART_FORM_DATA), produces = Array(MediaType.TEXT_PLAIN))
  def upload(fileUpload: CompletedFileUpload): HttpResponse[String] =
    val objectStorageUpload = UploadRequest.fromCompletedFileUpload(fileUpload)
//tag::consumer[]
    val response = objectStorage.upload(objectStorageUpload, builder => builder.acl(ObjectCannedACL.PUBLIC_READ))
//end::consumer[]

    HttpResponse
      .created(response.getKey)
      .header("ETag", response.getNativeResponse.eTag)

//tag::streaming[]
  @Post(uri = "/stream", consumes = Array(MediaType.MULTIPART_FORM_DATA), produces = Array(MediaType.TEXT_PLAIN))
  def streamingUpload(fileUpload: StreamingFileUpload): HttpResponse[String] =
    val objectStorageUpload = UploadRequest.fromStreamingFileUpload(fileUpload, s"uploads/${fileUpload.getFilename}")
    val response = objectStorage.upload(objectStorageUpload)

    HttpResponse
      .created(response.getKey)
      .header("ETag", response.getNativeResponse.eTag)
//end::streaming[]

//tag::endclass[]
}
//end::endclass[]
