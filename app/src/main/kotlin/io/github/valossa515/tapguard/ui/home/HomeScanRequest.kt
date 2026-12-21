package io.github.valossa515.tapguard.ui.home

/**
 * O pedido de varredura que a T4 deixa na entrada da T2 pelo "Verificar agora" (SPEC-032, ADR-028):
 * a T4 não varre. Com [pending], a T2 o atende uma vez pelo `onScanNowClick` do [HomeViewModel], com a
 * trava do toque duplo (uma varredura só), e chama [onHandled] para marcá-lo como atendido.
 */
data class HomeScanRequest(
    val pending: Boolean,
    val onHandled: () -> Unit,
) {
    companion object {
        /** Nenhum pedido: o padrão da [HomeScreen]. */
        val None = HomeScanRequest(pending = false) {}
    }
}
