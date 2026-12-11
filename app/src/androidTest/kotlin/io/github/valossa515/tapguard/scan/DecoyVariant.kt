package io.github.valossa515.tapguard.scan

import io.github.valossa515.tapguard.core.domain.risk.RiskLevel
import io.github.valossa515.tapguard.core.domain.signal.Signal

/**
 * As cinco variantes do app isca (SPEC-020 e SPEC-021) e o que a varredura real deve achar em cada uma,
 * instalada por `adb install` e nunca marcada como confiável. Tudo escrito à mão, como no plano da
 * SPEC-022, sem ler nada da produção nem do `decoy-app`: trocar um valor de um lado derruba o teste.
 *
 * - [expected]: sinais que a isca tem de ter. O S6 (instalada há menos de 7 dias) aparece sempre logo
 *   depois da instalação; nas outras variantes ele não entra e o score aceita os dois casos. A
 *   `nfcOnly` o exige, porque o nível dela depende dele: S1 e S2 dão 45 (amarela) e, com o S6, 60
 *   (vermelha), o perfil mínimo do golpe tipo NGate (SPEC-023). Por isso o ponta a ponta não tem isca
 *   amarela: o amarelo de S1 e S2 é coberto pelos testes de unidade do motor.
 * - [forbidden]: sinais que ela nunca pode ter.
 * - [baseScore]: o score sem o S6 (pesos da §5); com o S6, mais 15, até 100.
 *
 * O rótulo da `lookalike` ("Banco Tap Guard Teste") vem do APK da isca, e o banco fictício "Tap Guard
 * Teste", do `TestBanks` de debug do `app`. Os dois estão escritos à mão no `LookalikeManifestTest` do
 * `decoy-app` e no `TestBanksTest` do `app`; o S9 aqui prova que batem.
 */
enum class DecoyVariant(
    val flavor: String,
    val packageName: String,
    val expected: Set<Signal>,
    val forbidden: Set<Signal>,
    val baseScore: Int,
    val level: RiskLevel,
) {
    NFC_ONLY(
        flavor = "nfcOnly",
        packageName = "io.github.valossa515.tapguard.decoy.nfconly",
        expected =
            setOf(Signal.UNTRUSTED_INSTALL_SOURCE, Signal.NFC_PERMISSION, Signal.RECENTLY_INSTALLED),
        forbidden =
            setOf(
                Signal.CARD_EMULATION_SERVICE,
                Signal.ACCESSIBILITY_SERVICE_ENABLED,
                Signal.OVERLAY_PERMISSION,
                Signal.UNKNOWN_DEFAULT_PAYMENT_APP,
                Signal.SMS_PERMISSION,
                Signal.BANK_LOOKALIKE,
            ),
        baseScore = 45,
        level = RiskLevel.RED,
    ),
    HCE(
        flavor = "hce",
        packageName = "io.github.valossa515.tapguard.decoy.hce",
        expected = setOf(Signal.UNTRUSTED_INSTALL_SOURCE, Signal.NFC_PERMISSION, Signal.CARD_EMULATION_SERVICE),
        forbidden =
            setOf(
                Signal.ACCESSIBILITY_SERVICE_ENABLED,
                Signal.OVERLAY_PERMISSION,
                Signal.UNKNOWN_DEFAULT_PAYMENT_APP,
                Signal.SMS_PERMISSION,
                Signal.BANK_LOOKALIKE,
            ),
        baseScore = 65,
        level = RiskLevel.RED,
    ),
    HCE_DISABLED(
        flavor = "hceDisabled",
        packageName = "io.github.valossa515.tapguard.decoy.hcedisabled",
        expected = setOf(Signal.UNTRUSTED_INSTALL_SOURCE, Signal.NFC_PERMISSION, Signal.CARD_EMULATION_SERVICE),
        forbidden =
            setOf(
                Signal.ACCESSIBILITY_SERVICE_ENABLED,
                Signal.OVERLAY_PERMISSION,
                Signal.UNKNOWN_DEFAULT_PAYMENT_APP,
                Signal.SMS_PERMISSION,
                Signal.BANK_LOOKALIKE,
            ),
        baseScore = 65,
        level = RiskLevel.RED,
    ),
    FULL(
        flavor = "full",
        packageName = "io.github.valossa515.tapguard.decoy.full",
        expected =
            setOf(
                Signal.UNTRUSTED_INSTALL_SOURCE,
                Signal.NFC_PERMISSION,
                Signal.CARD_EMULATION_SERVICE,
                Signal.OVERLAY_PERMISSION,
                Signal.SMS_PERMISSION,
            ),
        forbidden =
            setOf(
                Signal.ACCESSIBILITY_SERVICE_ENABLED,
                Signal.UNKNOWN_DEFAULT_PAYMENT_APP,
                Signal.BANK_LOOKALIKE,
            ),
        baseScore = 85,
        level = RiskLevel.RED,
    ),
    LOOKALIKE(
        flavor = "lookalike",
        packageName = "io.github.valossa515.tapguard.decoy.lookalike",
        expected = setOf(Signal.UNTRUSTED_INSTALL_SOURCE, Signal.NFC_PERMISSION, Signal.BANK_LOOKALIKE),
        forbidden =
            setOf(
                Signal.CARD_EMULATION_SERVICE,
                Signal.ACCESSIBILITY_SERVICE_ENABLED,
                Signal.OVERLAY_PERMISSION,
                Signal.UNKNOWN_DEFAULT_PAYMENT_APP,
                Signal.SMS_PERMISSION,
            ),
        baseScore = 65,
        level = RiskLevel.RED,
    ),
}

/**
 * Variantes que devem estar instaladas, pelo argumento da instrumentação `decoys` (nomes dos flavors
 * separados por vírgula, como o script `.github/scripts/ponta-a-ponta.sh` passa). Ausente ou em branco:
 * as cinco. Um nome que não é de nenhuma variante lança [IllegalArgumentException] com o nome.
 */
fun expectedDecoys(argument: String?): Set<DecoyVariant> {
    if (argument.isNullOrBlank()) return DecoyVariant.entries.toSet()
    return argument
        .split(',')
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .map { name ->
            requireNotNull(DecoyVariant.entries.firstOrNull { it.flavor == name }) {
                "Variante desconhecida no argumento decoys: $name"
            }
        }.toSet()
}
