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
package io.micronaut.objectstorage.local;

import io.micronaut.objectstorage.range.ContentRange;
import io.micronaut.objectstorage.range.ObjectStorageRange;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * An {@link ObjectStorageRange} implementation for local storage.
 *
 * @since 3.2.0
 */
public class LocalStorageRange extends LocalStorageEntry implements ObjectStorageRange<Path> {

    private final InputStream inputStream;
    private final ContentRange contentRange;
    @Nullable
    private final String eTag;
    @Nullable
    private final String contentType;

    /**
     * @param key the object path
     * @param file the file with the whole object
     * @param metadata the metadata of the object
     * @param inputStream the content of the file from the start of the range
     * @param contentRange the bytes to read
     * @param eTag the ETag of the object, if there is one
     * @param contentType the content type that the object was uploaded with, if there is one
     */
    LocalStorageRange(@NonNull String key,
                      @NonNull Path file,
                      @NonNull Map<String, String> metadata,
                      @NonNull InputStream inputStream,
                      @NonNull ContentRange contentRange,
                      @Nullable String eTag,
                      @Nullable String contentType) {
        super(key, file, metadata);
        this.inputStream = new LimitedInputStream(inputStream, contentRange.length());
        this.contentRange = contentRange;
        this.eTag = eTag;
        this.contentType = contentType;
    }

    @Override
    public InputStream getInputStream() {
        return inputStream;
    }

    @Override
    public Optional<String> getContentType() {
        return contentType == null ? super.getContentType() : Optional.of(contentType);
    }

    @Override
    @NonNull
    public ContentRange getContentRange() {
        return contentRange;
    }

    @Override
    @NonNull
    public Optional<String> getETag() {
        return Optional.ofNullable(eTag);
    }

    /**
     * Ends after a number of bytes, although the file goes on.
     */
    private static final class LimitedInputStream extends FilterInputStream {

        private long remaining;

        LimitedInputStream(InputStream in, long limit) {
            super(in);
            this.remaining = limit;
        }

        @Override
        public int read() throws IOException {
            if (remaining == 0) {
                return -1;
            }
            int read = super.read();
            if (read != -1) {
                remaining--;
            }
            return read;
        }

        @Override
        public int read(byte[] bytes, int offset, int length) throws IOException {
            // The length that is passed on can be smaller, so an invalid one would not be noticed there
            Objects.checkFromIndexSize(offset, length, bytes.length);
            if (remaining == 0 && length > 0) {
                return -1;
            }
            int read = super.read(bytes, offset, (int) Math.min(length, remaining));
            if (read > 0) {
                remaining -= read;
            }
            return read;
        }

        @Override
        public long skip(long count) throws IOException {
            if (count <= 0) {
                // A file channel would go back, to before the range
                return 0;
            }
            long skipped = super.skip(Math.min(count, remaining));
            remaining -= skipped;
            return skipped;
        }

        @Override
        public int available() throws IOException {
            return (int) Math.min(super.available(), remaining);
        }

        @Override
        public boolean markSupported() {
            return false;
        }
    }
}
