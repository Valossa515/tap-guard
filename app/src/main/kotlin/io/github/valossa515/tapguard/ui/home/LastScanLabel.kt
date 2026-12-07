package io.github.valossa515.tapguard.ui.home

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Data da última verificação na T2, com a hora (24 h) e, quando preciso, o dia já formatados. Os
 * textos ("hoje às", "ontem às", "em ... às") ficam nos recursos.
 */
sealed interface LastScanLabel {
    data class Today(
        val time: String,
    ) : LastScanLabel

    data class Yesterday(
        val time: String,
    ) : LastScanLabel

    data class OnDate(
        val date: String,
        val time: String,
    ) : LastScanLabel
}

private val TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)
private val DATE_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.ROOT)

/**
 * Compara o dia de [finishedAt] com o de [now], os dois no fuso [zone] (o do aparelho): o mesmo dia
 * é [LastScanLabel.Today], inclusive mais tarde que agora (relógio atrasado depois da varredura); o
 * dia anterior é [LastScanLabel.Yesterday]; qualquer outro, antes ou no futuro, é a data completa.
 */
fun lastScanLabel(
    finishedAt: Instant,
    now: Instant,
    zone: ZoneId,
): LastScanLabel {
    val finished = finishedAt.atZone(zone)
    val today = now.atZone(zone).toLocalDate()
    val time = TIME_FORMAT.format(finished)
    return when (finished.toLocalDate()) {
        today -> LastScanLabel.Today(time)
        today.minusDays(1) -> LastScanLabel.Yesterday(time)
        else -> LastScanLabel.OnDate(date = DATE_FORMAT.format(finished), time = time)
    }
}
