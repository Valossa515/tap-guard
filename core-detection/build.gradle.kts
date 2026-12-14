plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.detekt)
}

android {
    namespace = "io.github.valossa515.tapguard.core.detection"
    compileSdk =
        libs.versions.compileSdk
            .get()
            .toInt()
    defaultConfig {
        minSdk =
            libs.versions.minSdk
                .get()
                .toInt()
    }
    // O Robolectric lê o manifesto mesclado da biblioteca (LibraryManifestTest).
    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

kotlin {
    jvmToolchain(
        libs.versions.jdk
            .get()
            .toInt(),
    )
}

dependencies {
    // api: AppInventory, InstalledApp e CoroutineDispatcher aparecem na API pública do módulo.
    api(project(":core-domain"))
    api(libs.kotlinx.coroutines.core)
    testImplementation(testFixtures(project(":core-domain")))
    testImplementation(libs.junit4)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.kotlinx.coroutines.test)
}

ktlint {
    version.set(libs.versions.ktlint)
}

detekt {
    // A configuração comum: recusa a captura genérica com qualquer nome (SPEC-031). O módulo não tem
    // configuração própria.
    buildUponDefaultConfig = true
    config.setFrom(rootProject.files("config/detekt/detekt.yml"))
}
