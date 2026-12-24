import { ClientConfiguration } from "java:com.oracle.bmc";
import { ObjectStorageClient } from "java:com.oracle.bmc.objectstorage";
import { BeanCreatedEvent, BeanCreatedEventListener } from "java:io.micronaut.context.event";
import { Singleton } from "java:jakarta.inject";

//tag::class[]
export const CONNECTION_TIMEOUT_IN_MILLISECONDS = 25000;
export const READ_TIMEOUT_IN_MILLISECONDS = 35000;

//See https://github.com/oracle/oci-java-sdk/blob/master/bmc-examples/src/main/java/ClientConfigurationTimeoutExample.java
@Singleton
export class ObjectStorageClientBuilderCustomizer implements BeanCreatedEventListener<ObjectStorageClient.Builder> {

    onCreated(event: BeanCreatedEvent<ObjectStorageClient.Builder>): ObjectStorageClient.Builder {
        const clientConfiguration = ClientConfiguration.builder()
            .connectionTimeoutMillis(CONNECTION_TIMEOUT_IN_MILLISECONDS)
            .readTimeoutMillis(READ_TIMEOUT_IN_MILLISECONDS)
            .build();

        return event.getBean()
            .configuration(clientConfiguration);
    }
}
//end::class[]
