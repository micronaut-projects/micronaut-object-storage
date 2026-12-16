package io.micronaut.objectstorage.oraclecloud

import com.oracle.bmc.auth.RegionProvider
import com.oracle.bmc.model.BmcException
import com.oracle.bmc.objectstorage.ObjectStorage
import io.micronaut.objectstorage.ObjectStorageException
import spock.lang.Specification

// https://github.com/micronaut-projects/micronaut-object-storage/issues/881
class OracleCloudStorageProviderFailureSpec extends Specification {

    ObjectStorage client = Mock()
    OracleCloudStorageConfiguration configuration = Stub() {
        getBucket() >> 'bucket'
        getNamespace() >> 'namespace'
    }
    RegionProvider regionProvider = Stub()
    OracleCloudStorageOperations operations = new OracleCloudStorageOperations(configuration, client, regionProvider)

    void 'retrieve propagates OCI access denied'() {
        given:
        def denied = new BmcException(403, 'Forbidden', 'access denied', 'request-id')

        when:
        operations.retrieve('object.txt')

        then:
        1 * client.getObject(_) >> { throw denied }
        thrown(ObjectStorageException)
    }

    void 'exists propagates an OCI service outage'() {
        given:
        def unavailable = new BmcException(503, 'ServiceUnavailable', 'service unavailable', 'request-id')

        when:
        operations.exists('object.txt')

        then:
        1 * client.headObject(_) >> { throw unavailable }
        thrown(ObjectStorageException)
    }

    void 'listObjects propagates an OCI service outage'() {
        given:
        def unavailable = new BmcException(503, 'ServiceUnavailable', 'service unavailable', 'request-id')

        when:
        operations.listObjects()

        then:
        1 * client.listObjects(_) >> { throw unavailable }
        thrown(ObjectStorageException)
    }
}
