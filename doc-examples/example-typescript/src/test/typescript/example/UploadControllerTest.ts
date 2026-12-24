import { HttpRequest, HttpResponse, HttpStatus, MediaType } from "java:io.micronaut.http";
import { HttpClient } from "java:io.micronaut.http.client";
import { Client } from "java:io.micronaut.http.client.annotation";
import { MultipartBody } from "java:io.micronaut.http.client.multipart";
import { MicronautTest } from "java:io.micronaut.test.extensions.junit5.annotation";
import { Inject } from "java:jakarta.inject";
import { File } from "java:java.io";
import { String as JavaString } from "java:java.lang";
import { Files } from "java:java.nio.file";
import { Assertions, Test } from "java:org.junit.jupiter.api";

@MicronautTest({ environments: ["ec2"] })
export class UploadControllerTest {

    @Client("/") @Inject private readonly client!: HttpClient;

    @Test
    async itWorks(): Promise<void> {
        const response = await this.upload("/", this.picture());
        Assertions.assertEquals("fileUpload", response.body());
    }

    @Test
    async itForwardsAStreamingUpload(): Promise<void> {
        const file = this.picture();
        const response = await this.upload("/stream", file);
        Assertions.assertEquals(`uploads/${file.getName()}`, response.body());
    }

    private async upload(uri: string, file: File): Promise<HttpResponse<string>> {
        const body = MultipartBody.builder()
            .addPart("fileUpload", file.getName(), MediaType.TEXT_PLAIN_TYPE, file)
            .build();
        const response = (await this.client.exchange(
            HttpRequest.POST(uri, body).contentType(MediaType.MULTIPART_FORM_DATA_TYPE), JavaString))!;

        Assertions.assertEquals(HttpStatus.CREATED, response.status());
        Assertions.assertNotNull(response.header("ETag"));
        return response;
    }

    private picture(): File {
        return Files.writeString(Files.createTempFile("test-file", ".txt"), "micronaut").toFile();
    }
}
