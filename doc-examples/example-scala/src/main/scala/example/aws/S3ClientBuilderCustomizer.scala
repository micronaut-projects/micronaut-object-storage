package example.aws

import io.micronaut.context.event.{BeanCreatedEvent, BeanCreatedEventListener}
import jakarta.inject.Singleton
import software.amazon.awssdk.services.s3.S3ClientBuilder

import java.time.Duration

//tag::class[]
@Singleton
class S3ClientBuilderCustomizer extends BeanCreatedEventListener[S3ClientBuilder]:

  override def onCreated(event: BeanCreatedEvent[S3ClientBuilder]): S3ClientBuilder =
    event.getBean
      .overrideConfiguration(c => c.apiCallTimeout(Duration.ofSeconds(60)))
//end::class[]
