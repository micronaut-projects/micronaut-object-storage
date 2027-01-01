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

import org.jspecify.annotations.Nullable;

import java.util.Objects;

/**
 * A request to read a part of an object.
 *
 * @param key the object path in the format {@code /foo/bar/file}
 * @param range the bytes to read
 * @param eTag the ETag the object must have, or {@code null} to read the current object whatever its ETag is
 * @since 3.2.0
 */
public record RetrieveRangeRequest(String key, ByteRange range, @Nullable String eTag) {

    /**
     * @param key the object path in the format {@code /foo/bar/file}
     * @param range the bytes to read
     */
    public RetrieveRangeRequest(String key, ByteRange range) {
        this(key, range, null);
    }

    /**
     * @param key the object path in the format {@code /foo/bar/file}
     * @param range the bytes to read
     * @param eTag the ETag the object must have, or {@code null} to read the current object whatever its ETag is
     */
    public RetrieveRangeRequest {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(range, "range");
    }
}
