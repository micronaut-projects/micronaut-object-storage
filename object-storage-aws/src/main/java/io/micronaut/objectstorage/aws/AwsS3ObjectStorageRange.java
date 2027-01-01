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
package io.micronaut.objectstorage.aws;

import io.micronaut.objectstorage.ObjectStorageException;
import io.micronaut.objectstorage.range.ContentRange;
import io.micronaut.objectstorage.range.ObjectStorageRange;
import org.jspecify.annotations.NonNull;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;

import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * An {@link ObjectStorageRange} implementation for AWS S3.
 *
 * @since 3.2.0
 */
public class AwsS3ObjectStorageRange extends AwsS3ObjectStorageEntry implements ObjectStorageRange<GetObjectResponse> {

    private static final Pattern CONTENT_RANGE = Pattern.compile("bytes (\\d{1,18})-(\\d{1,18})/(\\d{1,18})");

    private final ContentRange contentRange;

    /**
     * @param key the object path
     * @param responseInputStream the response to a request for a range
     */
    public AwsS3ObjectStorageRange(@NonNull String key,
                                   @NonNull ResponseInputStream<GetObjectResponse> responseInputStream) {
        super(key, responseInputStream);
        this.contentRange = parse(responseInputStream.response().contentRange());
    }

    @Override
    @NonNull
    public ContentRange getContentRange() {
        return contentRange;
    }

    @Override
    @NonNull
    public Optional<String> getETag() {
        return Optional.ofNullable(getNativeEntry().eTag());
    }

    private static ContentRange parse(String header) {
        Matcher matcher = CONTENT_RANGE.matcher(header);
        if (!matcher.matches()) {
            throw new ObjectStorageException("Unexpected Content-Range from Amazon S3: " + header);
        }
        long first = Long.parseLong(matcher.group(1));
        long last = Long.parseLong(matcher.group(2));
        return new ContentRange(first, last - first + 1, Long.parseLong(matcher.group(3)));
    }
}
