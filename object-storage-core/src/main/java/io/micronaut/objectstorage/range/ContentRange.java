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

/**
 * The bytes of an object that were read.
 *
 * @param offset the position of the first byte
 * @param length the number of bytes
 * @param objectSize the size of the whole object in bytes
 * @since 3.2.0
 */
public record ContentRange(long offset, long length, long objectSize) {

    /**
     * @param offset the position of the first byte
     * @param length the number of bytes
     * @param objectSize the size of the whole object in bytes
     */
    public ContentRange {
        if (offset < 0) {
            throw new IllegalArgumentException("offset must not be negative");
        }
        if (length <= 0) {
            throw new IllegalArgumentException("length must be greater than 0");
        }
        if (objectSize <= offset || length > objectSize - offset) {
            throw new IllegalArgumentException("The range must end within the object");
        }
    }

    /**
     * @return the range as the value of an HTTP {@code Content-Range} header, for example {@code bytes 0-99/1000}
     */
    @Override
    public String toString() {
        return "bytes " + offset + "-" + (offset + length - 1) + "/" + objectSize;
    }
}
