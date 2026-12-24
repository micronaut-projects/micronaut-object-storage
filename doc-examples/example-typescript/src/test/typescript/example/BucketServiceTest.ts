import { BucketOperations } from "java:io.micronaut.objectstorage.bucket";
import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Inject, Named } from "java:jakarta.inject";
import { Assertions, Test } from "java:org.junit.jupiter.api";
import { BucketService } from "./BucketService";

@MicronautTest({ environments: ["ec2"] })
export class BucketServiceTest {

    @Inject private readonly service!: BucketService;

    @Inject @Named("default") private readonly buckets!: BucketOperations<any>;

    @Test
    async itCreatesAndDeletesABucket(): Promise<void> {
        await this.service.manageBucket("managed-bucket");
        Assertions.assertFalse(await this.buckets.exists("managed-bucket"));
    }

    @Test
    async itCreatesABucketWithTheReactiveApi(): Promise<void> {
        Assertions.assertTrue(await this.service.manageBucketReactive("reactive-bucket"));
        Assertions.assertTrue(await this.buckets.exists("reactive-bucket"));
        await this.buckets.delete("reactive-bucket");
    }
}
