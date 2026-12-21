package io.github.valossa515.tapguard.ui.appdetail

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * O [ScreenResumedEffect] com um ciclo de vida do teste, movido à mão: o diálogo "Desinstalar?" do
 * sistema é transparente, e com ele a T4 só pausa e retoma, sem parar (emenda 1.1).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppDetailResumeEffectTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val owner = TestLifecycleOwner()
    private var checks = 0

    @Test
    fun `first resume runs the check once`() {
        owner.registry.currentState = Lifecycle.State.CREATED
        show()
        assertEquals(0, checks)

        owner.registry.currentState = Lifecycle.State.RESUMED
        compose.waitForIdle()

        assertEquals(1, checks)
    }

    @Test
    fun `pause and resume without stop runs the check again`() {
        owner.registry.currentState = Lifecycle.State.RESUMED
        show()
        assertEquals(1, checks)

        owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        compose.waitForIdle()
        assertEquals(Lifecycle.State.STARTED, owner.registry.currentState)
        owner.registry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        compose.waitForIdle()

        assertEquals(2, checks)
    }

    private fun show() {
        Robolectric
            .buildActivity(ComponentActivity::class.java)
            .setup()
            .get()
            .setContent {
                CompositionLocalProvider(LocalLifecycleOwner provides owner) {
                    ScreenResumedEffect { checks++ }
                }
            }
        compose.waitForIdle()
    }

    private class TestLifecycleOwner : LifecycleOwner {
        val registry = LifecycleRegistry(this)

        override val lifecycle: Lifecycle get() = registry
    }
}
