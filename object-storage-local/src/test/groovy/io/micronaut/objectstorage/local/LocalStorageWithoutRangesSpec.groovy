package io.micronaut.objectstorage.local

import io.micronaut.objectstorage.ObjectStorageOperations
import io.micronaut.test.extensions.spock.annotation.MicronautTest

import java.lang.reflect.InvocationTargetException
import java.lang.reflect.Proxy

/**
 * Runs the shared specification for a storage that only has the operations that every storage must have.
 */
@MicronautTest
class LocalStorageWithoutRangesSpec extends LocalStorageSpec {

    @Override
    ObjectStorageOperations<?, ?, ?> getObjectStorage() {
        def all = super.objectStorage
        Proxy.newProxyInstance(getClass().classLoader, [ObjectStorageOperations] as Class[], { proxy, method, args ->
            try {
                return method.invoke(all, args)
            } catch (InvocationTargetException e) {
                throw e.cause
            }
        }) as ObjectStorageOperations<?, ?, ?>
    }
}
