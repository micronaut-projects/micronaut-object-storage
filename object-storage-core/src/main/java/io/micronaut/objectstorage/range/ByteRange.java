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

import java.util.Optional;

/**
 * The bytes of an object to read. The range can be larger than the object: only the bytes that exist are read.
 *
 * @param offset the position of the first byte, or {@code null} to read the last {@code length} bytes
 * @param length the maximum number of bytes, or {@code null} to read to the end of the object
 * @since 3.2.0
 */
public record ByteRange(@Nullable Long offset, @Nullable Long length) {

    /**
     * @param offset the position of the first byte, or {@code null} to read the last {@code length} bytes
     * @param length the maximum number of bytes, or {@code null} to read to the end of the object
     */
    public ByteRange {
        if (offset == null && length == null) {
            throw new IllegalArgumentException("A range needs an offset or a length");
        }
        if (offset != null && offset < 0) {
            throw new IllegalArgumentException("offset must not be negative");
        }
        if (length != null && length <= 0) {
            throw new IllegalArgumentException("length must be greater than 0");
        }
        if (offset != null && length != null && length - 1 > Long.MAX_VALUE - offset) {
            throw new IllegalArgumentException("The end of the range is too large");
        }
    }

    /**
     * @param offset the position of the first byte
     * @param length the maximum number of bytes
     * @return the range of at most {@code length} bytes that starts at {@code offset}
     */
    public static ByteRange of(long offset, long length) {
        return new ByteRange(offset, length);
    }

    /**
     * @param offset the position of the first byte
     * @return the range from {@code offset} to the end of the object
     */
    public static ByteRange from(long offset) {
        return new ByteRange(offset, null);
    }

    /**
     * @param length the maximum number of bytes
     * @return the range of the last {@code length} bytes, or of all bytes if the object is smaller
     */
    public static ByteRange last(long length) {
        return new ByteRange(null, length);
    }

    /**
     * Finds the bytes that this range selects in an object of a known size.
     *
     * @param objectSize the size of the object in bytes
     * @return the selected bytes, or empty if the range selects none
     */
    public Optional<ContentRange> resolve(long objectSize) {
        long start;
        if (offset != null) {
            start = offset;
        } else {
            start = length == null ? 0 : Math.max(0, objectSize - length);
        }
        if (start >= objectSize) {
            return Optional.empty();
        }
        long available = objectSize - start;
        return Optional.of(new ContentRange(start, length == null ? available : Math.min(length, available), objectSize));
    }

    /**
     * @return the range as the value of an HTTP {@code Range} header, for example {@code bytes=0-99}
     */
    @Override
    public String toString() {
        if (offset == null) {
            return "bytes=-" + length;
        }
        return "bytes=" + offset + "-" + (length == null ? "" : offset + length - 1);
    }
}
