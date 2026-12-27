package io.micronaut.objectstorage.googlecloud

import com.google.cloud.storage.Blob
import io.micronaut.objectstorage.range.ContentRange
import spock.lang.Specification

class GoogleCloudStorageRangeSpec extends Specification {

    void 'the metadata is empty for an object that has none'() {
        given:
        Blob blob = Mock() {
            getMetadata() >> null
        }

        expect:
        new GoogleCloudStorageRange(blob, new ContentRange(5, 4, 9)).metadata == [:]
        new GoogleCloudStorageEntry(blob).metadata == [:]
    }
}
