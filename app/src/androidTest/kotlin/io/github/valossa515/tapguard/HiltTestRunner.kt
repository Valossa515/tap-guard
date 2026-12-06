package io.github.valossa515.tapguard

import android.app.Application
import android.content.Context
import androidx.test.runner.AndroidJUnitRunner
import dagger.hilt.android.testing.HiltTestApplication

/**
 * Runner dos testes instrumentados (SPEC-022), ligado em `testInstrumentationRunner` no
 * `app/build.gradle.kts`. Sobe o processo com o [HiltTestApplication] no lugar do
 * `TapGuardApplication`: o `@HiltAndroidTest` só monta o grafo nessa aplicação.
 */
class HiltTestRunner : AndroidJUnitRunner() {
    override fun newApplication(
        cl: ClassLoader?,
        className: String?,
        context: Context?,
    ): Application = super.newApplication(cl, HiltTestApplication::class.java.name, context)
}
