package example

import io.micronaut.objectstorage.multipart.{
  AbortMultipartUploadRequest,
  CompleteMultipartUploadRequest,
  CreateMultipartUploadRequest,
  MultipartObjectStorageOperations,
  UploadPartRequest
}
import io.micronaut.objectstorage.request.UploadRequest
import jakarta.inject.Singleton

@Singleton
class MultipartUploadService(multipartObjectStorage: MultipartObjectStorageOperations[?, ?, ?]):

  //tag::multipart-upload[]
  def uploadVideo(key: String, nonFinalChunk: Array[Byte], finalChunk: Array[Byte]): String =
    val createResponse = multipartObjectStorage.createMultipartUpload(
      CreateMultipartUploadRequest(key, "video/mp4")
    )
    val upload = createResponse.getUpload
    try
      val firstPart = multipartObjectStorage.uploadPart(
        UploadPartRequest(upload, 1, UploadRequest.fromBytes(nonFinalChunk, upload.getKey))
      )
      val secondPart = multipartObjectStorage.uploadPart(
        UploadPartRequest(upload, 2, UploadRequest.fromBytes(finalChunk, upload.getKey))
      )
      multipartObjectStorage.completeMultipartUpload(
        CompleteMultipartUploadRequest(upload, java.util.List.of(firstPart.getPart, secondPart.getPart))
      )
      upload.getKey
    catch
      case e: RuntimeException =>
        multipartObjectStorage.abortMultipartUpload(AbortMultipartUploadRequest(upload))
        throw e
  //end::multipart-upload[]
