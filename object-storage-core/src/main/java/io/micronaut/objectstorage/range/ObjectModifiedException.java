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

import io.micronaut.objectstorage.ObjectStorageException;
import org.jspecify.annotations.Nullable;

/**
 * Thrown when an object does not have the ETag of the request, or is replaced while the storage looks for the range.
 *
 * @since 3.2.0
 */
public class ObjectModifiedException extends ObjectStorageException {

    /**
     * @param request the range request
     * @param cause the failure reported by the storage, if any
     */
    public ObjectModifiedException(RetrieveRangeRequest request, @Nullable Throwable cause) {
        super(message(request), cause);
    }

    private static String message(RetrieveRangeRequest request) {
        String object = "The object with key [" + request.key() + "] ";
        return object + (request.eTag() == null ? "was replaced during the request" : "does not have the ETag [" + request.eTag() + "]");
    }
}
