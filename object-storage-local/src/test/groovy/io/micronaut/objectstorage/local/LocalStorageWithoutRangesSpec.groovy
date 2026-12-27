package io.micronaut.objectstorage.local

import io.micronaut.objectstorage.ObjectStorageOperations
import io.micronaut.test.extensions.spock.annotation.MicronautTest
import spock.lang.Shared

import java.lang.reflect.InvocationTargetException
import java.lang.reflect.Proxy

/**
 * Runs the shared specification for a storage that only has the operations that every storage must have.
 */
@MicronautTest
class LocalStorageWithoutRangesSpec extends LocalStorageSpec {

    @Shared
    List<String> calls = []

    // Spock does not report a failure in the cleanup of a feature that is skipped
    void cleanupSpec() {
        assert calls.any { it.startsWith('delete ') }
        assert calls.every { !it.startsWith('delete ranges/') }
    }

    @Override
    ObjectStorageOperations<?, ?, ?> getObjectStorage() {
        def all = super.objectStorage
        Proxy.newProxyInstance(getClass().classLoader, [ObjectStorageOperations] as Class[], { proxy, method, args ->
            calls << "$method.name ${args?.first()}".toString()
            try {
                return method.invoke(all, args)
            } catch (InvocationTargetException e) {
                throw e.cause
            }
        }) as ObjectStorageOperations<?, ?, ?>
    }
}
