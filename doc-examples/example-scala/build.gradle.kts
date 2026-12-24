plugins {
    scala
    id("io.micronaut.build.internal.objectstorage-example")
}

val scalaVersion = libs.versions.scala.get()

dependencies {
    // The compiler plugin does the work of the annotation processor. It is published once per full Scala version.
    scalaCompilerPlugins("io.micronaut.scala:micronaut-inject-scala_$scalaVersion:${libs.versions.micronaut.scala.get()}")
    // The compiler plugin loads processors from the compile classpath, not from an annotation processor path
    compileOnly(mn.micronaut.http.validation)
    compileOnly("io.micronaut.serde:micronaut-serde-processor") {
        // Its own dependencies have to be on the compile classpath too
        attributes {
            attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_RUNTIME))
        }
    }

    implementation(libs.scala3.library)
    implementation(projects.micronautObjectStorageOracleCloud)
    implementation("io.micronaut.serde:micronaut-serde-jackson")

    // Reads and writes Scala types such as Option and List
    runtimeOnly(libs.micronaut.runtime.scala)

    // Lets most of the examples run without a cloud provider
    testImplementation(projects.micronautObjectStorageLocal)
    testImplementation(mnTest.micronaut.test.junit5)
    testRuntimeOnly(mnTest.junit.jupiter.engine)
}

// Gradle derives the compiler from the scala3-library on the classpath, and the compiler plugin only works with the
// Scala version it was built for, so no dependency may change that version. The zinc configuration holds the
// incremental compiler of Gradle, which needs Scala 2.13.
configurations.configureEach {
    if (name != "zinc") {
        resolutionStrategy.eachDependency {
            if (requested.group == "org.scala-lang") {
                useVersion(scalaVersion)
                because("the Micronaut compiler plugin only works with the Scala version it was built for")
            }
        }
    }
}

tasks.withType<ScalaCompile>().configureEach {
    // Without this Gradle asks for Java 8 bytecode, which Scala 3.9 rejects
    scalaCompileOptions.additionalParameters.add("-release:25")
    // The annotation processing API is not among the root modules of every JDK
    scalaCompileOptions.forkOptions.jvmArgs = listOf("--add-modules=java.compiler")
}
