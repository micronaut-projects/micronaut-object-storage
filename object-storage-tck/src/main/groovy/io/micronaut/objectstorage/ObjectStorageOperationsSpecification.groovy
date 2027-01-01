/*
 * Copyright 2017-2022 original authors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package io.micronaut.objectstorage

import io.micronaut.objectstorage.bucket.BucketOperations
import io.micronaut.objectstorage.range.ByteRange
import io.micronaut.objectstorage.range.ContentRange
import io.micronaut.objectstorage.range.ObjectModifiedException
import io.micronaut.objectstorage.range.ObjectStorageRange
import io.micronaut.objectstorage.range.RangeNotSatisfiableException
import io.micronaut.objectstorage.range.RangedObjectStorageOperations
import io.micronaut.objectstorage.range.RetrieveRangeRequest
import io.micronaut.objectstorage.request.CreatePresignedUploadRequest
import io.micronaut.objectstorage.request.ListObjectsRequest
import io.micronaut.objectstorage.request.UploadRequest
import io.micronaut.objectstorage.response.ListObjectsResponse
import io.micronaut.objectstorage.response.PresignedUpload
import io.micronaut.objectstorage.response.UploadResponse
import org.opentest4j.TestAbortedException
import spock.lang.Specification
import spock.util.concurrent.PollingConditions

import java.io.ByteArrayInputStream
import java.net.HttpURLConnection
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.time.Duration
import java.util.concurrent.ThreadLocalRandom

abstract class ObjectStorageOperationsSpecification extends Specification {

    public static final String TEXT = 'micronaut'
    public static final String NEW_TEXT = 'object-storage'
    public static final Map<String, String> METADATA = [project: "micronaut-object-storage"]
    public static final String CONTENT_TYPE = "text/plain"
    private static final List<String> PAGINATED_LISTING_KEYS = [
            'animals/cat.txt',
            'animals/dog.txt',
            'animals/mammals/fox.txt',
            'plants/oak.txt',
            'plants/pine.txt',
    ]

    void 'it can upload, get and delete object from file'(TestFile testFile) {
        given: 'a temporary file'
        ObjectStorageOperations<?, ?, ?> storage = getObjectStorage()
        Path path = testFile.path
        String key = testFile.uploadRequest.key
        PollingConditions conditions = new PollingConditions(timeout: 30)

        when: 'creating the upload request'
        UploadRequest uploadRequest = testFile.uploadRequest
        uploadRequest.metadata = METADATA
        uploadRequest.contentType = CONTENT_TYPE

        then: 'the file does not exist yet'
        !storage.exists(uploadRequest.key)
        !storage.listObjects()

        when: 'uploading the file'
        UploadResponse response = storage.upload(uploadRequest)

        then: 'the file exists'
        response.ETag
        storage.exists(uploadRequest.key)
        storage.listObjects().size() == 1
        storage.listObjects().first() == uploadRequest.key

        when: 'retrieving the file'
        Optional<ObjectStorageEntry<?>> objectStorageEntry = storage.retrieve(key)

        then: 'the file exists'
        objectStorageEntry.isPresent()
        objectStorageEntry.get().key == key
        objectStorageEntry.get().nativeEntry
        if (emulatorSupportsMetadata()) {
            assert objectStorageEntry.get().metadata == METADATA
        }
        objectStorageEntry.get().contentType == Optional.of(CONTENT_TYPE)

        when: 'reading the file content'
        String text = objectStorageEntry.get().inputStream.text

        then: 'the content is the same as the source'
        text
        text == TEXT

        when: 'updating the file'
        if (emulatorSupportsUpdate()) {
            path.toFile().text = NEW_TEXT
            if (key.contains('/')) {
                String dirKey = key.substring(0, key.lastIndexOf('/'))
                uploadRequest = UploadRequest.fromPath(path, dirKey)
            } else {
                uploadRequest = UploadRequest.fromPath(path)
            }
            uploadRequest.metadata = METADATA
            uploadRequest.contentType = CONTENT_TYPE
            response = storage.upload(uploadRequest)
        }

        then: 'the file exists'
        if (emulatorSupportsUpdate()) {
            assert response.ETag
            assert storage.exists(uploadRequest.key)
            assert storage.listObjects().size() == 1
            assert storage.listObjects().first() == uploadRequest.key
        }

        when: 'retrieving the file'
        if (emulatorSupportsUpdate()) {
            objectStorageEntry = storage.retrieve(key)
        }

        then: 'the file has the new text and correct metadata and content type'
        if (emulatorSupportsUpdate()) {
            assert objectStorageEntry.get().inputStream.text == NEW_TEXT
            assert objectStorageEntry.get().metadata == METADATA
            assert objectStorageEntry.get().contentType.get() == CONTENT_TYPE
        }

        when: 'copying the file to a new location'
        String newKey = "newFile.txt"
        if (emulatorSupportsCopy()) {
            storage.copy(key, newKey)
        }

        then: 'the file also exists'
        if (emulatorSupportsCopy()) {
            assert storage.exists(key)
            conditions.eventually {
                storage.exists(newKey)
            }
            assert storage.exists(newKey)
            assert storage.listObjects().size() == 2
        }

        and: 'it has metadata and content type'
        if (emulatorSupportsCopy()) {
            assert storage.retrieve(newKey).get().metadata == METADATA
            assert storage.retrieve(newKey).get().contentType.get() == CONTENT_TYPE
        }

        when: 'deleting the files'
        storage.delete(key)
        if (emulatorSupportsCopy()) {
            storage.delete(newKey)
        }

        then: 'the files do not exist'
        noExceptionThrown()
        !storage.exists(key)
        if (emulatorSupportsCopy()) {
            assert !storage.exists(newKey)
        }
        !storage.listObjects()

        when: 'retrieving the file'
        objectStorageEntry = storage.retrieve(key)

        then: 'the file does not exist'
        !objectStorageEntry.isPresent()

        where:
        testFile << [
                createTestFile(),
                createTestFile('dir'),
                createTestFile('dir/subdir'),
        ]
    }

    void 'it can upload, get and delete object from an input stream'() {
        given:
        ObjectStorageOperations<?, ?, ?> storage = getObjectStorage()
        byte[] bytes = 'streaming-object-storage'.bytes
        String key = 'streams/upload.txt'
        UploadRequest uploadRequest = UploadRequest.fromInputStream(
            new ByteArrayInputStream(bytes),
            key,
            CONTENT_TYPE,
            bytes.length as long
        )
        uploadRequest.metadata = METADATA

        when:
        UploadResponse response = storage.upload(uploadRequest)
        Optional<ObjectStorageEntry<?>> objectStorageEntry = storage.retrieve(key)

        then:
        response.ETag
        objectStorageEntry.present
        objectStorageEntry.get().inputStream.bytes == bytes
        objectStorageEntry.get().contentType == Optional.of(CONTENT_TYPE)
        if (emulatorSupportsMetadata()) {
            assert objectStorageEntry.get().metadata == METADATA
        }

        cleanup:
        storage.delete(key)
    }

    void 'it can list objects with portable pagination semantics'() {
        given:
        ObjectStorageOperations<?, ?, ?> storage = getObjectStorage()
        List<TestFile> testFiles = PAGINATED_LISTING_KEYS.collect { key ->
            createTestFileForKey(key)
        }
        testFiles.each { storage.upload(it.uploadRequest) }

        when: 'listing the full dataset across sequential pages'
        ListObjectsRequest firstPageRequest = new ListObjectsRequest(2)
        ListObjectsResponse firstPage = storage.listObjects(firstPageRequest)
        ListObjectsResponse replayedFirstPage = storage.listObjects(firstPageRequest)
        List<ListObjectsResponse> pages = collectPages(storage, firstPageRequest)
        List<String> combinedKeys = pages.collectMany { it.keys }

        then: 'pages stay bounded, replay is stable, and sequential union is complete without adjacent duplicates'
        pages
        pages.every { it.keys.size() <= firstPageRequest.pageSize }
        replayedFirstPage.keys == firstPage.keys
        replayedFirstPage.continuationToken == firstPage.continuationToken
        pages.first().keys == firstPage.keys
        pages.first().continuationToken == firstPage.continuationToken
        pages.dropRight(1).every { it.keys }
        adjacentPages(pages).every { pair -> !pair[0].keys.intersect(pair[1].keys) }
        combinedKeys.toSet() == PAGINATED_LISTING_KEYS.toSet()
        combinedKeys.size() == PAGINATED_LISTING_KEYS.size()
        !pages.last().continuationToken.present

        when: 'listing only the animals prefix'
        ListObjectsRequest animalsRequest = new ListObjectsRequest(2, 'animals/')
        List<ListObjectsResponse> animalPages = collectPages(storage, animalsRequest)
        List<String> animalKeys = animalPages.collectMany { it.keys }

        then: 'prefix filtering remains portable and excludes non-matching keys'
        animalPages
        animalPages.every { it.keys.size() <= animalsRequest.pageSize }
        animalKeys.every { it.startsWith('animals/') }
        animalKeys.toSet() == PAGINATED_LISTING_KEYS.findAll { it.startsWith('animals/') }.toSet()
        animalKeys.size() == PAGINATED_LISTING_KEYS.count { it.startsWith('animals/') }
        animalPages.dropRight(1).every { it.keys }
        adjacentPages(animalPages).every { pair -> !pair[0].keys.intersect(pair[1].keys) }
        !animalPages.last().continuationToken.present

        cleanup:
        testFiles.each { storage.delete(it.uploadRequest.key) }
    }

    void 'it can retrieve a range of an object'() {
        given:
        String key = "ranges/${System.nanoTime()}.txt"
        RangedObjectStorageOperations<?> ranged = getRangedObjectStorage()
        UploadRequest uploadRequest = UploadRequest.fromBytes(TEXT.bytes, key, CONTENT_TYPE)
        uploadRequest.metadata = METADATA
        UploadResponse<?> uploaded = objectStorage.upload(uploadRequest)

        expect:
        [
            (ByteRange.of(0, 5))   : ['micro', new ContentRange(0, 5, 9)],
            (ByteRange.of(5, 4))   : ['naut', new ContentRange(5, 4, 9)],
            (ByteRange.of(8, 1))   : ['t', new ContentRange(8, 1, 9)],
            (ByteRange.of(5, 100)) : ['naut', new ContentRange(5, 4, 9)],
            (ByteRange.from(5))    : ['naut', new ContentRange(5, 4, 9)],
            (ByteRange.from(0))    : [TEXT, new ContentRange(0, 9, 9)],
            (ByteRange.last(4))    : ['naut', new ContentRange(5, 4, 9)],
            (ByteRange.last(100))  : [TEXT, new ContentRange(0, 9, 9)],
        ].each { byteRange, expected ->
            ObjectStorageRange<?> range = ranged.retrieveRange(new RetrieveRangeRequest(key, byteRange)).get()
            assert range.inputStream.withCloseable { it.text } == expected[0]
            assert range.contentRange == expected[1]
            assert range.key == key
            assert range.ETag == Optional.of(uploaded.ETag)
            assert range.contentType == Optional.of(CONTENT_TYPE)
            if (emulatorSupportsMetadata()) {
                assert range.metadata == METADATA
            }
        }

        cleanup:
        if (ranged) {
            objectStorage.delete(key)
        }
    }

    void 'it has no range for a missing object'() {
        given:
        RangedObjectStorageOperations<?> ranged = getRangedObjectStorage()

        expect:
        ranged.retrieveRange(new RetrieveRangeRequest("ranges/missing-${System.nanoTime()}", byteRange)).empty

        where:
        byteRange << [ByteRange.of(0, 5), ByteRange.from(5), ByteRange.last(5)]
    }

    void 'it refuses a range without any byte of the object'() {
        given:
        String key = "ranges/${System.nanoTime()}.txt"
        RangedObjectStorageOperations<?> ranged = getRangedObjectStorage()
        objectStorage.upload(UploadRequest.fromBytes(content.bytes, key, CONTENT_TYPE))

        when:
        ranged.retrieveRange(new RetrieveRangeRequest(key, byteRange))

        then:
        thrown(RangeNotSatisfiableException)

        cleanup:
        if (ranged) {
            objectStorage.delete(key)
        }

        where:
        content | byteRange
        TEXT    | ByteRange.of(9, 1)
        TEXT    | ByteRange.from(100)
        ''      | ByteRange.of(0, 1)
        ''      | ByteRange.from(0)
        ''      | ByteRange.last(1)
    }

    void 'it can retrieve further ranges of the same object by its ETag'() {
        given:
        String key = "ranges/${System.nanoTime()}.txt"
        RangedObjectStorageOperations<?> ranged = getRangedObjectStorage()
        objectStorage.upload(UploadRequest.fromBytes(TEXT.bytes, key, CONTENT_TYPE))

        when:
        ObjectStorageRange<?> first = ranged.retrieveRange(new RetrieveRangeRequest(key, ByteRange.of(0, 5))).get()
        first.inputStream.close()
        String eTag = first.ETag.get()

        then:
        [ByteRange.from(5), ByteRange.last(4)].each { next ->
            ObjectStorageRange<?> second = ranged.retrieveRange(new RetrieveRangeRequest(key, next, eTag)).get()
            assert second.inputStream.withCloseable { it.text } == 'naut'
        }

        when:
        objectStorage.upload(UploadRequest.fromBytes(NEW_TEXT.bytes, key, CONTENT_TYPE))
        ranged.retrieveRange(new RetrieveRangeRequest(key, byteRange, eTag))

        then:
        thrown(ObjectModifiedException)

        cleanup:
        if (ranged) {
            objectStorage.delete(key)
        }

        where:
        byteRange << [ByteRange.from(5), ByteRange.last(4)]
    }

    void 'it can upload an object through a portable presigned request when supported'() {
        given:
        ObjectStorageOperations<?, ?, ?> storage = getObjectStorage()
        String key = "presigned-${Math.abs(ThreadLocalRandom.current().nextLong())}.txt"
        if (!supportsPresignedUploadRoundTrip()) {
            throw new TestAbortedException("Presigned upload round-trip is not enabled for this provider/environment")
        }
        byte[] payload = NEW_TEXT.getBytes(StandardCharsets.UTF_8)
        CreatePresignedUploadRequest request = new CreatePresignedUploadRequest(key, Duration.ofMinutes(5))
        request.contentType = CONTENT_TYPE
        request.contentLength = payload.length
        request.metadata = METADATA
        PollingConditions conditions = new PollingConditions(timeout: 30)

        when:
        PresignedUpload presignedUpload = storage.createPresignedUpload(request)
            .orElseThrow(() -> new AssertionError("Expected provider to create a presigned upload request"))
        int statusCode = uploadViaPresignedRequest(presignedUpload, payload)

        then:
        statusCode >= 200
        statusCode < 300
        presignedUpload.method == "PUT"
        presignedUpload.expiration.isAfter(java.time.Instant.now())
        conditions.eventually {
            assert storage.exists(key)
            assert storage.retrieve(key).present
        }

        when:
        ObjectStorageEntry<?> entry = storage.retrieve(key).orElseThrow()

        then:
        entry.inputStream.text == NEW_TEXT
        if (emulatorSupportsMetadata()) {
            assert entry.metadata == METADATA
        }
        entry.contentType == Optional.of(CONTENT_TYPE)

        cleanup:
        if (supportsPresignedUploadRoundTrip()) {
            storage.delete(key)
        }
    }

    abstract ObjectStorageOperations<?, ?, ?> getObjectStorage()

    abstract BucketOperations<?> getBucketOperations()

    /**
     * Call this in a {@code given} block: Spock reports an aborted test as a failure in blocks with conditions.
     */
    RangedObjectStorageOperations<?> getRangedObjectStorage() {
        if (!(objectStorage instanceof RangedObjectStorageOperations)) {
            throw new TestAbortedException('The storage does not implement ranged reads')
        }
        return objectStorage as RangedObjectStorageOperations<?>
    }

    boolean supportsPresignedUploadRoundTrip() {
        false
    }

    boolean emulatorSupportsMetadata() {
        true
    }

    boolean emulatorSupportsUpdate() {
        true
    }

    boolean emulatorSupportsCopy() {
        true
    }

    static Path createTempFile() {
        Path path = Files.createTempFile('test-file', '.txt')
        path.toFile().text = TEXT
        return path
    }

    static TestFile createTestFile(String dir = null) {
        Path path = createTempFile()
        UploadRequest uploadRequest
        if (dir) {
            uploadRequest = UploadRequest.fromPath(path, dir)
        } else {
            uploadRequest = UploadRequest.fromPath(path)
        }
        return new TestFile(path: path, uploadRequest: uploadRequest)
    }

    static TestFile createTestFileForKey(String key) {
        Path path = createTempFile()
        return new TestFile(path: path, uploadRequest: UploadRequest.fromBytes(TEXT.bytes, key, CONTENT_TYPE))
    }

    private static int uploadViaPresignedRequest(PresignedUpload presignedUpload, byte[] payload) {
        HttpURLConnection connection = (HttpURLConnection) presignedUpload.uri.toURL().openConnection()
        connection.requestMethod = presignedUpload.method
        connection.doOutput = true
        connection.instanceFollowRedirects = false
        connection.connectTimeout = 10_000
        connection.readTimeout = 30_000
        connection.setFixedLengthStreamingMode(payload.length)
        presignedUpload.headers.forEach { name, values ->
            if (!name.equalsIgnoreCase("Content-Length") && !name.equalsIgnoreCase("Host")) {
                values.each { value ->
                    connection.addRequestProperty(name, value)
                }
            }
        }
        connection.outputStream.withCloseable { outputStream ->
            outputStream.write(payload)
        }
        int responseCode = connection.responseCode
        if (responseCode >= 400) {
            String errorBody = connection.errorStream != null ? connection.errorStream.text : ""
            throw new AssertionError("Presigned upload failed with HTTP ${responseCode}: ${errorBody}")
        }
        return responseCode
    }

    private static List<ListObjectsResponse> collectPages(ObjectStorageOperations<?, ?, ?> storage, ListObjectsRequest request) {
        List<ListObjectsResponse> pages = []
        ListObjectsRequest currentRequest = request
        Set<String> seenTokens = [] as Set
        int maxPages = PAGINATED_LISTING_KEYS.size() + 1
        while (true) {
            ListObjectsResponse page = storage.listObjects(currentRequest)
            pages << page
            Optional<String> continuationToken = page.continuationToken
            if (!continuationToken.present) {
                return pages
            }
            assert seenTokens.add(continuationToken.get()): "Repeated continuation token returned while collecting pages"
            assert pages.size() <= maxPages: "Exceeded maximum expected page count while collecting pages"
            currentRequest = new ListObjectsRequest(request.pageSize, request.prefix.orElse(null), continuationToken.get())
        }
    }

    private static List<List<ListObjectsResponse>> adjacentPages(List<ListObjectsResponse> pages) {
        (0..<Math.max(pages.size() - 1, 0)).collect { index ->
            [pages[index], pages[index + 1]]
        }
    }

    static class TestFile {
        Path path
        UploadRequest uploadRequest
    }
}
