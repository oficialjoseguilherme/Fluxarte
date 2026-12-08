package br.labprog.fluxarte.sincronizacao;

import java.util.Set;

/** Porta de gravacao da sincronizacao. A implementacao real usa JDBC; os testes usam um falso. */
public interface RepositorioGuarnice {

    /** Ids do Guarnice (id_externo) que ja existem no nosso banco. */
    Set<Long> idsJaImportados();

    /**
     * Grava a obra e tudo que depende dela em uma unica transacao e devolve o id da obra criada.
     * Com simular=true a transacao e desfeita no fim, mas todas as instrucoes sao executadas.
     */
    Long importar(FilmeGuarnice filme, boolean simular);
}