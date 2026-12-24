import { AwsS3Operations } from "java:io.micronaut.objectstorage.aws";
import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Inject } from "java:jakarta.inject";
import { Assertions, Test } from "java:org.junit.jupiter.api";
import { MultipartUploadService } from "./MultipartUploadService";

@MicronautTest({ environments: ["ec2"] })
export class MultipartUploadServiceTest {

    @Inject private readonly service!: MultipartUploadService;

    @Inject private readonly objectStorage!: AwsS3Operations;

    @Test
    async itUploadsAVideoInParts(): Promise<void> {
        const nonFinalChunk = new Uint8Array(5 * 1024 * 1024); // the smallest part that S3 accepts before the last
        Assertions.assertEquals("video.mp4", await this.service.uploadVideo("video.mp4", nonFinalChunk, new Uint8Array(3)));

        const video = (await this.objectStorage.retrieve("video.mp4")).get();
        try {
            Assertions.assertEquals(nonFinalChunk.length + 3, Number(video.getNativeEntry().contentLength()));
        } finally {
            video.getInputStream().close();
        }
    }
}
