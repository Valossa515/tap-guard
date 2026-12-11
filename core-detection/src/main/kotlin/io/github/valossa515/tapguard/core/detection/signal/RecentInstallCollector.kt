package io.github.valossa515.tapguard.core.detection.signal

import io.github.valossa515.tapguard.core.domain.inventory.InstalledApp
import io.github.valossa515.tapguard.core.domain.signal.Signal
import io.github.valossa515.tapguard.core.domain.signal.SignalCollector
import java.time.Clock
import java.time.Duration

/**
 * Coletor do sinal S6 (instalado nos últimos 7 dias). Devolve [Signal.RECENTLY_INSTALLED] quando
 * [InstalledApp.firstInstallTime] não é anterior ao agora do [clock] menos 7 dias (168 horas
 * corridas, sem fuso). Quando é anterior, devolve um conjunto vazio. Nunca devolve outro sinal.
 *
 * A atualização não conta: [InstalledApp.lastUpdateTime] não é lido. O app de golpe é instalado na
 * hora e usado em seguida; o app legítimo instalado fora da loja costuma ser antigo e só atualizado
 * (SPEC-023, ADR-026).
 *
 * O limite é inclusivo: um app instalado há exatamente 7 dias conta. Um horário no futuro também
 * conta. Com o relógio do aparelho atrasado, todos os apps ganham S6 e, somado a outros sinais, ele
 * pode mudar o nível (ADR-019).
 *
 * O agora vem só do [clock], recebido no construtor.
 */
class RecentInstallCollector(
    private val clock: Clock,
) : SignalCollector {
    override suspend fun collect(app: InstalledApp): Set<Signal> =
        if (!app.firstInstallTime.isBefore(clock.instant().minus(WINDOW))) {
            DETECTED
        } else {
            emptySet()
        }

    private companion object {
        val WINDOW: Duration = Duration.ofDays(7)
        val DETECTED: Set<Signal> = setOf(Signal.RECENTLY_INSTALLED)
    }
}
