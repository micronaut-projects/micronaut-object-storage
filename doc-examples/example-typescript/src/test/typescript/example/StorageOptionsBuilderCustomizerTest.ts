import { AccessToken, GoogleCredentials } from "java:com.google.auth.oauth2";
import { HttpTransportOptions } from "java:com.google.cloud.http";
import { StorageOptions } from "java:com.google.cloud.storage";
import { Factory, Primary, Property, Requires } from "java:io.micronaut.context.annotation";
import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Inject, Singleton } from "java:jakarta.inject";
import { Assertions, Test } from "java:org.junit.jupiter.api";

@Property({ name: "gcp.project-id", value: "test-project" })
@Property({ name: "gcp.credentials.enabled", value: "false" })
@Property({ name: "spec.name", value: "StorageOptionsBuilderCustomizerTest" })
@MicronautTest({ startApplication: false })
export class StorageOptionsBuilderCustomizerTest {

    @Inject private readonly options!: StorageOptions;

    @Test
    itCanCustomizeTheGcpClient(): void {
        const transport = this.options.getTransportOptions();
        Assertions.assertTrue(transport instanceof HttpTransportOptions);
        Assertions.assertEquals(60_000, (transport as HttpTransportOptions).getConnectTimeout());
    }
}

@Factory
@Requires({ property: "spec.name", value: "StorageOptionsBuilderCustomizerTest" })
export class TestCredentialsFactory {

    @Singleton
    @Primary
    googleCredentials(): GoogleCredentials {
        return GoogleCredentials.create(new AccessToken("test-token", null));
    }
}
