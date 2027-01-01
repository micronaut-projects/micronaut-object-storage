package io.micronaut.objectstorage.googlecloud

import com.google.auth.oauth2.GoogleCredentials
import com.google.cloud.storage.GrpcStorageOptions
import com.google.cloud.storage.HttpStorageOptions
import com.google.cloud.storage.Storage
import com.google.cloud.storage.StorageOptions
import io.micronaut.context.ApplicationContext
import io.micronaut.context.annotation.Factory
import io.micronaut.context.annotation.Primary
import io.micronaut.context.annotation.Replaces
import io.micronaut.context.annotation.Requires
import io.micronaut.context.event.BeanCreatedEvent
import io.micronaut.context.event.BeanCreatedEventListener
import jakarta.inject.Singleton
import org.jspecify.annotations.NonNull
import spock.lang.Shared
import spock.lang.Specification

class GoogleCloudStorageFactorySpec extends Specification {

    private static final String SPEC_NAME = 'GoogleCloudStorageFactorySpec'
    private static final String CLOSE_SPEC_NAME = 'GoogleCloudStorageFactorySpecClose'

    @Shared
    static GoogleCredentials credentialsMock

    @Shared
    static StorageOptions storageOptionsMock

    void "uses gRPC storage options when gRPC transport is enabled"() {
        given:
        credentialsMock = Mock(GoogleCredentials)
        ApplicationContext context = ApplicationContext.run([
                'gcp.project-id'                                            : 'test-project',
                'gcp.credentials.enabled'                                   : false,
                (GoogleCloudStorageConfiguration.PREFIX + '.grpc-enabled')  : true,
                'spec.name'                                                 : SPEC_NAME
        ])

        when:
        StorageOptions storageOptions = context.getBean(StorageOptions)

        then:
        storageOptions instanceof GrpcStorageOptions
        storageOptions.quotaProjectId == 'custom-quota-project'

        cleanup:
        context.close()
    }

    void "uses HTTP storage options by default"() {
        given:
        credentialsMock = Mock(GoogleCredentials)
        ApplicationContext context = ApplicationContext.run([
                'gcp.project-id'          : 'test-project',
                'gcp.credentials.enabled' : false,
                'spec.name'               : SPEC_NAME
        ])

        when:
        StorageOptions storageOptions = context.getBean(StorageOptions)

        then:
        storageOptions instanceof HttpStorageOptions

        cleanup:
        context.close()
    }

    void "closes the client with the application context"() {
        given:
        Storage storage = Mock(Storage)
        storageOptionsMock = Mock(StorageOptions) {
            getService() >> storage
        }
        ApplicationContext context = ApplicationContext.run([
                'gcp.project-id'          : 'test-project',
                'gcp.credentials.enabled' : false,
                'spec.name'               : CLOSE_SPEC_NAME
        ])

        when:
        Storage bean = context.getBean(Storage)

        then:
        bean.is(storage)

        when:
        context.close()

        then:
        1 * storage.close()
    }

    @Factory
    @Requires(property = 'spec.name', value = CLOSE_SPEC_NAME)
    static class TestStorageOptionsFactory {

        @Singleton
        @Replaces(value = StorageOptions, factory = GoogleCloudStorageFactory)
        StorageOptions storageOptions() {
            storageOptionsMock
        }
    }

    @Factory
    @Requires(property = 'spec.name', value = SPEC_NAME)
    static class TestCredentialsFactory {

        @Singleton
        @Primary
        GoogleCredentials googleCredentials() {
            credentialsMock
        }
    }

    @Singleton
    @Requires(property = 'spec.name', value = SPEC_NAME)
    static class StorageOptionsBuilderCustomizer implements BeanCreatedEventListener<StorageOptions.Builder> {

        @Override
        StorageOptions.Builder onCreated(@NonNull BeanCreatedEvent<StorageOptions.Builder> event) {
            event.bean.setQuotaProjectId('custom-quota-project')
        }
    }
}
