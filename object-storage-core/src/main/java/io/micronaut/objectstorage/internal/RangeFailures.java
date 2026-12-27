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
package io.micronaut.objectstorage.internal;

import io.micronaut.core.annotation.Internal;
import io.micronaut.objectstorage.ObjectStorageException;
import io.micronaut.objectstorage.range.ContentRange;
import io.micronaut.objectstorage.range.ObjectModifiedException;
import io.micronaut.objectstorage.range.ObjectStorageRange;
import io.micronaut.objectstorage.range.RangeNotSatisfiableException;
import io.micronaut.objectstorage.range.RetrieveRangeRequest;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

/**
 * Turns the HTTP responses to a request for a range that are not a range into exceptions.
 *
 * @since 3.2.0
 */
@Internal
public final class RangeFailures {

    private static final int PRECONDITION_FAILED = 412;
    private static final int RANGE_NOT_SATISFIABLE = 416;

    private RangeFailures() {
    }

    /**
     * @param request the range request
     * @param statusCode the HTTP status, or another number if there was no response
     * @param cause the failure reported by the client of the storage
     * @return the exception to throw
     */
    @NonNull
    public static ObjectStorageException failed(@NonNull RetrieveRangeRequest request,
                                                int statusCode,
                                                @NonNull Throwable cause) {
        return switch (statusCode) {
            case PRECONDITION_FAILED -> new ObjectModifiedException(request, cause);
            case RANGE_NOT_SATISFIABLE -> new RangeNotSatisfiableException(request, cause);
            default -> new ObjectStorageException(
                "Error when trying to retrieve the range [" + request.range() + "] of the object with key [" + request.key() + "]",
                cause
            );
        };
    }

    /**
     * Compares the range in a response with the one of the request, for storages that report it in the response.
     *
     * @param request the range request
     * @param range the result for the response
     * @param <T> the type of the result
     * @return the result
     * @throws ObjectStorageException if the content is of another range than was requested
     */
    @NonNull
    public static <T extends ObjectStorageRange<?>> T checked(@NonNull RetrieveRangeRequest request, @NonNull T range) {
        ContentRange actual = range.getContentRange();
        ContentRange expected = request.range().resolve(actual.objectSize()).orElse(null);
        if (!actual.equals(expected)) {
            throw new ObjectStorageException("The storage sent [" + actual + "] and not [" + expected + "]");
        }
        return range;
    }

    /**
     * A storage can ignore the range and send the whole object. It does so for an empty object, which has no range.
     *
     * @param request the range request
     * @param contentLength the length of the content, if known
     * @return the exception to throw
     */
    @NonNull
    public static ObjectStorageException ignored(@NonNull RetrieveRangeRequest request, @Nullable Long contentLength) {
        if (contentLength != null && contentLength == 0) {
            return new RangeNotSatisfiableException(request, null);
        }
        return new ObjectStorageException(
            "The storage ignored the range [" + request.range() + "] and sent the whole object with key [" + request.key() + "]"
        );
    }
}
