package io.micronaut.objectstorage.azure

import com.azure.storage.blob.BlobServiceClientBuilder
import com.azure.storage.common.policy.RequestRetryOptions
import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import io.micronaut.objectstorage.ObjectStorageException
import io.micronaut.objectstorage.range.ByteRange
import io.micronaut.objectstorage.range.ContentRange
import io.micronaut.objectstorage.range.ObjectModifiedException
import io.micronaut.objectstorage.range.RangeNotSatisfiableException
import io.micronaut.objectstorage.range.RetrieveRangeRequest
import spock.lang.Specification

/**
 * Azurite does not support the API version of the client, so this has a server with the part of the API that ranges need.
 */
class AzureBlobStorageRangeSpec extends Specification {

    byte[] content = 'micronaut'.bytes
    // The client removes the quotes from the ETag of a response, and sends it back without them.
    String eTag = '0x1'
    String eTagAfterProperties
    int failure
    List<String> requests = []

    HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.loopbackAddress, 0), 0).tap {
        createContext('/', this::handle)
        start()
    }

    AzureBlobStorageOperations operations = new AzureBlobStorageOperations(
        new BlobServiceClientBuilder()
            .endpoint("http://127.0.0.1:${server.address.port}/account")
            .retryOptions(new RequestRetryOptions(null, 1, (Integer) null, null, null, null))
            .buildClient()
            .getBlobContainerClient('container'),
        null
    )

    void cleanup() {
        server.stop(0)
    }

    void 'reads #byteRange with #expectedRequests'() {
        when:
        def range = operations.retrieveRange(new RetrieveRangeRequest('key', byteRange)).get()

        then:
        range.inputStream.withCloseable { it.text } == text
        range.contentRange == contentRange
        range.ETag.get() == '0x1'
        range.key == 'key'
        range.contentType.get() == 'text/plain'
        requests == expectedRequests

        where:
        byteRange            | text        | contentRange              | expectedRequests
        ByteRange.of(5, 4)   | 'naut'      | new ContentRange(5, 4, 9) | ['GET bytes=5-8']
        ByteRange.of(5, 100) | 'naut'      | new ContentRange(5, 4, 9) | ['GET bytes=5-104']
        ByteRange.from(5)    | 'naut'      | new ContentRange(5, 4, 9) | ['GET bytes=5-4194308']
        ByteRange.last(4)    | 'naut'      | new ContentRange(5, 4, 9) | ['HEAD', 'GET bytes=5-8 if 0x1']
        ByteRange.last(100)  | 'micronaut' | new ContentRange(0, 9, 9) | ['HEAD', 'GET bytes=0-8 if 0x1']
    }

    void 'reads a large range in parts of the same object'() {
        given:
        int part = 4 * 1024 * 1024
        content = new byte[3 * part]
        new Random(1).nextBytes(content)

        when:
        def range = operations.retrieveRange(new RetrieveRangeRequest('key', ByteRange.of(10, part + 5))).get()

        then:
        range.inputStream.bytes == Arrays.copyOfRange(content, 10, part + 15)
        requests == ["GET bytes=10-${part + 9}", "GET bytes=${part + 10}-${part + 14} if 0x1"]
    }

    void 'refuses #byteRange of the content "#text"'() {
        given:
        content = text.bytes

        when:
        operations.retrieveRange(new RetrieveRangeRequest('key', byteRange))

        then:
        thrown(RangeNotSatisfiableException)

        where:
        text        | byteRange
        'micronaut' | ByteRange.of(9, 1)
        'micronaut' | ByteRange.from(100)
        ''          | ByteRange.of(0, 1)
        ''          | ByteRange.from(0)
        ''          | ByteRange.last(1)
    }

    void 'refuses #byteRange of an object with another ETag'() {
        when:
        operations.retrieveRange(new RetrieveRangeRequest('key', byteRange, '0x2'))

        then:
        ObjectModifiedException e = thrown()
        e.message == 'The object with key [key] does not have the ETag [0x2]'

        where:
        byteRange << [ByteRange.of(5, 4), ByteRange.last(4)]
    }

    void 'refuses the end of an object that is replaced after its size was read'() {
        given:
        eTagAfterProperties = '0x2'

        when:
        operations.retrieveRange(new RetrieveRangeRequest('key', ByteRange.last(4)))

        then:
        ObjectModifiedException e = thrown()
        e.message == 'The object with key [key] was replaced during the request'
    }

    void 'has no range when the status is 404'() {
        given:
        failure = 404

        expect:
        operations.retrieveRange(new RetrieveRangeRequest('key', byteRange)).empty

        where:
        byteRange << [ByteRange.of(5, 4), ByteRange.last(4)]
    }

    void 'reports another failure as such'() {
        given:
        failure = 403

        when:
        operations.retrieveRange(new RetrieveRangeRequest('key', byteRange))

        then:
        ObjectStorageException e = thrown()
        e.class == ObjectStorageException
        e.cause.statusCode == 403

        where:
        byteRange << [ByteRange.of(5, 4), ByteRange.last(4)]
    }

    void 'reports a failed connection as a failure of the storage'() {
        given:
        server.stop(0)

        when:
        operations.retrieveRange(new RetrieveRangeRequest('key', byteRange))

        then:
        ObjectStorageException e = thrown()
        e.message == "Error when trying to retrieve the range [$byteRange] of the object with key [key]"
        e.cause

        where:
        byteRange << [ByteRange.of(5, 4), ByteRange.last(4)]
    }

    private void handle(HttpExchange exchange) {
        exchange.withCloseable {
            assert exchange.requestURI.path == '/account/container/key'
            String header = exchange.requestHeaders.getFirst('x-ms-range')
            String ifMatch = exchange.requestHeaders.getFirst('If-Match')
            requests << [exchange.requestMethod, header, ifMatch ? "if $ifMatch" : null].findAll().join(' ')
            def headers = exchange.responseHeaders
            if (failure) {
                exchange.sendResponseHeaders(failure, -1)
                return
            }
            if (ifMatch && ifMatch != eTag) {
                headers.set('x-ms-error-code', 'ConditionNotMet')
                exchange.sendResponseHeaders(412, -1)
                return
            }
            headers.set('ETag', "\"$eTag\"")
            headers.set('Content-Type', 'text/plain')
            headers.set('x-ms-blob-type', 'BlockBlob')
            if (exchange.requestMethod == 'HEAD') {
                headers.set('Content-Length', String.valueOf(content.length))
                exchange.sendResponseHeaders(200, -1)
                eTag = eTagAfterProperties ?: eTag
                return
            }
            if (!header || header == 'bytes=0--1') {
                exchange.sendResponseHeaders(200, content.length ?: -1)
                exchange.responseBody.write(content)
                return
            }
            def (first, last) = header.substring('bytes='.length()).split('-').collect { it as long }
            if (first >= content.length) {
                headers.set('Content-Range', "bytes */$content.length")
                headers.set('x-ms-error-code', 'InvalidRange')
                exchange.sendResponseHeaders(416, -1)
                return
            }
            last = Math.min(last, content.length - 1)
            headers.set('Content-Range', "bytes $first-$last/$content.length")
            exchange.sendResponseHeaders(206, last - first + 1)
            exchange.responseBody.write(content, first as int, (last - first + 1) as int)
        }
    }
}
