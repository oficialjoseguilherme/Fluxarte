package br.labprog.fluxarte.sincronizacao;

import java.util.List;

/** Resumo de uma execucao da varredura, devolvido pelo endpoint e escrito no log. */
public record ResultadoSincronizacao(
        boolean simulado,
        int idsNoGuarnice,
        int ignorados,
        int jaImportados,
        int novos,
        int importados,
        int restantes,
        List<String> falhas,
        List<String> avisos) {
}