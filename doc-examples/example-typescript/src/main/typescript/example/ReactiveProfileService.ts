import { ReactiveObjectStorageOperations } from "java:io.micronaut.objectstorage";
import { Singleton } from "java:jakarta.inject";

//tag::class[]
@Singleton
export class ReactiveProfileService {

    constructor(private readonly objectStorage: ReactiveObjectStorageOperations<any, any, any>) {
    }
}
//end::class[]
