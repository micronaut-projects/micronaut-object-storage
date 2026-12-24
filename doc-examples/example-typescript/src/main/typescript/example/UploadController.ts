import { HttpResponse, MediaType } from "java:io.micronaut.http";
import { Controller, Post } from "java:io.micronaut.http.annotation";
import { CompletedFileUpload, StreamingFileUpload } from "java:io.micronaut.http.multipart";
import { AwsS3Operations } from "java:io.micronaut.objectstorage.aws";
import { UploadRequest } from "java:io.micronaut.objectstorage.request";
import { ObjectCannedACL } from "java:software.amazon.awssdk.services.s3.model";

//tag::beginclass[]
@Controller
export class UploadController {

    constructor(private readonly objectStorage: AwsS3Operations) {
    }
//end::beginclass[]

    @Post({ consumes: MediaType.MULTIPART_FORM_DATA, produces: MediaType.TEXT_PLAIN })
    async upload(fileUpload: CompletedFileUpload): Promise<HttpResponse<string>> {
        const objectStorageUpload = UploadRequest.fromCompletedFileUpload(fileUpload);
//tag::consumer[]
        const response = await this.objectStorage.upload(objectStorageUpload, builder => {
            builder.acl(ObjectCannedACL.PUBLIC_READ);
        });
//end::consumer[]

        return HttpResponse
            .created(response.getKey())
            .header("ETag", response.getNativeResponse().eTag());
    }

//tag::streaming[]
    @Post({ uri: "/stream", consumes: MediaType.MULTIPART_FORM_DATA, produces: MediaType.TEXT_PLAIN })
    async streamingUpload(fileUpload: StreamingFileUpload): Promise<HttpResponse<string>> {
        const objectStorageUpload = UploadRequest.fromStreamingFileUpload(fileUpload, `uploads/${fileUpload.getFilename()}`);
        const response = await this.objectStorage.upload(objectStorageUpload);
        return HttpResponse
            .created(response.getKey())
            .header("ETag", response.getNativeResponse().eTag());
    }
//end::streaming[]

//tag::endclass[]
}
//end::endclass[]
