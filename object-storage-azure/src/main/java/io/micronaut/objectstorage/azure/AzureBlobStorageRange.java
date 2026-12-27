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
package io.micronaut.objectstorage.azure;

import com.azure.storage.blob.models.BlobProperties;
import com.azure.storage.blob.specialized.BlobInputStream;
import io.micronaut.objectstorage.range.ContentRange;
import io.micronaut.objectstorage.range.ObjectStorageRange;
import org.jspecify.annotations.NonNull;

import java.io.InputStream;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;

/**
 * An {@link ObjectStorageRange} implementation for Azure Blob Storage.
 *
 * @since 3.2.0
 */
public class AzureBlobStorageRange implements ObjectStorageRange<BlobProperties> {

    private final String key;
    private final BlobInputStream inputStream;
    private final ContentRange contentRange;

    /**
     * @param key the object path
     * @param inputStream the content of the range
     * @param contentRange the bytes in the content
     */
    public AzureBlobStorageRange(@NonNull String key,
                                 @NonNull BlobInputStream inputStream,
                                 @NonNull ContentRange contentRange) {
        this.key = key;
        this.inputStream = inputStream;
        this.contentRange = contentRange;
    }

    @Override
    @NonNull
    public String getKey() {
        return key;
    }

    @Override
    @NonNull
    public InputStream getInputStream() {
        return inputStream;
    }

    @Override
    @NonNull
    public BlobProperties getNativeEntry() {
        return inputStream.getProperties();
    }

    @Override
    @NonNull
    public Map<String, String> getMetadata() {
        Map<String, String> metadata = getNativeEntry().getMetadata();
        return metadata == null ? Collections.emptyMap() : Collections.unmodifiableMap(metadata);
    }

    @Override
    @NonNull
    public Optional<String> getContentType() {
        return Optional.ofNullable(getNativeEntry().getContentType());
    }

    @Override
    @NonNull
    public ContentRange getContentRange() {
        return contentRange;
    }

    @Override
    @NonNull
    public Optional<String> getETag() {
        return Optional.ofNullable(getNativeEntry().getETag());
    }
}
