plugins {
    id("java-library")
    id("io.micronaut.build.internal.objectstorage-base")
    id("io.micronaut.build.internal.typescript")
}

dependencies {
    // The annotation processors of the TypeScript sources
    typescriptCompiler(mnSerde.micronaut.serde.processor)

    implementation(platform(mn.micronaut.core.bom))
    implementation(platform(mnAws.micronaut.aws.bom))
    implementation(platform(mnAzure.micronaut.azure.bom))
    implementation(platform(mnGcp.micronaut.gcp.bom))
    implementation(platform(mnOraclecloud.micronaut.oraclecloud.bom))
    implementation("io.micronaut:micronaut-context-typescript")
    implementation(mn.micronaut.runtime)
    implementation(mn.micronaut.http.server.netty)
    implementation(mn.micronaut.http.client)
    implementation(mnSerde.micronaut.serde.jackson)
    implementation(projects.micronautObjectStorageAws)
    implementation(projects.micronautObjectStorageAzure)
    implementation(projects.micronautObjectStorageGcp)
    implementation(projects.micronautObjectStorageOracleCloud)

    // The Java LocalStackTestConfigurer (@ContextConfigurer, src/test/java) is processed by javac
    testAnnotationProcessor(platform(mn.micronaut.core.bom))
    testAnnotationProcessor(mn.micronaut.inject.java)
    testImplementation(mnTest.micronaut.test.junit5)
    testImplementation(mnTestResources.testcontainers.localstack)
    testImplementation(libs.amazon.awssdk.v1) {
        because("it is required by testcontainers-localstack")
    }
    testImplementation(project(":test-suite-utils"))
    testImplementation(mnLogging.logback.classic)

    runtimeOnly(mnLogging.logback.classic)
    runtimeOnly(mn.snakeyaml)
    testRuntimeOnly(mnTest.junit.jupiter.engine)
    testRuntimeOnly(mnTest.junit.platform.launcher)
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}
