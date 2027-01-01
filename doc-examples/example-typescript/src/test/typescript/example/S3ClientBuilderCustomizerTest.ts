import { Property } from "java:io.micronaut.context.annotation";
import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Inject } from "java:jakarta.inject";
import { Duration } from "java:java.time";
import { Assertions, Test } from "java:org.junit.jupiter.api";
import { S3Client } from "java:software.amazon.awssdk.services.s3";

@Property({ name: "aws.region", value: "us-east-1" })
@MicronautTest({ startApplication: false })
export class S3ClientBuilderCustomizerTest {

    @Inject private readonly client!: S3Client;

    @Test
    itCanCustomizeTheS3Client(): void {
        const configuration = this.client.serviceClientConfiguration().overrideConfiguration();
        Assertions.assertEquals(Duration.ofSeconds(60), configuration.apiCallTimeout().get());
    }
}
