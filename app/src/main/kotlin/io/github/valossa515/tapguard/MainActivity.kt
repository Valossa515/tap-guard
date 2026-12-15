package io.github.valossa515.tapguard

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import dagger.hilt.android.AndroidEntryPoint
import io.github.valossa515.tapguard.navigation.TapGuardNavHost
import io.github.valossa515.tapguard.ui.theme.TapGuardTheme

/** Única Activity do app; `@AndroidEntryPoint` para os `hiltViewModel()` da T2 e da T3 (SPEC-030 e SPEC-031). */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Barras do sistema transparentes em todas as versões (o Android 15+ já força isso com targetSdk 36);
        // o conteúdo respeita as barras pelo safeDrawingPadding do NavHost.
        enableEdgeToEdge()
        setContent {
            TapGuardTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    TapGuardNavHost(modifier = Modifier.safeDrawingPadding())
                }
            }
        }
    }
}
