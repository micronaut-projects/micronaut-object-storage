package io.micronaut.objectstorage.oraclecloud

import com.oracle.bmc.auth.RegionProvider
import com.oracle.bmc.model.BmcException
import com.oracle.bmc.objectstorage.ObjectStorage
import com.oracle.bmc.objectstorage.requests.ListObjectsRequest as OciListObjectsRequest
import io.micronaut.objectstorage.request.ListObjectsRequest
import spock.lang.Specification

class OracleCloudStoragePaginationSpec extends Specification {

    void 'it lists every object once when replaying OCI nextStartWith tokens'() {
        given:
        OracleCloudStorageConfiguration configuration = Stub() {
            getBucket() >> 'bucket'
            getNamespace() >> 'namespace'
        }
        ObjectStorage client = Mock()
        OracleCloudStorageOperations operations = new OracleCloudStorageOperations(configuration, client, Stub(RegionProvider))
        OciObjectListing listing = new OciObjectListing([
            'animals/cat.txt', 'animals/dog.txt', 'animals/mammals/fox.txt', 'animals/owl.txt', 'animals/zebra.txt', 'plants/oak.txt'
        ])

        when:
        def firstPage = operations.listObjects(new ListObjectsRequest(2, 'animals/', null))
        def secondPage = operations.listObjects(new ListObjectsRequest(2, 'animals/', firstPage.continuationToken.orElse(null)))
        def replayedSecondPage = operations.listObjects(new ListObjectsRequest(2, 'animals/', firstPage.continuationToken.orElse(null)))
        def terminalPage = operations.listObjects(new ListObjectsRequest(2, 'animals/', secondPage.continuationToken.orElse(null)))

        then:
        4 * client.listObjects({ request ->
            request.bucketName == 'bucket' &&
                request.namespaceName == 'namespace' &&
                request.prefix == 'animals/' &&
                request.limit == 2
        }) >> { OciListObjectsRequest request -> listing.list(request) }
        0 * _

        and:
        firstPage.keys == ['animals/cat.txt', 'animals/dog.txt']
        firstPage.continuationToken == Optional.of('animals/mammals/fox.txt')
        secondPage.keys == ['animals/mammals/fox.txt', 'animals/owl.txt']
        secondPage.continuationToken == Optional.of('animals/zebra.txt')
        replayedSecondPage.keys == secondPage.keys
        replayedSecondPage.continuationToken == secondPage.continuationToken
        terminalPage.keys == ['animals/zebra.txt']
        !terminalPage.continuationToken.present
    }

    void 'it lists every object of a bucket with more objects than one page'() {
        given:
        OracleCloudStorageConfiguration configuration = Stub() {
            getBucket() >> 'bucket'
            getNamespace() >> 'namespace'
        }
        ObjectStorage client = Mock()
        OracleCloudStorageOperations operations = new OracleCloudStorageOperations(configuration, client, Stub(RegionProvider))
        List<String> names = (1..2001).collect { "object-${it.toString().padLeft(4, '0')}".toString() }
        OciObjectListing listing = new OciObjectListing(names)
        List<OciListObjectsRequest> requests = []
        (_..3) * client.listObjects(_ as OciListObjectsRequest) >> { OciListObjectsRequest request ->
            requests << request
            listing.list(request)
        }

        when:
        def allKeys = operations.listObjects()

        then:
        names - allKeys == []
        allKeys as List == names
        requests.size() == 3
        requests.every { it.prefix == null && it.limit == 1000 }
    }

    void 'it returns empty portable pages when OCI listing fails'() {
        given:
        OracleCloudStorageConfiguration configuration = Stub() {
            getBucket() >> 'bucket'
            getNamespace() >> 'namespace'
        }
        RegionProvider regionProvider = Stub()
        ObjectStorage client = Mock()
        OracleCloudStorageOperations operations = new OracleCloudStorageOperations(configuration, client, regionProvider)

        when:
        def response = operations.listObjects(new ListObjectsRequest(3, 'animals/', 'animals/cat.txt'))
        def allKeys = operations.listObjects()

        then:
        1 * client.listObjects(_ as OciListObjectsRequest) >> { throw bmcException('boom') }
        1 * client.listObjects(_ as OciListObjectsRequest) >> { throw bmcException('boom') }
        0 * _

        and:
        response.keys == []
        !response.continuationToken.present
        allKeys.isEmpty()
    }

    private static BmcException bmcException(String message) {
        return BmcException.createClientSide(message, null, null, null)
    }
}
