import { BlobServiceClientBuilder } from "java:com.azure.storage.blob";
import { BeanCreatedEvent, BeanCreatedEventListener } from "java:io.micronaut.context.event";
import { Singleton } from "java:jakarta.inject";

//tag::class[]
@Singleton
export class BlobServiceClientBuilderCustomizer implements BeanCreatedEventListener<BlobServiceClientBuilder> {

    onCreated(event: BeanCreatedEvent<BlobServiceClientBuilder>): BlobServiceClientBuilder {
        return event.getBean().addPolicy((context, next) => next.process());
    }
}
//end::class[]
