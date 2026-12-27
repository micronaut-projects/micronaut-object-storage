package io.micronaut.objectstorage.oraclecloud

import com.oracle.bmc.objectstorage.model.ListObjects
import com.oracle.bmc.objectstorage.model.ObjectSummary
import com.oracle.bmc.objectstorage.requests.ListObjectsRequest
import com.oracle.bmc.objectstorage.responses.ListObjectsResponse

/**
 * Lists object names with the documented semantics of the OCI ListObjects operation: {@code start} is inclusive,
 * {@code startAfter} is exclusive, and {@code nextStartWith} names the first object of the next page.
 */
class OciObjectListing {

    private final List<String> names

    OciObjectListing(List<String> names) {
        this.names = names.sort(false)
    }

    ListObjectsResponse list(ListObjectsRequest request) {
        List<String> matching = names.findAll { name ->
            (request.prefix == null || name.startsWith(request.prefix)) &&
                (request.start == null || name >= request.start) &&
                (request.startAfter == null || name > request.startAfter)
        }
        ListObjectsResponse.builder()
            .__httpStatusCode__(200)
            .listObjects(ListObjects.builder()
                .objects(matching.take(request.limit).collect { name -> ObjectSummary.builder().name(name).build() })
                .nextStartWith(matching[request.limit])
                .build())
            .build()
    }
}
