/*
 * Copyright 2017-2022 original authors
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

import com.azure.core.http.rest.Response;
import com.azure.core.http.rest.PagedResponse;
import com.azure.core.util.BinaryData;
import com.azure.core.util.Context;
import com.azure.storage.blob.BlobClient;
import com.azure.storage.blob.BlobContainerClient;
import com.azure.storage.blob.models.BlobHttpHeaders;
import com.azure.storage.blob.models.BlobItem;
import com.azure.storage.blob.models.BlobProperties;
import com.azure.storage.blob.models.BlobRange;
import com.azure.storage.blob.models.BlobRequestConditions;
import com.azure.storage.blob.models.BlobStorageException;
import com.azure.storage.blob.models.BlockBlobItem;
import com.azure.storage.blob.models.ListBlobsOptions;
import com.azure.storage.blob.options.BlobInputStreamOptions;
import com.azure.storage.blob.options.BlobParallelUploadOptions;
import com.azure.storage.blob.options.BlockBlobSimpleUploadOptions;
import com.azure.storage.blob.sas.BlobSasPermission;
import com.azure.storage.blob.sas.BlobServiceSasSignatureValues;
import com.azure.storage.blob.specialized.BlobInputStream;
import com.azure.storage.common.StorageSharedKeyCredential;
import com.azure.storage.common.sas.SasProtocol;
import io.micronaut.context.annotation.EachBean;
import io.micronaut.context.annotation.Parameter;
import io.micronaut.context.annotation.Requires;
import io.micronaut.core.util.CollectionUtils;
import io.micronaut.objectstorage.ObjectStorageException;
import io.micronaut.objectstorage.ObjectStorageOperations;
import io.micronaut.objectstorage.internal.RangeFailures;
import io.micronaut.objectstorage.range.ByteRange;
import io.micronaut.objectstorage.range.ContentRange;
import io.micronaut.objectstorage.range.ObjectStorageRange;
import io.micronaut.objectstorage.range.RangeNotSatisfiableException;
import io.micronaut.objectstorage.range.RangedObjectStorageOperations;
import io.micronaut.objectstorage.range.RetrieveRangeRequest;
import io.micronaut.objectstorage.request.CreatePresignedUploadRequest;
import io.micronaut.objectstorage.request.ListObjectsRequest;
import io.micronaut.objectstorage.request.UploadRequest;
import io.micronaut.objectstorage.response.ListObjectsResponse;
import io.micronaut.objectstorage.response.PresignedUpload;
import io.micronaut.objectstorage.response.UploadResponse;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.io.BufferedInputStream;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.HttpURLConnection;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;

import static com.azure.storage.common.implementation.Constants.HeaderConstants.ETAG_WILDCARD;
import static java.lang.Boolean.TRUE;

/**
 * Azure implementation of {@link ObjectStorageOperations}.
 *
 * @author Pavol Gressa
 * @since 1.0
 */
@EachBean(BlobContainerClient.class)
@Requires(beans = BlobContainerClient.class)
@Requires(condition = AzureBlobStorageEnabledCondition.class)
public class AzureBlobStorageOperations
    implements ObjectStorageOperations<BlobParallelUploadOptions, BlockBlobItem, Response<Void>>,
    RangedObjectStorageOperations<BlobProperties> {

    private static final int DEFAULT_LIST_PAGE_SIZE = 1_000;

    private final BlobContainerClient blobContainerClient;
    @Nullable
    private final StorageSharedKeyCredential sharedKeyCredential;

    public AzureBlobStorageOperations(@Parameter BlobContainerClient blobContainerClient,
                                      @Nullable StorageSharedKeyCredential sharedKeyCredential) {
        this.blobContainerClient = blobContainerClient;
        this.sharedKeyCredential = sharedKeyCredential;
    }

    @Override
    @NonNull
    public UploadResponse<BlockBlobItem> upload(@NonNull UploadRequest request) {
        BlobParallelUploadOptions options = getUploadOptions(request);
        return doUpload(request, options);
    }

    @Override
    @NonNull
    public UploadResponse<BlockBlobItem> upload(@NonNull UploadRequest request,
                                          @NonNull Consumer<BlobParallelUploadOptions> requestConsumer) {
        BlobParallelUploadOptions options = getUploadOptions(request);
        requestConsumer.accept(options);
        return doUpload(request, options);
    }

    @Override
    @NonNull
    @SuppressWarnings("unchecked")
    public Optional<AzureBlobStorageEntry> retrieve(@NonNull String key) {
        final BlobClient blobClient = blobContainerClient.getBlobClient(key);
        AzureBlobStorageEntry storageEntry = null;
        if (TRUE.equals(blobClient.exists())) {
            try {
                BinaryData data = blobClient.getBlockBlobClient().downloadContent();
                BlobProperties blobProperties = blobClient.getProperties();
                storageEntry = new AzureBlobStorageEntry(key, data, blobProperties);
            } catch (UncheckedIOException e) {
                throw new ObjectStorageException("Error when trying to retrieve a file from Azure Blob Storage", e);
            }
        }
        return Optional.ofNullable(storageEntry);

    }

    /**
     * {@inheritDoc}
     *
     * <p>Content of more than 4 MiB is read with a request for every 4 MiB. The last bytes of an object take one request
     * more, because Azure Blob Storage has no such range and the size of the object is needed to find them.</p>
     *
     * @since 3.2.0
     */
    @Override
    @NonNull
    public Optional<ObjectStorageRange<BlobProperties>> retrieveRange(@NonNull RetrieveRangeRequest request) {
        BlobClient blobClient = blobContainerClient.getBlobClient(request.key());
        BlobRequestConditions conditions = new BlobRequestConditions().setIfMatch(request.eTag());
        BlobInputStream inputStream;
        try {
            inputStream = blobClient.openInputStream(new BlobInputStreamOptions()
                .setRange(toBlobRange(request, blobClient, conditions))
                .setRequestConditions(conditions));
        } catch (ObjectStorageException e) {
            throw e;
        } catch (BlobStorageException e) {
            if (e.getStatusCode() == HttpURLConnection.HTTP_NOT_FOUND) {
                return Optional.empty();
            }
            throw RangeFailures.failed(request, e.getStatusCode(), e);
        } catch (RuntimeException e) {
            // The client has no type of its own for a failed connection: it throws what Reactor wraps the cause in.
            throw RangeFailures.failed(request, 0, e);
        }
        // The client has no error for an empty object, only an empty stream.
        Optional<ContentRange> contentRange = request.range().resolve(inputStream.getProperties().getBlobSize());
        if (contentRange.isEmpty()) {
            inputStream.close();
            throw new RangeNotSatisfiableException(request, null);
        }
        return Optional.of(new AzureBlobStorageRange(request.key(), inputStream, contentRange.get()));
    }

    private static BlobRange toBlobRange(RetrieveRangeRequest request,
                                         BlobClient blobClient,
                                         BlobRequestConditions conditions) {
        ByteRange range = request.range();
        if (range.offset() != null) {
            return range.length() == null ? new BlobRange(range.offset()) : new BlobRange(range.offset(), range.length());
        }
        BlobProperties properties = blobClient.getPropertiesWithResponse(conditions, null, Context.NONE).getValue();
        ContentRange contentRange = range.resolve(properties.getBlobSize())
            .orElseThrow(() -> new RangeNotSatisfiableException(request, null));
        // The object can be replaced before its content is read.
        conditions.setIfMatch(properties.getETag());
        return new BlobRange(contentRange.offset(), contentRange.length());
    }

    @Override
    @NonNull
    public Response<Void> delete(@NonNull String key) {
        final BlobClient blobClient = blobContainerClient.getBlobClient(key);
        return blobClient.getBlockBlobClient().deleteWithResponse(null, null, null, Context.NONE);
    }

    @Override
    public boolean exists(@NonNull String key) {
        final BlobClient blobClient = blobContainerClient.getBlobClient(key);
        return blobClient.exists();
    }

    @NonNull
    @Override
    public Set<String> listObjects() {
        Set<String> keys = new LinkedHashSet<>();
        String continuationToken = null;
        do {
            ListObjectsResponse response = listObjects(new ListObjectsRequest(DEFAULT_LIST_PAGE_SIZE, null, continuationToken));
            keys.addAll(response.getKeys());
            continuationToken = response.getContinuationToken().orElse(null);
        } while (continuationToken != null);
        return keys;
    }

    @Override
    @NonNull
    public ListObjectsResponse listObjects(@NonNull ListObjectsRequest request) {
        Iterator<PagedResponse<BlobItem>> pages = listNativeBlobs(
            request.getPrefix().orElse(null),
            request.getContinuationToken().orElse(null),
            request.getPageSize()
        ).iterator();
        if (!pages.hasNext()) {
            return new ListObjectsResponse(Collections.emptyList());
        }
        PagedResponse<BlobItem> page = pages.next();
        List<String> keys = new ArrayList<>();
        for (BlobItem blobItem : page.getElements()) {
            keys.add(blobItem.getName());
        }
        return new ListObjectsResponse(keys, page.getContinuationToken());
    }

    /**
     * Returns Azure-native paged blob responses for the requested prefix, continuation token, and page size.
     * Subclasses may override this method only to customize page retrieval while preserving the Azure token and
     * service-order semantics expected by {@link #listObjects(io.micronaut.objectstorage.request.ListObjectsRequest)}.
     *
     * @param prefix The raw key prefix filter, or {@code null} when no prefix filtering is requested
     * @param continuationToken The opaque Azure continuation token, or {@code null} for the first page
     * @param pageSize The requested maximum page size
     * @return The Azure-native paged responses backing the current listing request
     * @since 3.0.0
     */
    @NonNull
    protected Iterable<PagedResponse<BlobItem>> listNativeBlobs(String prefix, String continuationToken, int pageSize) {
        ListBlobsOptions options = new ListBlobsOptions().setPrefix(prefix);
        return blobContainerClient.listBlobs(options, null).iterableByPage(continuationToken, pageSize);
    }

    @Override
    public void copy(@NonNull String sourceKey, @NonNull String destinationKey) {
        final BlobClient sourceBlobClient = blobContainerClient.getBlobClient(sourceKey);
        final BlobClient destinationBlobClient = blobContainerClient.getBlobClient(destinationKey);

        destinationBlobClient.copyFromUrl(sourceBlobClient.getBlobUrl());
    }

    @Override
    @NonNull
    public Optional<PresignedUpload> createPresignedUpload(@NonNull CreatePresignedUploadRequest request) {
        if (sharedKeyCredential == null) {
            return Optional.empty();
        }
        BlobClient blobClient = blobContainerClient.getBlobClient(request.getKey());
        try {
            Instant expiration = Instant.now().plus(request.getExpiresIn());
            BlobServiceSasSignatureValues signatureValues = new BlobServiceSasSignatureValues(
                OffsetDateTime.ofInstant(expiration, ZoneOffset.UTC),
                new BlobSasPermission()
                    .setCreatePermission(true)
                    .setWritePermission(true)
            ).setProtocol(SasProtocol.HTTPS_ONLY);
            String sas = blobClient.generateSas(signatureValues);
            return Optional.of(new PresignedUpload(
                java.net.URI.create(blobClient.getBlobUrl() + separator(blobClient.getBlobUrl()) + sas),
                "PUT",
                toPortableHeaders(request),
                expiration
            ));
        } catch (RuntimeException e) {
            String msg = String.format(
                "Error when trying to create a pre-signed upload request with key [%s] in Azure Blob Storage",
                request.getKey()
            );
            throw new ObjectStorageException(msg, e);
        }
    }

    /**
     * @param request the upload request
     * @return An Azure's {@link BlobParallelUploadOptions} from a Micronaut's {@link UploadRequest}.
     */
    @NonNull
    protected BlobParallelUploadOptions getUploadOptions(@NonNull UploadRequest request) {
        BlobParallelUploadOptions options = new BlobParallelUploadOptions(request.getInputStream())
            .setRequestConditions(new BlobRequestConditions().setIfNoneMatch(ETAG_WILDCARD));
        if (CollectionUtils.isNotEmpty(request.getMetadata())) {
            options.setMetadata(request.getMetadata());
        }
        if (request.getContentType().isPresent()) {
            BlobHttpHeaders headers = new BlobHttpHeaders().setContentType(request.getContentType().get());
            options.setHeaders(headers);
        }
        return options;
    }

    private UploadResponse<BlockBlobItem> doUpload(@NonNull UploadRequest request,
                                             @NonNull BlobParallelUploadOptions options) {
        final BlobClient client = blobContainerClient.getBlobClient(request.getKey());
        BlockBlobItem item;
        if (request.getContentSize().isPresent()) {
            long length = request.getContentSize().get();
            InputStream inputStream = Optional.ofNullable(options.getDataStream()).orElse(request.getInputStream());
            BlockBlobSimpleUploadOptions simpleUploadOptions = toBlockBlobSimpleUploadOptions(options, inputStream, length);
            item = client
                .getBlockBlobClient()
                .uploadWithResponse(simpleUploadOptions, null, Context.NONE)
                .getValue();
        } else {
            client.deleteIfExists();
            item = client.uploadWithResponse(options, null, Context.NONE).getValue();
        }

        //TODO: make timeout configurable
        return UploadResponse.of(request.getKey(), item.getETag(), item);
    }

    private BlockBlobSimpleUploadOptions toBlockBlobSimpleUploadOptions(@NonNull BlobParallelUploadOptions options, @NonNull InputStream inputStream, @NonNull long length) {
        BlockBlobSimpleUploadOptions simpleUploadOptions =
            new BlockBlobSimpleUploadOptions(new BufferedInputStream(inputStream), length);
        simpleUploadOptions.setMetadata(options.getMetadata());
        simpleUploadOptions.setHeaders(options.getHeaders());
        simpleUploadOptions.setTags(options.getTags());
        simpleUploadOptions.setTier(options.getTier());
        BlobRequestConditions requestConditions = toSimpleUploadRequestConditions(options.getRequestConditions());
        if (requestConditions != null) {
            simpleUploadOptions.setRequestConditions(requestConditions);
        }
        simpleUploadOptions.setImmutabilityPolicy(options.getImmutabilityPolicy());
        simpleUploadOptions.setLegalHold(options.isLegalHold());
        return simpleUploadOptions;
    }

    private BlobRequestConditions toSimpleUploadRequestConditions(BlobRequestConditions requestConditions) {
        if (requestConditions == null) {
            return null;
        }
        BlobRequestConditions simpleRequestConditions = new BlobRequestConditions()
            .setIfMatch(requestConditions.getIfMatch())
            .setIfNoneMatch(requestConditions.getIfNoneMatch())
            .setIfModifiedSince(requestConditions.getIfModifiedSince())
            .setIfUnmodifiedSince(requestConditions.getIfUnmodifiedSince())
            .setLeaseId(requestConditions.getLeaseId())
            .setTagsConditions(requestConditions.getTagsConditions());
        if (ETAG_WILDCARD.equals(simpleRequestConditions.getIfNoneMatch())) {
            simpleRequestConditions.setIfNoneMatch(null);
            if (!hasExplicitSimpleUploadRequestConditions(simpleRequestConditions)) {
                return null;
            }
        }
        return simpleRequestConditions;
    }

    private boolean hasExplicitSimpleUploadRequestConditions(BlobRequestConditions requestConditions) {
        return requestConditions.getIfMatch() != null
            || requestConditions.getIfModifiedSince() != null
            || requestConditions.getIfUnmodifiedSince() != null
            || requestConditions.getLeaseId() != null
            || requestConditions.getTagsConditions() != null;
    }

    @NonNull
    private Map<String, List<String>> toPortableHeaders(@NonNull CreatePresignedUploadRequest request) {
        Map<String, List<String>> headers = new LinkedHashMap<>();
        headers.put("x-ms-blob-type", List.of("BlockBlob"));
        request.getContentType().ifPresent(contentType -> headers.put("x-ms-blob-content-type", List.of(contentType)));
        request.getContentLength().ifPresent(length -> headers.put("Content-Length", List.of(Long.toString(length))));
        request.getMetadata().forEach((key, value) -> headers.put("x-ms-meta-" + key, List.of(value)));
        return headers;
    }

    @NonNull
    private String separator(@NonNull String url) {
        return url.contains("?") ? "&" : "?";
    }

}
