package io.micronaut.objectstorage.oraclecloud

import com.oracle.bmc.auth.RegionProvider
import com.oracle.bmc.model.BmcException
import com.oracle.bmc.model.Range
import com.oracle.bmc.objectstorage.ObjectStorage
import com.oracle.bmc.objectstorage.requests.GetObjectRequest
import com.oracle.bmc.objectstorage.responses.GetObjectResponse
import io.micronaut.objectstorage.ObjectStorageException
import io.micronaut.objectstorage.range.ByteRange
import io.micronaut.objectstorage.range.ContentRange
import io.micronaut.objectstorage.range.ObjectModifiedException
import io.micronaut.objectstorage.range.RangeNotSatisfiableException
import io.micronaut.objectstorage.range.RetrieveRangeRequest
import spock.lang.Specification

class OracleCloudStorageRangeSpec extends Specification {

    ObjectStorage client = Mock()
    OracleCloudStorageConfiguration configuration = Stub() {
        getBucket() >> 'bucket'
        getNamespace() >> 'namespace'
    }
    OracleCloudStorageOperations operations = new OracleCloudStorageOperations(configuration, client, Stub(RegionProvider))

    void 'requests #header for #byteRange'() {
        when:
        def range = operations.retrieveRange(new RetrieveRangeRequest('key', byteRange, 'etag')).get()

        then:
        1 * client.getObject({ GetObjectRequest it ->
            it.namespaceName == 'namespace' && it.bucketName == 'bucket' && it.objectName == 'key' &&
                it.range.toString() == header && it.ifMatch == 'etag'
        }) >> GetObjectResponse.builder()
            .contentRange(Range.parse('bytes 5-8/9'))
            .contentLength(4)
            .contentType('text/plain')
            .opcMeta([project: 'micronaut'])
            .eTag('etag')
            .inputStream(new ByteArrayInputStream('naut'.bytes))
            .build()
        range.inputStream.text == 'naut'
        range.contentRange == new ContentRange(5, 4, 9)
        range.ETag.get() == 'etag'
        range.contentType.get() == 'text/plain'
        range.metadata == [project: 'micronaut']

        where:
        byteRange          | header
        ByteRange.of(5, 4) | 'bytes=5-8'
        ByteRange.from(5)  | 'bytes=5-'
        ByteRange.last(4)  | 'bytes=-4'
    }

    void 'has no range when the status is 404'() {
        given:
        client.getObject(_) >> { throw new BmcException(404, 'ObjectNotFound', 'not found', 'request-id') }

        expect:
        operations.retrieveRange(new RetrieveRangeRequest('key', ByteRange.of(5, 4))).empty
    }

    void 'the status #status is a #type.simpleName'() {
        given:
        def failure = new BmcException(status, 'Code', 'message', 'request-id')
        client.getObject(_) >> { throw failure }

        when:
        operations.retrieveRange(new RetrieveRangeRequest('key', ByteRange.of(5, 4), 'etag'))

        then:
        ObjectStorageException e = thrown()
        e.class == type
        e.cause.is(failure)

        where:
        status | type
        412    | ObjectModifiedException
        416    | RangeNotSatisfiableException
        429    | ObjectStorageException
        -1     | ObjectStorageException
    }

    void 'the range "#contentRange" in a response is an error and the connection is released'() {
        given:
        InputStream content = Mock()
        client.getObject(_) >> GetObjectResponse.builder().contentLength(4).contentRange(Range.parse(contentRange)).inputStream(content).build()

        when:
        operations.retrieveRange(new RetrieveRangeRequest('key', ByteRange.of(5, 4)))

        then:
        1 * content.close()
        ObjectStorageException e = thrown()
        e.class == ObjectStorageException

        where:
        contentRange << ['bytes 5-8/*', 'bytes 5-/9', 'bytes 8-5/9', 'bytes 5-8/3', 'bytes 0-3/9', 'bytes 5-7/9']
    }

    void 'a response with #length bytes and without a range is a #type.simpleName'() {
        given:
        InputStream content = Mock()
        client.getObject(_) >> GetObjectResponse.builder().contentLength(length).inputStream(content).build()

        when:
        operations.retrieveRange(new RetrieveRangeRequest('key', ByteRange.of(0, 4)))

        then:
        1 * content.close()
        ObjectStorageException e = thrown()
        e.class == type

        where:
        length | type
        0      | RangeNotSatisfiableException
        9      | ObjectStorageException
    }
}
