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
        configuration.path = directory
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
        Files.writeString(directory.resolve('key'), 'micronaut')

        expect:
        range(ByteRange.last(4)).inputStream.withCloseable { it.text } == 'naut'
        range(ByteRange.last(4)).ETag.empty

        when:
        operations.retrieveRange(new RetrieveRangeRequest('key', ByteRange.last(4), 'etag'))

        then:
        thrown(ObjectModifiedException)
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
