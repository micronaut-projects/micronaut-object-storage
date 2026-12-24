package example.azure

import com.azure.core.http.policy.HttpPipelinePolicy
import com.azure.storage.blob.BlobServiceClientBuilder
import io.micronaut.context.event.{BeanCreatedEvent, BeanCreatedEventListener}
import jakarta.inject.Singleton

//tag::class[]
@Singleton
class BlobServiceClientBuilderCustomizer extends BeanCreatedEventListener[BlobServiceClientBuilder]:

  override def onCreated(event: BeanCreatedEvent[BlobServiceClientBuilder]): BlobServiceClientBuilder =
    val noOp: HttpPipelinePolicy = (context, next) => next.process()
    event.getBean.addPolicy(noOp)
//end::class[]
