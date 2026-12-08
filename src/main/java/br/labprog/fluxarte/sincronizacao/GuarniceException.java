package br.labprog.fluxarte.sincronizacao;

/** Falha ao conversar com o Guarnice/Uira (rede, tempo esgotado ou resposta de erro). */
public class GuarniceException extends RuntimeException {

    public GuarniceException(String mensagem) {
        super(mensagem);
    }

    public GuarniceException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}