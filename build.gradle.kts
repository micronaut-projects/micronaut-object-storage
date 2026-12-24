import org.sonarqube.gradle.SonarExtension

plugins {
    io.micronaut.build.internal.parent
}

if (System.getenv("SONAR_TOKEN") != null) {
    configure<SonarExtension> {
        properties {
            property("sonar.exclusions", "**/example/**")
        }
    }
}
