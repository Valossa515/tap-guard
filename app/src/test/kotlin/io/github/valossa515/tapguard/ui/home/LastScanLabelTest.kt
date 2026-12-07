package io.github.valossa515.tapguard.ui.home

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

/** Fuso de São Paulo (UTC−3, sem horário de verão): os horários abaixo estão em UTC. */
class LastScanLabelTest {
    @Test
    fun `same day is today with the local time`() {
        val label = lastScanLabel(at("2026-12-07T15:32:00Z"), now = at("2026-12-07T17:00:00Z"), SAO_PAULO)

        assertEquals(LastScanLabel.Today("12:32"), label)
    }

    @Test
    fun `previous day is yesterday`() {
        val label = lastScanLabel(at("2026-12-06T12:10:00Z"), now = at("2026-12-07T17:00:00Z"), SAO_PAULO)

        assertEquals(LastScanLabel.Yesterday("09:10"), label)
    }

    @Test
    fun `two days ago is the full date`() {
        val label = lastScanLabel(at("2026-12-05T17:32:00Z"), now = at("2026-12-07T17:00:00Z"), SAO_PAULO)

        assertEquals(LastScanLabel.OnDate(date = "05/12/2026", time = "14:32"), label)
    }

    @Test
    fun `later the same day is still today`() {
        val label = lastScanLabel(at("2026-12-07T20:00:00Z"), now = at("2026-12-07T17:00:00Z"), SAO_PAULO)

        assertEquals(LastScanLabel.Today("17:00"), label)
    }

    @Test
    fun `a future day is the full date`() {
        val label = lastScanLabel(at("2026-12-08T13:00:00Z"), now = at("2026-12-07T17:00:00Z"), SAO_PAULO)

        assertEquals(LastScanLabel.OnDate(date = "08/12/2026", time = "10:00"), label)
    }

    @Test
    fun `01h30 UTC of today is still yesterday evening in Sao Paulo`() {
        val label = lastScanLabel(at("2026-12-07T01:30:00Z"), now = at("2026-12-07T12:00:00Z"), SAO_PAULO)

        assertEquals(LastScanLabel.Yesterday("22:30"), label)
    }

    @Test
    fun `scan of today in Sao Paulo is today when UTC is already the next day`() {
        val label = lastScanLabel(at("2026-12-07T15:00:00Z"), now = at("2026-12-08T01:30:00Z"), SAO_PAULO)

        assertEquals(LastScanLabel.Today("12:00"), label)
    }

    @Test
    fun `time uses 24 hours with leading zeros`() {
        assertEquals(
            LastScanLabel.Today("21:05"),
            lastScanLabel(at("2026-12-08T00:05:00Z"), now = at("2026-12-08T01:00:00Z"), SAO_PAULO),
        )
        assertEquals(
            LastScanLabel.Today("07:04"),
            lastScanLabel(at("2026-12-07T10:04:00Z"), now = at("2026-12-07T17:00:00Z"), SAO_PAULO),
        )
    }

    private fun at(instant: String): Instant = Instant.parse(instant)

    private companion object {
        val SAO_PAULO: ZoneId = ZoneId.of("America/Sao_Paulo")
    }
}
