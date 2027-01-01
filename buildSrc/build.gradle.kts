plugins {
    `groovy-gradle-plugin`
}

dependencies {
    implementation(libs.gradle.micronaut)
    implementation(libs.gradle.kotlin)
    implementation(libs.gradle.kotlin.ksp)
}
