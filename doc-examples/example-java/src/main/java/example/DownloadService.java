package example;

import io.micronaut.objectstorage.range.ByteRange;
import io.micronaut.objectstorage.range.RangedObjectStorageOperations;
import io.micronaut.objectstorage.range.RetrieveRangeRequest;
import jakarta.inject.Singleton;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

@Singleton
public class DownloadService {

    private final RangedObjectStorageOperations<?> objectStorage;

    public DownloadService(RangedObjectStorageOperations<?> objectStorage) {
        this.objectStorage = objectStorage;
    }

    //tag::end[]
    public Optional<String> readEnd(String key, long length) throws IOException {
        var range = objectStorage.retrieveRange(new RetrieveRangeRequest(key, ByteRange.last(length))); // <1>
        if (range.isEmpty()) {
            return Optional.empty(); // <2>
        }
        try (InputStream content = range.get().getInputStream()) { // <3>
            return Optional.of(new String(content.readAllBytes(), StandardCharsets.UTF_8));
        }
    }
    //end::end[]

    //tag::parts[]
    public boolean download(String key, long partLength, OutputStream target) throws IOException {
        long position = 0;
        long objectSize;
        String eTag = null;
        do {
            var request = new RetrieveRangeRequest(key, ByteRange.of(position, partLength), eTag); // <1>
            var range = objectStorage.retrieveRange(request).orElse(null);
            if (range == null) {
                return false;
            }
            try (InputStream content = range.getInputStream()) {
                position += content.transferTo(target);
            }
            objectSize = range.getContentRange().objectSize(); // <2>
            eTag = range.getETag().orElse(null); // <3>
        } while (position < objectSize);
        return true;
    }
    //end::parts[]
}
