package io.github.valossa515.tapguard.decoy

import android.app.Activity
import android.os.Bundle

/**
 * Única tela do app isca: diz que é um app de teste do Tap Guard e qual é a variante.
 * Não lê nem guarda nada (especificação, seção 11).
 */
class DecoyActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_decoy)
    }
}
