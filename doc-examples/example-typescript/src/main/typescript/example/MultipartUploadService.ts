import {
    AbortMultipartUploadRequest,
    CompleteMultipartUploadRequest,
    CreateMultipartUploadRequest,
    MultipartObjectStorageOperations,
    UploadPartRequest
} from "java:io.micronaut.objectstorage.multipart";
import { UploadRequest } from "java:io.micronaut.objectstorage.request";
import { Singleton } from "java:jakarta.inject";
import type { bytes } from "micronaut";

@Singleton
export class MultipartUploadService {

    constructor(private readonly multipartObjectStorage: MultipartObjectStorageOperations<any, any, any>) {
    }

    //tag::multipart-upload[]
    async uploadVideo(key: string, nonFinalChunk: bytes, finalChunk: bytes): Promise<string> {
        const createResponse = await this.multipartObjectStorage.createMultipartUpload(
            new CreateMultipartUploadRequest(key, "video/mp4")
        );
        const upload = createResponse.getUpload();

        try {
            const firstPart = await this.multipartObjectStorage.uploadPart(
                new UploadPartRequest(upload, 1, UploadRequest.fromBytes(nonFinalChunk, upload.getKey()))
            );
            const secondPart = await this.multipartObjectStorage.uploadPart(
                new UploadPartRequest(upload, 2, UploadRequest.fromBytes(finalChunk, upload.getKey()))
            );

            await this.multipartObjectStorage.completeMultipartUpload(
                new CompleteMultipartUploadRequest(upload, [firstPart.getPart(), secondPart.getPart()])
            );
            return upload.getKey();
        } catch (e) {
            await this.multipartObjectStorage.abortMultipartUpload(new AbortMultipartUploadRequest(upload));
            throw e;
        }
    }
    //end::multipart-upload[]
}
