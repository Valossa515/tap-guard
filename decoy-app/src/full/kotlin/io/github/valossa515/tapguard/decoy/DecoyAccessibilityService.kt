package io.github.valossa515.tapguard.decoy

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

/**
 * Serviço de acessibilidade da variante `full`: existe só para o inventário achá-lo e não faz nada
 * (especificação, seção 11; SPEC-021). Declarado, ele não gera S4; o S4 só aparece se alguém o
 * ligar à mão em Configurações › Acessibilidade (ADR-019).
 *
 * O XML de configuração não pede nenhum tipo de evento nem o conteúdo das janelas, então o sistema
 * não entrega nada a [onAccessibilityEvent]. Mesmo assim, os dois métodos não leem o evento, não
 * registram log, não guardam estado e não executam nenhuma ação.
 */
class DecoyAccessibilityService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Nada a fazer: a isca não pede eventos, não lê a tela e não age.
    }

    override fun onInterrupt() {
        // Nada a interromper: o serviço não tem trabalho em andamento.
    }
}
