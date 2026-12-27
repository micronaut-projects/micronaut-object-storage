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
package io.micronaut.objectstorage.googlecloud;

import com.google.cloud.ReadChannel;
import com.google.cloud.storage.Blob;
import io.micronaut.objectstorage.ObjectStorageException;
import io.micronaut.objectstorage.range.ContentRange;
import io.micronaut.objectstorage.range.ObjectStorageRange;
import org.jspecify.annotations.NonNull;

import java.io.IOException;
import java.io.InputStream;
import java.nio.channels.Channels;
import java.util.Optional;

/**
 * An {@link ObjectStorageRange} implementation for Google Cloud Storage.
 *
 * @since 3.2.0
 */
public class GoogleCloudStorageRange extends GoogleCloudStorageEntry implements ObjectStorageRange<Blob> {

    private final ContentRange contentRange;

    /**
     * @param blob the whole object
     * @param contentRange the bytes to read
     */
    public GoogleCloudStorageRange(@NonNull Blob blob, @NonNull ContentRange contentRange) {
        super(blob);
        this.contentRange = contentRange;
    }

    @Override
    @NonNull
    public InputStream getInputStream() {
        // The id of the blob has its generation, so this reads the object that the ETag and the size are from.
        ReadChannel reader = getNativeEntry().reader();
        try {
            reader.seek(contentRange.offset());
        } catch (IOException e) {
            reader.close();
            throw new ObjectStorageException("Error when trying to read an object with key [" + getKey() + "] from Google Cloud Storage", e);
        }
        return Channels.newInputStream(reader.limit(contentRange.offset() + contentRange.length()));
    }

    @Override
    @NonNull
    public ContentRange getContentRange() {
        return contentRange;
    }

    @Override
    @NonNull
    public Optional<String> getETag() {
        return Optional.ofNullable(getNativeEntry().getEtag());
    }
}
