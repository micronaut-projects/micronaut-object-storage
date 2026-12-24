import { BlobServiceClient } from "java:com.azure.storage.blob";
import { Property } from "java:io.micronaut.context.annotation";
import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Inject } from "java:jakarta.inject";
import { Objects } from "java:java.util";
import { Assertions, Test } from "java:org.junit.jupiter.api";

@Property({ name: "micronaut.object-storage.azure.default.endpoint", value: "https://127.0.0.1:10000/devstoreaccount1" })
@MicronautTest({ startApplication: false })
export class BlobServiceClientBuilderCustomizerTest {

    @Inject private readonly client!: BlobServiceClient;

    @Test
    itCanCustomizeTheAzureClient(): void {
        const pipeline = this.client.getHttpPipeline();
        const policies: string[] = [];
        for (let i = 0; i < pipeline.getPolicyCount(); i++) {
            policies.push(Objects.toString(pipeline.getPolicy(i)));
        }
        // the policy of the customizer is the only one that is not a class of the Azure SDK
        Assertions.assertEquals(1, policies.filter(name => !name.startsWith("com.azure.")).length, policies.join());
    }
}
