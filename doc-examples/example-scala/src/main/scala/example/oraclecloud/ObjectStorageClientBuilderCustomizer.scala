package example.oraclecloud

import com.oracle.bmc.ClientConfiguration
import com.oracle.bmc.objectstorage.ObjectStorageClient
import io.micronaut.context.event.{BeanCreatedEvent, BeanCreatedEventListener}
import jakarta.inject.Singleton

//tag::class[]
//See https://github.com/oracle/oci-java-sdk/blob/master/bmc-examples/src/main/java/ClientConfigurationTimeoutExample.java
object ObjectStorageClientBuilderCustomizer:
  val ConnectionTimeoutInMilliseconds = 25000
  val ReadTimeoutInMilliseconds = 35000

@Singleton
class ObjectStorageClientBuilderCustomizer extends BeanCreatedEventListener[ObjectStorageClient.Builder]:
  import ObjectStorageClientBuilderCustomizer.*

  override def onCreated(event: BeanCreatedEvent[ObjectStorageClient.Builder]): ObjectStorageClient.Builder =
    val clientConfiguration =
      ClientConfiguration.builder()
        .connectionTimeoutMillis(ConnectionTimeoutInMilliseconds)
        .readTimeoutMillis(ReadTimeoutInMilliseconds)
        .build()

    event.getBean
      .configuration(clientConfiguration)
//end::class[]
