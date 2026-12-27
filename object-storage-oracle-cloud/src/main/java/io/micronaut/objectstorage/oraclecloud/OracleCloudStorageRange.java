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
package io.micronaut.objectstorage.oraclecloud;

import com.oracle.bmc.model.Range;
import com.oracle.bmc.objectstorage.responses.GetObjectResponse;
import io.micronaut.objectstorage.range.ContentRange;
import io.micronaut.objectstorage.range.ObjectStorageRange;
import org.jspecify.annotations.NonNull;

import java.util.Optional;

/**
 * An {@link ObjectStorageRange} implementation for Oracle Cloud Storage.
 *
 * @since 3.2.0
 */
public class OracleCloudStorageRange extends OracleCloudStorageEntry implements ObjectStorageRange<GetObjectResponse> {

    private final ContentRange contentRange;

    /**
     * @param key the object path
     * @param objectResponse the response to a request for a range
     */
    public OracleCloudStorageRange(@NonNull String key, @NonNull GetObjectResponse objectResponse) {
        super(key, objectResponse);
        Range range = objectResponse.getContentRange();
        this.contentRange = new ContentRange(
            range.getStartByte(),
            range.getEndByte() - range.getStartByte() + 1,
            range.getContentLength()
        );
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
