import { TaskExecutors } from "java:io.micronaut.scheduling";
import { ExecuteOn } from "java:io.micronaut.scheduling.annotation";
import { ObjectStorageOperations } from "java:io.micronaut.objectstorage";
import { ListObjectsRequest, UploadRequest } from "java:io.micronaut.objectstorage.request";
import { ListObjectsResponse } from "java:io.micronaut.objectstorage.response";
import { Singleton } from "java:jakarta.inject";
import { InputStream } from "java:java.io";
import { Files, Path, StandardCopyOption } from "java:java.nio.file";
import { LoggerFactory } from "java:org.slf4j";
import type { long } from "micronaut";

const LOG = LoggerFactory.getLogger("example.ProfileService");

//tag::beginclass[]
@Singleton
export class ProfileService {

    constructor(private readonly objectStorage: ObjectStorageOperations<any, any, any>) {
    }
//end::beginclass[]

    //tag::upload[]
    async saveProfilePicture(userId: string, path: Path): Promise<string> {
        const request = UploadRequest.fromPath(path, userId); // <1>
        const response = await this.objectStorage.upload(request); // <2>
        return response.getKey(); // <3>
    }
    //end::upload[]

    //tag::input-stream-upload[]
    async saveProfilePictureStream(userId: string, inputStream: InputStream, contentLength: long): Promise<string> {
        const request = UploadRequest.fromInputStream(
            inputStream,
            `${userId}/profile.jpg`,
            "image/jpeg",
            contentLength // <1>
        );
        request.setMetadata({ source: "validated-upload" }); // <2>
        const response = await this.objectStorage.upload(request);
        return response.getKey();
    }
    //end::input-stream-upload[]

    //tag::retrieve[]
    @ExecuteOn(TaskExecutors.BLOCKING)
    async retrieveProfilePicture(userId: string, fileName: string): Promise<Path | null> {
        try {
            const entry = await this.objectStorage.retrieve(`${userId}/${fileName}`); // <1>
            if (!entry.isPresent()) {
                return null;
            }
            const stream = entry.get().getInputStream();
            try {
                const destination = Files.createTempFile(userId, "temp");
                Files.copy(stream, destination, StandardCopyOption.REPLACE_EXISTING);
                return destination;
            } finally {
                stream.close();
            }
        } catch (e) {
            LOG.error("Error while trying to save profile picture to a local file", e);
            return null;
        }
    }
    //end::retrieve[]

    //tag::delete[]
    async deleteProfilePicture(userId: string, fileName: string): Promise<void> {
        const key = `${userId}/${fileName}`;
        await this.objectStorage.delete(key); // <1>
    }
    //end::delete[]

    //tag::paginated-listing[]
    async listProfilePicturesByPage(userId: string): Promise<void> {
        const prefix = `${userId}/`; // raw prefix filtering
        let continuation: string | null = null;
        do {
            const request = new ListObjectsRequest(2, prefix, continuation); // <1>
            const response: ListObjectsResponse = await this.objectStorage.listObjects(request);

            // Process the keys in this page
            for (const key of response.getKeys()) {
                console.log(`Found: ${key}`); // <2>
            }

            // Replay the continuation token returned by the provider for the next page
            continuation = response.getContinuationToken().orElse(null); // <3>
        } while (continuation !== null);
    }
    //end::paginated-listing[]

//tag::endclass[]
}
//end::endclass[]
