package io.github.valossa515.tapguard.core.domain.scan

import io.github.valossa515.tapguard.core.domain.aRiskResult
import io.github.valossa515.tapguard.core.domain.risk.RiskLevel
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class ScanResultTest {
    @Test
    fun `alerts are yellow and red and a trusted app with a high score is green`() {
        val red = app("com.red", "Vermelho", 65, RiskLevel.RED)
        val yellow = app("com.yellow", "Amarelo", 45, RiskLevel.YELLOW)
        val green = app("com.green", "Verde", 10, RiskLevel.GREEN)
        val trusted = app("com.trusted", "Confiável", 65, RiskLevel.GREEN)

        val result = ScanResult(listOf(green, yellow, trusted, red))

        assertEquals(listOf(red, yellow), result.alerts)
        assertEquals(listOf(trusted, green), result.greens)
    }

    @Test
    fun `empty input gives empty lists`() {
        val result = ScanResult(emptyList())

        assertEquals(emptyList<ResultApp>(), result.alerts)
        assertEquals(emptyList<ResultApp>(), result.greens)
    }

    @Test
    fun `alerts go from the highest score to the lowest with every red before every yellow`() {
        val apps =
            listOf(
                app("com.a", "A", 30, RiskLevel.YELLOW),
                app("com.b", "B", 100, RiskLevel.RED),
                app("com.c", "C", 59, RiskLevel.YELLOW),
                app("com.d", "D", 60, RiskLevel.RED),
            )

        val result = ScanResult(apps)

        assertEquals(listOf(100, 60, 59, 30), result.alerts.map { it.risk.score })
        assertEquals(listOf("com.b", "com.d", "com.c", "com.a"), result.alerts.map { it.packageName })
    }

    @Test
    fun `alerts with the same score go by name ignoring case and accents`() {
        val apps =
            listOf(
                app("com.banco", "Banco", 45, RiskLevel.YELLOW),
                app("com.agil", "Ágil", 45, RiskLevel.YELLOW),
                app("com.agenda", "agenda", 45, RiskLevel.YELLOW),
                app("com.alto", "Alto", 45, RiskLevel.YELLOW),
            )

        // "Alto" pega o acento que fica: decomposto e não retirado, ele vem depois do "l", e "Ágil" iria
        // para depois de "Alto".
        assertEquals(listOf("agenda", "Ágil", "Alto", "Banco"), ScanResult(apps).alerts.map { it.label })
    }

    @Test
    fun `alerts with the same score and name go by package`() {
        val apps =
            listOf(
                app("com.b", "Mapa", 45, RiskLevel.YELLOW),
                app("com.a", "Mapa", 45, RiskLevel.YELLOW),
            )

        assertEquals(listOf("com.a", "com.b"), ScanResult(apps).alerts.map { it.packageName })
    }

    @Test
    fun `greens go in alphabetical order by name and then package and not by score`() {
        val apps =
            listOf(
                app("com.zoom", "Zoom", 29, RiskLevel.GREEN),
                app("com.banco", "Banco", 0, RiskLevel.GREEN),
                app("com.z", "Mapa", 10, RiskLevel.GREEN),
                app("com.agil", "Ágil", 5, RiskLevel.GREEN),
                app("com.m", "Mapa", 20, RiskLevel.GREEN),
            )

        val result = ScanResult(apps)

        val expected = listOf("com.agil", "com.banco", "com.m", "com.z", "com.zoom")
        assertEquals(expected, result.greens.map { it.packageName })
    }

    @Test
    fun `the same apps in any input order give the same order`() {
        val apps =
            listOf(
                app("com.c", "Mapa", 45, RiskLevel.YELLOW),
                app("com.a", "Mapa", 45, RiskLevel.YELLOW),
                app("com.b", "mapa", 45, RiskLevel.YELLOW),
                app("com.r", "Teste", 60, RiskLevel.RED),
                app("com.g2", "Mapa", 0, RiskLevel.GREEN),
                app("com.g1", "Mapa", 0, RiskLevel.GREEN),
                app("com.g3", "Ágil", 0, RiskLevel.GREEN),
            )
        val expected = ScanResult(apps)

        val orders = apps.indices.map { shift -> apps.drop(shift) + apps.take(shift) } + listOf(apps.reversed())

        orders.forEach { order -> assertEquals(expected, ScanResult(order)) }
        assertEquals(listOf("com.r", "com.a", "com.c", "com.b"), expected.alerts.map { it.packageName })
        assertEquals(listOf("com.g3", "com.g1", "com.g2"), expected.greens.map { it.packageName })
    }

    @Test
    fun `a repeated package is rejected with a fixed message`() {
        val apps =
            listOf(
                app("com.same", "Um", 45, RiskLevel.YELLOW),
                app("com.same", "Outro", 0, RiskLevel.GREEN),
            )

        val error = assertThrows(IllegalArgumentException::class.java) { ScanResult(apps) }

        assertEquals("Pacote repetido no resultado da varredura", error.message)
    }

    private fun app(
        packageName: String,
        label: String,
        score: Int,
        level: RiskLevel,
    ) = ResultApp(packageName = packageName, label = label, risk = aRiskResult(score = score, level = level))
}
