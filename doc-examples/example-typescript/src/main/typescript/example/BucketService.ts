import { BucketOperations, ReactiveBucketOperations } from "java:io.micronaut.objectstorage.bucket";
import { Named, Singleton } from "java:jakarta.inject";

//tag::beginclass[]
@Singleton
export class BucketService {

    constructor(@Named("default") private readonly bucketOperations: BucketOperations<any>,
                @Named("default") private readonly reactiveBucketOperations: ReactiveBucketOperations<any>) {
    }
//end::beginclass[]

    //tag::bucket-operations[]
    async manageBucket(name: string): Promise<void> {
        await this.bucketOperations.create(name);
        const exists = await this.bucketOperations.exists(name);
        const bucket = await this.bucketOperations.retrieve(name);
        bucket.ifPresent(entry => console.log(entry.name()));
        if (exists) {
            await this.bucketOperations.delete(name);
        }
    }
    //end::bucket-operations[]

    //tag::reactive-bucket-operations[]
    async manageBucketReactive(name: string): Promise<boolean> {
        for await (const _ of this.reactiveBucketOperations.create(name)) {
            // the publisher completes without an item
        }
        for await (const exists of this.reactiveBucketOperations.exists(name)) {
            return exists;
        }
        return false;
    }
    //end::reactive-bucket-operations[]

//tag::endclass[]
}
//end::endclass[]
