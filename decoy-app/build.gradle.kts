plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.detekt)
}

android {
    namespace = "io.github.valossa515.tapguard.decoy"
    compileSdk =
        libs.versions.compileSdk
            .get()
            .toInt()
    defaultConfig {
        applicationId = "io.github.valossa515.tapguard.decoy"
        minSdk =
            libs.versions.minSdk
                .get()
                .toInt()
        targetSdk =
            libs.versions.targetSdk
                .get()
                .toInt()
    }
    // Uma variante por combinação de sinais (especificação, seção 11). O sufixo deixa as variantes
    // instaladas juntas no mesmo aparelho (ADR-011, emenda da SPEC-020).
    flavorDimensions += "signals"
    productFlavors {
        create("nfcOnly") {
            dimension = "signals"
            applicationIdSuffix = ".nfconly"
        }
        create("hce") {
            dimension = "signals"
            applicationIdSuffix = ".hce"
        }
        create("hceDisabled") {
            dimension = "signals"
            applicationIdSuffix = ".hcedisabled"
        }
        create("full") {
            dimension = "signals"
            applicationIdSuffix = ".full"
        }
        create("lookalike") {
            dimension = "signals"
            applicationIdSuffix = ".lookalike"
        }
    }
    // O serviço de HCE (classe e meta-data) é o mesmo em todas as variantes que o declaram; cada uma
    // só declara o <service> no próprio manifesto. A pasta compartilhada entra nas fontes delas, e o
    // ajudante de teste do meta-data nas fontes de teste (ADR-024, SPEC-021).
    listOf("hce", "hceDisabled", "full").forEach { flavor ->
        sourceSets.named(flavor) {
            kotlin.directories.add("src/hceService/kotlin")
            res.directories.add("src/hceService/res")
        }
        sourceSets.named("test${flavor.replaceFirstChar(Char::titlecase)}") {
            kotlin.directories.add("src/testHceService/kotlin")
        }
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
    testImplementation(libs.junit4)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
}

ktlint {
    version.set(libs.versions.ktlint)
}

detekt {
    // A tarefa detekt (a do check) só lê src/main e src/test; as pastas das variantes (src/nfcOnly,
    // src/testNfcOnly...) passariam sem análise (ADR-024).
    source.setFrom(fileTree("src") { include("*/kotlin/**/*.kt") })
    // A configuração comum (config/detekt/detekt.yml) isenta src/testNfcOnly, src/testHce... como a
    // src/test e recusa a captura genérica com qualquer nome. O módulo não tem configuração própria.
    buildUponDefaultConfig = true
    config.setFrom(rootProject.files("config/detekt/detekt.yml"))
}

// O lint do check analisa só a variante padrão; as pastas das outras variantes ficariam de fora (ADR-024).
tasks.named("check") {
    dependsOn(
        android.productFlavors.map { flavor ->
            "lint${flavor.name.replaceFirstChar(Char::titlecase)}Debug"
        },
    )
}
