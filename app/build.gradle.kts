plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.detekt)
}

android {
    namespace = "io.github.valossa515.tapguard"
    compileSdk =
        libs.versions.compileSdk
            .get()
            .toInt()
    defaultConfig {
        applicationId = "io.github.valossa515.tapguard"
        minSdk =
            libs.versions.minSdk
                .get()
                .toInt()
        targetSdk =
            libs.versions.targetSdk
                .get()
                .toInt()
        // Os testes instrumentados (src/androidTest, SPEC-022) usam o grafo real do Hilt: o runner troca a
        // aplicação pelo HiltTestApplication, que o @HiltAndroidTest exige.
        testInstrumentationRunner = "io.github.valossa515.tapguard.HiltTestRunner"
    }
    buildFeatures {
        compose = true
    }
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
    implementation(project(":core-domain"))
    implementation(project(":core-detection"))
    implementation(project(":core-nfc"))
    implementation(project(":core-data"))
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    // hiltViewModel() fora do hilt-navigation-compose, onde é @Deprecated desde a 1.3.0 (SPEC-030).
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    testImplementation(libs.junit4)
    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(testFixtures(project(":core-domain")))
    testImplementation(libs.hilt.android.testing)
    kspTest(libs.hilt.compiler)
    androidTestImplementation(libs.junit4)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.hilt.android.testing)
    androidTestImplementation(libs.kotlinx.coroutines.test)
    // Teste instrumentado da T2 com Compose (SPEC-030).
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    // O ui-test-junit4 traz o espresso-core 3.5.0, que chama InputManager.getInstance, ausente na API 37.
    androidTestImplementation(libs.androidx.test.espresso.core)
    kspAndroidTest(libs.hilt.compiler)
}

ktlint {
    version.set(libs.versions.ktlint)
}

detekt {
    // A tarefa detekt (a do check) só lê src/main e src/test; src/debug e src/release (TestBanks) e
    // src/testDebug passariam sem análise (ADR-024, SPEC-021).
    source.setFrom(fileTree("src") { include("*/kotlin/**/*.kt") })
    // A configuração comum (config/detekt/detekt.yml) isenta src/testDebug como a src/test e recusa a
    // captura genérica com qualquer nome; o detekt.yml do app vem por cima.
    buildUponDefaultConfig = true
    config.setFrom(rootProject.files("config/detekt/detekt.yml"), files("detekt.yml"))
}

// O lint do check analisa só o debug; src/release ficaria de fora (SPEC-021).
tasks.named("check") {
    dependsOn("lintRelease")
}
