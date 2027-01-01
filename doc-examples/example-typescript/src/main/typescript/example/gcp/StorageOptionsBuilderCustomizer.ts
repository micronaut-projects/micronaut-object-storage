import { HttpTransportOptions } from "java:com.google.cloud.http";
import { StorageOptions } from "java:com.google.cloud.storage";
import { BeanCreatedEvent, BeanCreatedEventListener } from "java:io.micronaut.context.event";
import { Singleton } from "java:jakarta.inject";

//tag::class[]
@Singleton
export class StorageOptionsBuilderCustomizer implements BeanCreatedEventListener<StorageOptions.Builder> {

    onCreated(event: BeanCreatedEvent<StorageOptions.Builder>): StorageOptions.Builder {
        return event.getBean()
            .setTransportOptions(HttpTransportOptions.newBuilder().setConnectTimeout(60_000).build());
    }
}
//end::class[]
