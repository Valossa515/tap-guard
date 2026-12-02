package io.github.valossa515.tapguard.decoy

import android.nfc.cardemulation.HostApduService
import android.os.Bundle

/**
 * Serviço de HCE das variantes que o declaram (`hce`, `full` e `hceDisabled`, que o desliga no
 * manifesto): existe só para o inventário achá-lo (S3) e não responde a nenhum comando
 * (especificação, seção 11; ADR-024). Fica na pasta compartilhada `src/hceService`, somada às
 * fontes dessas variantes.
 *
 * [processCommandApdu] devolve `null`, que para o [HostApduService] quer dizer "sem resposta
 * agora"; como [sendResponseApdu] nunca é chamado, o leitor fica sem resposta e desiste por tempo
 * esgotado. Nenhum byte sai, nem um código de status.
 *
 * A classe não tem campos e não lê os parâmetros: não guarda nada (arquivo, preferência, banco) e
 * não registra nada em log, para que nenhum comando recebido fique no aparelho.
 */
class DecoyApduService : HostApduService() {
    override fun processCommandApdu(
        commandApdu: ByteArray,
        extras: Bundle?,
    ): ByteArray? = null

    override fun onDeactivated(reason: Int) {
        // Nada a desfazer: o serviço não guarda estado entre comandos.
    }
}
