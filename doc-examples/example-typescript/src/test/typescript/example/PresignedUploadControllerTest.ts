import { HttpRequest } from "java:io.micronaut.http";
import { HttpClient } from "java:io.micronaut.http.client";
import { Client } from "java:io.micronaut.http.client.annotation";
import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Inject } from "java:jakarta.inject";
import { Assertions, Test } from "java:org.junit.jupiter.api";

@MicronautTest({ environments: ["ec2"] })
export class PresignedUploadControllerTest {

    @Client("/") @Inject private readonly client!: HttpClient;

    @Test
    async itSignsAnUpload(): Promise<void> {
        const json = await this.client.retrieve(HttpRequest.POST("/uploads/signed", { userId: "user123" }));
        const upload = JSON.parse(json!);

        Assertions.assertEquals("PUT", upload.method);
        Assertions.assertTrue(upload.url.includes("profiles/user123.png"));
        Assertions.assertTrue(Object.keys(upload.headers).length > 0);
        Assertions.assertNotNull(upload.expiresAt);
    }
}
