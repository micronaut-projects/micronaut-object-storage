package io.micronaut.objectstorage.local

import io.micronaut.objectstorage.range.ByteRange
import io.micronaut.objectstorage.range.ObjectModifiedException
import io.micronaut.objectstorage.range.ObjectStorageRange
import io.micronaut.objectstorage.range.RetrieveRangeRequest
import io.micronaut.objectstorage.request.UploadRequest
import spock.lang.Specification
import spock.lang.TempDir

import java.nio.file.Files
import java.nio.file.Path

class LocalStorageRangeSpec extends Specification {

    @TempDir
    Path directory

    LocalStorageOperations operations

    void setup() {
        def configuration = new LocalStorageConfiguration('default')
        // The provider has directories of its own beside the bucket
        configuration.path = Files.createDirectory(directory.resolve('bucket'))
        operations = new LocalStorageOperations(configuration, new LocalStorageObjectMetadataOperations(configuration))
    }

    void 'the content ends with the range however it is read'() {
        given:
        operations.upload(UploadRequest.fromBytes('micronaut'.bytes, 'key'))

        when:
        InputStream content = range(ByteRange.of(2, 5)).inputStream

        then:
        content.available() == 5
        content.skip(-1) == 0
        content.available() == 5
        content.read() == (int) ('c' as char)
        content.skip(1) == 1
        content.read(new byte[0]) == 0
        content.readNBytes(2) == 'on'.bytes
        content.available() == 1
        content.skip(10) == 1
        content.available() == 0
        content.read() == -1
        content.read(new byte[3]) == -1
        content.skip(1) == 0

        cleanup:
        content.close()
    }

    void 'reading #length bytes at #offset into one byte is refused with #left bytes left'() {
        given:
        operations.upload(UploadRequest.fromBytes('micronaut'.bytes, 'key'))
        InputStream content = range(ByteRange.of(2, 1)).inputStream
        content.skip(1 - left)

        when:
        content.read(new byte[1], offset, length)

        then:
        thrown(IndexOutOfBoundsException)
        content.available() == left

        cleanup:
        content.close()

        where:
        [left, [offset, length]] << [[1, 0], [[0, 2], [1, 1], [-1, 1], [0, -1]]].combinations()
    }

    void 'the content is of the object that the ETag is of, even if the object is replaced meanwhile'() {
        given:
        operations.upload(UploadRequest.fromBytes('micronaut'.bytes, 'key'))

        when:
        ObjectStorageRange<Path> range = range(ByteRange.of(5, 4))
        operations.upload(UploadRequest.fromBytes('object-storage'.bytes, 'key'))

        then:
        range.inputStream.withCloseable { it.text } == 'naut'
    }

    void 'a file that was not uploaded has ranges but no ETag'() {
        given:
        Files.writeString(directory.resolve('bucket/key'), 'micronaut')

        when:
        ObjectStorageRange<Path> range = range(ByteRange.last(4))

        then:
        range.inputStream.withCloseable { it.text } == 'naut'
        range.ETag.empty
        range.contentType.empty

        when:
        operations.retrieveRange(new RetrieveRangeRequest('key', ByteRange.last(4), 'etag'))

        then:
        thrown(ObjectModifiedException)
    }

    void 'the content type of #key is #expected if it was uploaded with #contentType'() {
        given:
        operations.upload(UploadRequest.fromBytes('{}'.bytes, key, contentType))

        when:
        ObjectStorageRange<Path> range = operations.retrieveRange(new RetrieveRangeRequest(key, ByteRange.from(0))).get()
        range.inputStream.close()

        then:
        range.contentType == Optional.of(expected)

        where:
        key        | contentType        || expected
        'key'      | 'application/json' || 'application/json'
        'key.html' | 'application/json' || 'application/json'
        'key.html' | null               || 'text/html'
    }

    void 'a directory is not an object'() {
        given:
        operations.upload(UploadRequest.fromBytes('micronaut'.bytes, 'directory/key'))

        expect:
        operations.retrieveRange(new RetrieveRangeRequest('directory', ByteRange.from(0))).empty
    }

    private ObjectStorageRange<Path> range(ByteRange byteRange) {
        operations.retrieveRange(new RetrieveRangeRequest('key', byteRange)).get()
    }
}
