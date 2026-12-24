import { HttpResponse, MediaType } from "java:io.micronaut.http";
import { Body, Controller, Post } from "java:io.micronaut.http.annotation";
import { ObjectStorageOperations } from "java:io.micronaut.objectstorage";
import { CreatePresignedUploadRequest } from "java:io.micronaut.objectstorage.request";
import { Serdeable } from "java:io.micronaut.serde.annotation";
import { Duration, Instant } from "java:java.time";
import type { JavaList, JavaMap } from "micronaut";

@Serdeable
export class CreateUploadCommand {

    constructor(readonly userId: string) {
    }
}

@Serdeable
export class PresignedUploadResponse {

    constructor(readonly url: string,
                readonly method: string,
                readonly headers: JavaMap<string, JavaList<string>>,
                readonly expiresAt: Instant) {
    }
}

//tag::beginclass[]
@Controller("/uploads")
export class PresignedUploadController {

    constructor(private readonly objectStorage: ObjectStorageOperations<any, any, any>) {
    }
//end::beginclass[]

    //tag::presigned-upload[]
    @Post({ uri: "/signed", consumes: MediaType.APPLICATION_JSON, produces: MediaType.APPLICATION_JSON })
    async create(@Body command: CreateUploadCommand): Promise<HttpResponse<PresignedUploadResponse>> {
        const request = new CreatePresignedUploadRequest(`profiles/${command.userId}.png`, Duration.ofMinutes(5)); // <1>
        request.setContentType(MediaType.IMAGE_PNG);
        request.setMetadata({ owner: command.userId });

        const signedUpload = (await this.objectStorage.createPresignedUpload(request)).orElse(null);
        if (signedUpload === null) {
            throw new Error("This provider does not support pre-signed uploads");
        }

        return HttpResponse.ok(new PresignedUploadResponse( // <2>
            signedUpload.getUri().toString(),
            signedUpload.getMethod(),
            signedUpload.getHeaders(),
            signedUpload.getExpiration()
        ));
    }
    //end::presigned-upload[]
//tag::endclass[]
}
//end::endclass[]
