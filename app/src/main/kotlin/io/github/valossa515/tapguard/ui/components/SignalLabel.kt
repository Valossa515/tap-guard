package io.github.valossa515.tapguard.ui.components

import androidx.annotation.StringRes
import io.github.valossa515.tapguard.R
import io.github.valossa515.tapguard.core.domain.signal.Signal

/**
 * Rótulo curto de um sinal (SPEC-031), em minúsculas, para ser juntado aos outros: a T3 junta os
 * rótulos nos motivos da linha, e a T4 (SPEC-032) os reaproveita. A frase completa de cada sinal
 * (RF-106) é da T4. Os sinais de declaração ou de permissão (S2, S3, S5 e S8) dizem o que o app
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
