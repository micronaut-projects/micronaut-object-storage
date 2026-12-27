/*
 * Copyright 2017-2026 original authors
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
package io.micronaut.objectstorage.range;

import io.micronaut.core.annotation.Blocking;
import io.micronaut.objectstorage.ObjectStorageException;
import io.micronaut.objectstorage.ObjectStorageOperations;

import java.util.Optional;

/**
 * Operations to read a part of an object without transferring all of it.
 *
 * <p>This contract is additive to {@link ObjectStorageOperations}. Providers may implement it independently.</p>
 *
 * @param <O> Cloud vendor-specific response object.
 * @since 3.2.0
 */
public interface RangedObjectStorageOperations<O> {

    /**
     * Reads a part of an object. The result has fewer bytes than requested if the object ends before the range does.
     *
     * @param request the range request
     * @return the requested part, or empty if there is no object with that key
     * @throws RangeNotSatisfiableException if the object has no byte in the range, as is always so for an empty object
     * @throws ObjectModifiedException if the object does not have the ETag of the request, or is replaced during
     *     the call
     * @throws ObjectStorageException if there was a failure reading from the storage
     */
    @Blocking
    Optional<ObjectStorageRange<O>> retrieveRange(RetrieveRangeRequest request);
}
