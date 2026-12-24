package example

import io.micronaut.context.env.Environment
import io.micronaut.http.{HttpRequest, HttpStatus, MediaType}
import io.micronaut.http.client.HttpClient
import io.micronaut.http.client.annotation.Client
import io.micronaut.http.client.multipart.MultipartBody
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import io.micronaut.test.support.TestPropertyProvider
import org.junit.jupiter.api.Assertions.{assertEquals, assertTrue}
import org.junit.jupiter.api.{AfterAll, Test, TestInstance}

@MicronautTest(environments = Array(Environment.AMAZON_EC2))
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class UploadControllerTest extends TestPropertyProvider:

  private lazy val s3 = FakeS3.start()

  override def getProperties: java.util.Map[String, String] = java.util.Map.of(
    "aws.access-key-id", "test",
    "aws.secret-key", "test",
    "aws.region", "us-east-1",
    "aws.s3.path-style-access-enabled", "true",
    "aws.services.s3.endpoint-override", s3.getURI.toString
  )

  @AfterAll
  def stopS3(): Unit = s3.close()

  @Test
  def theConsumerCustomizesTheRequest(@Client("/") client: HttpClient): Unit =
    // the key of a completed upload is the name of its form field
    assertEquals("fileUpload", upload(client, "/"))
    assertEquals(Some("public-read"), uploads.get("fileUpload").acl)

  @Test
  def aStreamingUploadIsForwarded(@Client("/") client: HttpClient): Unit =
    assertEquals("uploads/picture.txt", upload(client, "/stream"))
    assertTrue(uploads.get("uploads/picture.txt").body.contains("micronaut"))

  private def uploads = s3.getApplicationContext.getBean(classOf[FakeS3]).uploads

  private def upload(client: HttpClient, uri: String): String =
    val body = MultipartBody.builder()
      .addPart("fileUpload", "picture.txt", MediaType.TEXT_PLAIN_TYPE, "micronaut".getBytes)
      .build()
    val request = HttpRequest.POST(uri, body).contentType(MediaType.MULTIPART_FORM_DATA_TYPE)
    val response = client.toBlocking.exchange(request, classOf[String])

    assertEquals(HttpStatus.CREATED, response.status)
    assertEquals("\"etag\"", response.header("ETag"))
    response.body
