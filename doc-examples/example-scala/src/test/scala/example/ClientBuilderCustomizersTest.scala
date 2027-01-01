package example

import com.azure.storage.blob.BlobServiceClient
import com.google.auth.oauth2.{AccessToken, GoogleCredentials}
import com.google.cloud.http.HttpTransportOptions
import com.google.cloud.storage.StorageOptions
import com.oracle.bmc.ClientConfiguration
import com.oracle.bmc.auth.{AbstractAuthenticationDetailsProvider, SimpleAuthenticationDetailsProvider}
import com.oracle.bmc.common.ClientBuilderBase
import com.oracle.bmc.objectstorage.ObjectStorageClient
import example.azure.BlobServiceClientBuilderCustomizer
import example.oraclecloud.ObjectStorageClientBuilderCustomizer
import io.micronaut.context.ApplicationContext
import io.micronaut.context.annotation.{Factory, Primary, Requires}
import io.micronaut.context.env.Environment
import jakarta.inject.Singleton
import org.junit.jupiter.api.Assertions.{assertEquals, assertTrue}
import org.junit.jupiter.api.Test
import software.amazon.awssdk.services.s3.S3Client

import java.time.{Duration, Instant}
import java.util.Date
import scala.jdk.CollectionConverters.*
import scala.util.Using

class ClientBuilderCustomizersTest:

  @Test
  def itCustomizesTheS3Client(): Unit =
    Using.resource(run("aws.region" -> "us-east-1")) { context =>
      val configuration = context.getBean(classOf[S3Client]).serviceClientConfiguration().overrideConfiguration()
      assertEquals(Duration.ofSeconds(60), configuration.apiCallTimeout().get())
    }

  @Test
  def itCustomizesTheAzureClient(): Unit =
    val endpoint = "https://127.0.0.1:10000/devstoreaccount1"
    Using.resource(run("micronaut.object-storage.azure.default.endpoint" -> endpoint)) { context =>
      val pipeline = context.getBean(classOf[BlobServiceClient]).getHttpPipeline
      val policies = (0 until pipeline.getPolicyCount).map(pipeline.getPolicy(_).getClass.getSimpleName)
      assertTrue(policies.exists(_.startsWith(classOf[BlobServiceClientBuilderCustomizer].getSimpleName)), policies.toString)
    }

  @Test
  def itCustomizesTheGcpClient(): Unit =
    val properties = Seq("gcp.project-id" -> "test-project", "gcp.credentials.enabled" -> "false")
    Using.resource(run(properties*)) { context =>
      val options = context.getBean(classOf[StorageOptions]).getTransportOptions.asInstanceOf[HttpTransportOptions]
      assertEquals(60_000, options.getConnectTimeout)
    }

  @Test
  def itCustomizesTheOracleCloudClient(): Unit =
    Using.resource(ApplicationContext.run(testProperties(), Environment.ORACLE_CLOUD)) { context =>
      // the builder has no accessor for its configuration
      val field = classOf[ClientBuilderBase[?, ?]].getDeclaredField("configuration")
      field.setAccessible(true)
      val configuration = field.get(context.getBean(classOf[ObjectStorageClient.Builder])).asInstanceOf[ClientConfiguration]
      assertEquals(ObjectStorageClientBuilderCustomizer.ConnectionTimeoutInMilliseconds, configuration.getConnectionTimeoutMillis)
      assertEquals(ObjectStorageClientBuilderCustomizer.ReadTimeoutInMilliseconds, configuration.getReadTimeoutMillis)
    }

  private def run(properties: (String, String)*): ApplicationContext =
    ApplicationContext.run(testProperties(properties*))

  private def testProperties(properties: (String, String)*): java.util.Map[String, Object] =
    (properties.toMap[String, Object] + ("spec.name" -> "ClientBuilderCustomizersTest")).asJava

@Factory
@Requires(property = "spec.name", value = "ClientBuilderCustomizersTest")
class TestCredentialsFactory:

  @Singleton
  @Primary
  def googleCredentials(): GoogleCredentials =
    GoogleCredentials.create(AccessToken("test", Date.from(Instant.now().plusSeconds(3600))))

  @Singleton
  @Primary
  def oracleCloudCredentials(): AbstractAuthenticationDetailsProvider =
    SimpleAuthenticationDetailsProvider.builder().build()
