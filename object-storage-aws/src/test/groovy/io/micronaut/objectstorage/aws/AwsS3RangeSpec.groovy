package io.micronaut.objectstorage.aws

import io.micronaut.objectstorage.InputStreamMapper
import io.micronaut.objectstorage.ObjectStorageException
import io.micronaut.objectstorage.range.ByteRange
import io.micronaut.objectstorage.range.RangeNotSatisfiableException
import io.micronaut.objectstorage.range.RetrieveRangeRequest
import software.amazon.awssdk.core.ResponseInputStream
import software.amazon.awssdk.core.exception.SdkClientException
import software.amazon.awssdk.http.AbortableInputStream
import software.amazon.awssdk.services.s3.S3Client
import software.amazon.awssdk.services.s3.model.GetObjectRequest
import software.amazon.awssdk.services.s3.model.GetObjectResponse
import software.amazon.awssdk.services.s3.model.S3Exception
import spock.lang.Specification

class AwsS3RangeSpec extends Specification {

    S3Client client = Mock()
    AwsS3Operations operations = new AwsS3Operations(
        new AwsS3Configuration('default').tap { bucket = 'bucket' }, client, Stub(InputStreamMapper))
    RetrieveRangeRequest request = new RetrieveRangeRequest('key', ByteRange.of(5, 4), '"etag"')

    void 'a storage that ignores the range is an error and its object is not downloaded'() {
        given:
        boolean aborted = false
        def content = AbortableInputStream.create(new ByteArrayInputStream('micronaut'.bytes), { aborted = true })

        when:
        operations.retrieveRange(request)

        then:
        1 * client.getObject({ GetObjectRequest it ->
            it.bucket() == 'bucket' && it.key() == 'key' && it.range() == 'bytes=5-8' && it.ifMatch() == '"etag"'
        }) >> new ResponseInputStream<>(GetObjectResponse.builder().contentLength(9).build(), content)
        ObjectStorageException e = thrown()
        e.message == 'The storage ignored the range [bytes=5-8] and sent the whole object with key [key]'
        aborted
    }

    void 'the range "#contentRange" in a response is an error and the connection is released'() {
        given:
        boolean aborted = false
        def content = AbortableInputStream.create(new ByteArrayInputStream('naut'.bytes), { aborted = true })
        client.getObject(_ as GetObjectRequest) >> new ResponseInputStream<>(
            GetObjectResponse.builder().contentLength(4).contentRange(contentRange).build(), content)

        when:
        operations.retrieveRange(request)

        then:
        thrown(ObjectStorageException)
        aborted

        where:
        contentRange << ['bytes 5-8/*', 'bytes 8-5/9', 'bytes 5-8/3', 'bytes 0-3/9', 'bytes 5-7/9', '']
    }

    void 'an empty object without a range has no content'() {
        given:
        client.getObject(_ as GetObjectRequest) >> new ResponseInputStream<>(
            GetObjectResponse.builder().contentLength(0).build(), AbortableInputStream.createEmpty())

        when:
        operations.retrieveRange(request)

        then:
        thrown(RangeNotSatisfiableException)
    }

    void 'another failure is reported as such'() {
        given:
        client.getObject(_ as GetObjectRequest) >> { throw failure }

        when:
        operations.retrieveRange(request)

        then:
        ObjectStorageException e = thrown()
        e.class == ObjectStorageException
        e.cause.is(failure)
        e.message == 'Error when trying to retrieve the range [bytes=5-8] of the object with key [key]'

        where:
        failure << [S3Exception.builder().statusCode(503).message('Slow Down').build(), SdkClientException.create('unreachable')]
    }
}
