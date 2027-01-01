import { BeanCreatedEvent, BeanCreatedEventListener } from "java:io.micronaut.context.event";
import { Singleton } from "java:jakarta.inject";
import { Duration } from "java:java.time";
import { S3ClientBuilder } from "java:software.amazon.awssdk.services.s3";

//tag::class[]
@Singleton
export class S3ClientBuilderCustomizer implements BeanCreatedEventListener<S3ClientBuilder> {

    onCreated(event: BeanCreatedEvent<S3ClientBuilder>): S3ClientBuilder {
        return event.getBean()
            .overrideConfiguration(c => c.apiCallTimeout(Duration.ofSeconds(60)));
    }
}
//end::class[]
