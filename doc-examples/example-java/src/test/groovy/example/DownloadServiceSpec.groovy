package example

import io.micronaut.context.env.Environment
import io.micronaut.objectstorage.ObjectStorageOperations
import io.micronaut.objectstorage.request.UploadRequest
import io.micronaut.test.extensions.spock.annotation.MicronautTest
import io.micronaut.test.support.TestPropertyProvider
import jakarta.inject.Inject
import org.testcontainers.localstack.LocalStackContainer
import org.testcontainers.utility.DockerImageName
import spock.lang.AutoCleanup
import spock.lang.Shared
import spock.lang.Specification

import static io.micronaut.objectstorage.test.ObjectStorageTestConstants.LOCAL_STACK_DOCKER_IMAGE

@MicronautTest(environments = Environment.AMAZON_EC2)
class DownloadServiceSpec extends Specification implements TestPropertyProvider {

    private static final String KEY = 'downloads/file.txt'

    @Shared
    @AutoCleanup
    public LocalStackContainer localstack = new LocalStackContainer(DockerImageName.parse(LOCAL_STACK_DOCKER_IMAGE))
            .withServices("s3")

    @Inject
    ObjectStorageOperations<?, ?, ?> objectStorage

    @Inject
    DownloadService service

    @Override
    Map<String, String> getProperties() {
        localstack.start()
        localstack.execInContainer("awslocal", "s3api", "create-bucket", "--bucket", "profile-pictures-bucket")
        return [
                "aws.accessKeyId": localstack.getAccessKey(),
                "aws.secretKey": localstack.getSecretKey(),
                "aws.region": localstack.getRegion(),
                "aws.services.s3.endpoint-override": localstack.getEndpoint().toString()
        ]
    }

    void "it reads the end of an object"() {
        given:
        objectStorage.upload(UploadRequest.fromBytes('micronaut'.bytes, KEY))

        expect:
        service.readEnd(KEY, 4) == Optional.of('naut')
        service.readEnd('missing', 4) == Optional.empty()
    }

    void "it downloads an object in parts of #partLength bytes"() {
        given:
        objectStorage.upload(UploadRequest.fromBytes('micronaut'.bytes, KEY))
        def target = new ByteArrayOutputStream()

        expect:
        service.download(KEY, partLength, target)
        target.toString() == 'micronaut'
        !service.download('missing', partLength, target)

        where:
        partLength << [2, 3, 100]
    }
}
