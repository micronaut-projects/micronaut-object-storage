package example.gcp

import com.google.cloud.http.HttpTransportOptions
import com.google.cloud.storage.StorageOptions
import io.micronaut.context.event.{BeanCreatedEvent, BeanCreatedEventListener}
import jakarta.inject.Singleton

//tag::class[]
@Singleton
class StorageOptionsBuilderCustomizer extends BeanCreatedEventListener[StorageOptions.Builder]:

  override def onCreated(event: BeanCreatedEvent[StorageOptions.Builder]): StorageOptions.Builder =
    event.getBean
      .setTransportOptions(HttpTransportOptions.newBuilder().setConnectTimeout(60_000).build())
//end::class[]
