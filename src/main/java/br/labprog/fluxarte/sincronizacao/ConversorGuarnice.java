package br.labprog.fluxarte.sincronizacao;

import br.labprog.fluxarte.model.enums.ClassificacaoIndicativa;
import br.labprog.fluxarte.model.enums.NomeGenero;

import java.net.URI;
import java.net.URISyntaxException;
import java.text.Normalizer;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Converte os textos que o Guarnice/Uira devolve para os tipos do nosso modelo.
 * Nao acessa banco nem rede: so recebe texto e devolve valor.
 */
public final class ConversorGuarnice {

    private static final String BASE_EMBED_EDUPLAY = "https://eduplay.rnp.br/app/video/embed/";

    // Exemplos: "07min", "1min2s", "1h20min", "45s"
    private static final Pattern PADRAO_DURACAO = Pattern.compile(
            "^\\s*(?:(\\d+)\\s*h)?\\s*(?:(\\d+)\\s*min)?\\s*(?:(\\d+)\\s*s)?\\s*$",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern PADRAO_CAMINHO_EDUPLAY = Pattern.compile(
            "^/(?:portal|app)/video/(?:embed/)?(\\d+)/?$");

    private ConversorGuarnice() {
    }

    /** Texto em branco e "N/A" viram null; o restante volta sem espacos nas pontas. */
    public static String valorOuNull(String texto) {
        if (texto == null) {
            return null;
        }
        String limpo = texto.trim();
        if (limpo.isEmpty() || limpo.equalsIgnoreCase("N/A")) {
            return null;
        }
        return limpo;
    }

    /** "07min" vira 420, "1min2s" vira 62. Vazio, zero ou formato desconhecido viram null. */
    public static Integer duracaoParaSegundos(String texto) {
        String limpo = valorOuNull(texto);
        if (limpo == null) {
            return null;
        }
        Matcher matcher = PADRAO_DURACAO.matcher(limpo);
        if (!matcher.matches()) {
            return null;
        }
        int horas = numero(matcher.group(1));
        int minutos = numero(matcher.group(2));
        int segundos = numero(matcher.group(3));
        int total = horas * 3600 + minutos * 60 + segundos;
        return total > 0 ? total : null;
    }

    /** "AL" vira LIVRE, "A10" vira DEZ, e assim por diante. Sigla desconhecida volta vazia. */
    public static Optional<ClassificacaoIndicativa> classificacao(String sigla) {
        String limpa = valorOuNull(sigla);
        if (limpa == null) {
            return Optional.empty();
        }
        return switch (limpa.toUpperCase()) {
            case "L", "AL" -> Optional.of(ClassificacaoIndicativa.LIVRE);
            case "A10" -> Optional.of(ClassificacaoIndicativa.DEZ);
            case "A12" -> Optional.of(ClassificacaoIndicativa.DOZE);
            case "A14" -> Optional.of(ClassificacaoIndicativa.QUATORZE);
            case "A16" -> Optional.of(ClassificacaoIndicativa.DEZESSEIS);
            case "A18" -> Optional.of(ClassificacaoIndicativa.DEZOITO);
            default -> Optional.empty();
        };
    }

    /** Compara o rotulo sem acento e sem diferenca de maiuscula: "Animação " casa com ANIMACAO. */
    public static Optional<NomeGenero> genero(String rotulo) {
        String limpo = valorOuNull(rotulo);
        if (limpo == null) {
            return Optional.empty();
        }
        String chave = semAcento(limpo);
        return Arrays.stream(NomeGenero.values())
                .filter(nome -> semAcento(nome.getRotulo()).equals(chave))
                .findFirst();
    }

    /**
     * Devolve o link de embed do Eduplay. Aceita o player do Guarnice (?videoId=)
     * e os links do proprio Eduplay (/portal/video/embed/ID, /app/video/ID).
     */
    public static Optional<String> embedEduplay(String link) {
        String limpo = valorOuNull(link);
        if (limpo == null) {
            return Optional.empty();
        }
        URI uri;
        try {
            uri = new URI(limpo);
        } catch (URISyntaxException e) {
            return Optional.empty();
        }
        String host = uri.getHost();
        if (host != null && host.equalsIgnoreCase("eduplay.rnp.br") && uri.getPath() != null) {
            Matcher caminho = PADRAO_CAMINHO_EDUPLAY.matcher(uri.getPath());
            if (caminho.matches()) {
                return Optional.of(BASE_EMBED_EDUPLAY + caminho.group(1));
            }
        }
        String consulta = uri.getRawQuery();
        if (consulta != null) {
            Matcher parametro = Pattern.compile("(?:^|&)videoId=(\\d+)(?:&|$)").matcher(consulta);
            if (parametro.find()) {
                return Optional.of(BASE_EMBED_EDUPLAY + parametro.group(1));
            }
        }
        return Optional.empty();
    }

    /** "amor, odio, " vira ["amor", "odio"]. */
    public static List<String> tags(String texto) {
        String limpo = valorOuNull(texto);
        if (limpo == null) {
            return List.of();
        }
        return Arrays.stream(limpo.split(","))
                .map(String::trim)
                .filter(item -> !item.isEmpty())
                .toList();
    }

    private static int numero(String texto) {
        return texto == null ? 0 : Integer.parseInt(texto);
    }

    private static String semAcento(String texto) {
        String decomposto = Normalizer.normalize(texto.trim(), Normalizer.Form.NFD);
        return decomposto.replaceAll("\\p{M}", "").toLowerCase();
    }
}