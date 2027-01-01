package example

import io.micronaut.context.annotation.Property
import io.micronaut.context.env.Environment
import io.micronaut.http.HttpRequest
import io.micronaut.http.client.HttpClient
import io.micronaut.http.client.annotation.Client
import io.micronaut.test.extensions.junit5.annotation.MicronautTest
import org.junit.jupiter.api.Assertions.{assertEquals, assertTrue}
import org.junit.jupiter.api.Test

import java.time.Instant

// signing a request needs credentials but makes no call to Amazon S3
@Property(name = "aws.access-key-id", value = "test")
@Property(name = "aws.secret-key", value = "test")
@Property(name = "aws.region", value = "us-east-1")
@MicronautTest(environments = Array(Environment.AMAZON_EC2))
class PresignedUploadControllerTest(@Client("/") client: HttpClient):

  @Test
  def itReturnsTheSignedRequest(): Unit =
    val response = client.toBlocking.retrieve(
      HttpRequest.POST("/uploads/signed", CreateUploadCommand("user123")),
      classOf[PresignedUploadResponse]
    )

    assertEquals("PUT", response.method)
    assertTrue(response.url.contains("profiles/user123.png"), response.url)
    assertEquals(Some(List("user123")), response.headers.get("x-amz-meta-owner"))
    assertTrue(response.expiresAt.isAfter(Instant.now()))
