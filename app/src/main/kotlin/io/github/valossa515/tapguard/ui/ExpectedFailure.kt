package io.github.valossa515.tapguard.ui

import android.database.SQLException
import kotlin.coroutines.cancellation.CancellationException

/**
 * Falha conhecida de uma varredura ou de uma leitura do banco, que a tela mostra como erro (SPEC-030).
 * O `HomeViewModel` (T2) e o `ScanResultViewModel` (T3) usam este mesmo predicado (SPEC-031).
 *
 * O cancelamento é testado primeiro, porque `CancellationException` estende `IllegalStateException` e
 * não pode virar erro. `SQLException` é `android.database.SQLException`, mãe da `SQLiteException` que o
 * Room lança. Qualquer outra exceção não é conhecida e sobe.
 */
internal fun Throwable.isExpectedFailure(): Boolean =
    this !is CancellationException &&
        (
            this is SecurityException ||
                this is SQLException ||
                this is IllegalStateException ||
                this is IllegalArgumentException
        )
