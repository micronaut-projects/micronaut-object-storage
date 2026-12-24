import { AbstractAuthenticationDetailsProvider } from "java:com.oracle.bmc.auth";
import { ObjectStorageClient } from "java:com.oracle.bmc.objectstorage";
import { Factory, Property, Requires } from "java:io.micronaut.context.annotation";
import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Inject, Singleton } from "java:jakarta.inject";
import { Assertions, Test } from "java:org.junit.jupiter.api";
import { ClientSettings } from "java:example";
import {
    CONNECTION_TIMEOUT_IN_MILLISECONDS,
    READ_TIMEOUT_IN_MILLISECONDS
} from "./oraclecloud/ObjectStorageClientBuilderCustomizer";

@Property({ name: "spec.name", value: "ObjectStorageClientBuilderCustomizerTest" })
@MicronautTest({ environments: ["oraclecloud"], startApplication: false })
export class ObjectStorageClientBuilderCustomizerTest {

    @Inject private readonly builder!: ObjectStorageClient.Builder;

    @Test
    itCanCustomizeTheClientTimeouts(): void {
        const configuration = ClientSettings.of(this.builder);
        Assertions.assertEquals(CONNECTION_TIMEOUT_IN_MILLISECONDS, configuration.getConnectionTimeoutMillis());
        Assertions.assertEquals(READ_TIMEOUT_IN_MILLISECONDS, configuration.getReadTimeoutMillis());
    }
}

export class TestAuthenticationDetailsProvider implements AbstractAuthenticationDetailsProvider {
}

@Factory
@Requires({ property: "spec.name", value: "ObjectStorageClientBuilderCustomizerTest" })
export class AuthenticationDetailsProviderFactory {

    @Singleton
    provider(): AbstractAuthenticationDetailsProvider {
        return new TestAuthenticationDetailsProvider();
    }
}
