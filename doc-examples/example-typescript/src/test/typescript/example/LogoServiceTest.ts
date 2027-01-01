import { Property } from "java:io.micronaut.context.annotation";
import { ObjectStorageOperations } from "java:io.micronaut.objectstorage";
import { UploadRequest } from "java:io.micronaut.objectstorage.request";
import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Inject, Named } from "java:jakarta.inject";
import { Assertions, Test } from "java:org.junit.jupiter.api";
import { LogoService } from "./LogoService";

@Property({ name: "micronaut.object-storage.aws.pictures.bucket", value: "pictures-bucket" })
@MicronautTest({ environments: ["ec2"] })
export class LogoServiceTest {

    @Inject @Named("pictures") private readonly pictures!: ObjectStorageOperations<any, any, any>;

    @Inject private readonly logoService!: LogoService;

    @Test
    async itResolvesObjectsByUri(): Promise<void> {
        await this.pictures.upload(UploadRequest.fromBytes(new TextEncoder().encode("micronaut"), "avatars/logo.png"));

        const logo = this.logoService.retrieveLogo()!;
        try {
            Assertions.assertEquals("micronaut", new TextDecoder().decode(new Uint8Array(logo.readAllBytes())));
        } finally {
            logo.close();
        }
    }
}
