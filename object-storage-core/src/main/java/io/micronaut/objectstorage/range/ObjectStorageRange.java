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

import io.micronaut.objectstorage.ObjectStorageEntry;

import java.util.Optional;

/**
 * An {@link ObjectStorageEntry} whose content is only a part of the object. Everything else the entry has, such as its
 * metadata, describes the whole object.
 *
 * <p>Close {@link #getInputStream()} even if you do not read it, because it can hold a connection.</p>
 *
 * @param <O> Cloud vendor-specific response object.
 * @since 3.2.0
 */
public interface ObjectStorageRange<O> extends ObjectStorageEntry<O> {

    /**
     * @return which bytes the content has, and the size of the whole object
     */
    ContentRange getContentRange();

    /**
     * Pass this to {@link RetrieveRangeRequest} to read another part of the same content.
     *
     * @return the ETag of the object, or empty if the storage has none for it
     */
    Optional<String> getETag();
}
