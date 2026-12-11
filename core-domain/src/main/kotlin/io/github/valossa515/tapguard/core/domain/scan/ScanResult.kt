package io.github.valossa515.tapguard.core.domain.scan

import io.github.valossa515.tapguard.core.domain.risk.RiskLevel
import io.github.valossa515.tapguard.core.domain.unmodifiableCopy
import java.text.Normalizer
import java.text.Normalizer.Form

/**
 * Os apps de uma varredura separados e ordenados como a tela de resultado os lista (RF-105).
 *
 * - [alerts]: os amarelos e os vermelhos, do maior score para o menor. Com as faixas da seção 5, todo
 *   vermelho vem antes de todo amarelo. Um app confiável é verde (regra 2) e fica fora daqui.
 * - [greens]: os verdes, em ordem alfabética.
 *
 * O nome é comparado sem caixa e sem acento ("agenda", "Ágil", "Banco"), depois como está gravado e,
 * por fim, pelo pacote. A comparação não usa o idioma do aparelho nem recurso nenhum: ordena o nome
 * que recebe. O pacote é único numa varredura, e um repetido lança [IllegalArgumentException]: assim
 * dois apps nunca comparam iguais, e a ordem é a mesma para qualquer ordem de entrada. As listas são
 * cópias que não podem ser alteradas.
 */
@ConsistentCopyVisibility
data class ScanResult private constructor(
    val alerts: List<ResultApp>,
    val greens: List<ResultApp>,
) {
    companion object {
        operator fun invoke(apps: List<ResultApp>): ScanResult {
            require(apps.distinctBy { it.packageName }.size == apps.size) { DUPLICATE_PACKAGE_MESSAGE }
            val (greens, alerts) = apps.partition { it.risk.level == RiskLevel.GREEN }
            return ScanResult(
                alerts = alerts.sortedWith(ALERT_ORDER).unmodifiableCopy(),
                greens = greens.sortedWith(NAME_ORDER).unmodifiableCopy(),
            )
        }

        private const val DUPLICATE_PACKAGE_MESSAGE = "Pacote repetido no resultado da varredura"

        private val COMBINING_MARKS = Regex("\\p{Mn}+")

        private val NAME_ORDER: Comparator<ResultApp> =
            compareBy<ResultApp>({ it.label.sortKey() }, { it.label }, { it.packageName })

        private val ALERT_ORDER: Comparator<ResultApp> =
            compareByDescending<ResultApp> { it.risk.score }.then(NAME_ORDER)

        /** O nome sem caixa (`Locale.ROOT`) e sem as marcas de acento da forma decomposta. */
        private fun String.sortKey(): String = Normalizer.normalize(lowercase(), Form.NFD).replace(COMBINING_MARKS, "")
    }
}
