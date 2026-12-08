package br.labprog.fluxarte.sincronizacao;

/** Monta as URLs que guardamos na obra, no mesmo padrao das obras ja importadas. */
public final class UrlsGuarnice {

    public static final String MODELO_IMAGEM_PADRAO =
            "https://dados-guarnice.ufma.br/api/imagens/arquivo/{arquivo}?altura=190";

    private static final String MODELO_DETALHES = "https://uira.ufma.br/filme?idFilme=%d&cinemateca=true";

    private UrlsGuarnice() {
    }

    /** Troca {arquivo} pelo nome do arquivo. Sem arquivo, devolve null. */
    public static String imagem(String modelo, String arquivo) {
        if (arquivo == null || arquivo.isBlank()) {
            return null;
        }
        return modelo.replace("{arquivo}", arquivo.trim());
    }

    public static String detalhes(long idExterno) {
        return String.format(MODELO_DETALHES, idExterno);
    }
}