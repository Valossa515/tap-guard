package io.github.valossa515.tapguard.ui.components

import androidx.annotation.StringRes
import io.github.valossa515.tapguard.R
import io.github.valossa515.tapguard.core.domain.signal.Signal

/**
 * Rótulo curto de um sinal (SPEC-031), em minúsculas, para ser juntado aos outros: a T3 junta os
 * rótulos nos motivos da linha. A explicação completa de cada sinal (RF-106), na T4, é a de
 * [explanationRes]. Os sinais de declaração ou de permissão (S2, S3, S5 e S8) dizem o que o app
 * **pode** fazer; os outros descrevem um fato ou um estado do aparelho.
 */
@StringRes
fun Signal.labelRes(): Int =
    when (this) {
        Signal.UNTRUSTED_INSTALL_SOURCE -> R.string.signal_untrusted_install_source_label
        Signal.NFC_PERMISSION -> R.string.signal_nfc_permission_label
        Signal.CARD_EMULATION_SERVICE -> R.string.signal_card_emulation_service_label
        Signal.ACCESSIBILITY_SERVICE_ENABLED -> R.string.signal_accessibility_service_enabled_label
        Signal.OVERLAY_PERMISSION -> R.string.signal_overlay_permission_label
        Signal.RECENTLY_INSTALLED -> R.string.signal_recently_installed_label
        Signal.UNKNOWN_DEFAULT_PAYMENT_APP -> R.string.signal_unknown_default_payment_app_label
        Signal.SMS_PERMISSION -> R.string.signal_sms_permission_label
        Signal.BANK_LOOKALIKE -> R.string.signal_bank_lookalike_label
    }

/**
 * Explicação de um sinal na T4 (SPEC-032, RF-106), com os textos aprovados pelo usuário: duas frases
 * curtas, primeiro o que o app pode fazer (ou o fato) e depois por que isso importa num golpe. As
 * duas ficam num recurso só, para a segunda nunca aparecer sem a primeira. Nenhuma diz que o app é
 * um golpe: diz que um golpe usa aquele recurso. Mesma origem dos rótulos de [labelRes]; o `when`
 * exaustivo faz um sinal novo sem explicação não compilar.
 */
@StringRes
fun Signal.explanationRes(): Int =
    when (this) {
        Signal.UNTRUSTED_INSTALL_SOURCE -> R.string.signal_untrusted_install_source_explanation
        Signal.NFC_PERMISSION -> R.string.signal_nfc_permission_explanation
        Signal.CARD_EMULATION_SERVICE -> R.string.signal_card_emulation_service_explanation
        Signal.ACCESSIBILITY_SERVICE_ENABLED -> R.string.signal_accessibility_service_enabled_explanation
        Signal.OVERLAY_PERMISSION -> R.string.signal_overlay_permission_explanation
        Signal.RECENTLY_INSTALLED -> R.string.signal_recently_installed_explanation
        Signal.UNKNOWN_DEFAULT_PAYMENT_APP -> R.string.signal_unknown_default_payment_app_explanation
        Signal.SMS_PERMISSION -> R.string.signal_sms_permission_explanation
        Signal.BANK_LOOKALIKE -> R.string.signal_bank_lookalike_explanation
    }
