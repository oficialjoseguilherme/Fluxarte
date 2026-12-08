package br.labprog.fluxarte.sincronizacao;

import br.labprog.fluxarte.model.enums.ClassificacaoIndicativa;
import br.labprog.fluxarte.model.enums.NomeGenero;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Visao tipada de uma obra do Guarnice/Uira, ja convertida para o vocabulario do Fluxarte.
 * Campos opcionais ausentes ficam null (ou lista vazia). So id e titulo sao obrigatorios.
 * O registro original (Map) e mantido para ser gravado em dados_cinemateca.
 */
public record FilmeGuarnice(
        Long idExterno,
        String titulo,
        String sinopse,
        Integer anoProducao,
        String diretor,
        String estadoOrigem,
        Integer duracaoSegundos,
        ClassificacaoIndicativa classificacao,
        NomeGenero genero,
        List<String> tags,
        String embedFilme,
        String embedTrailer,
        String embedDirecao,
        String arquivoImagem,
        Integer posicao,
        String statusPublicacao,
        boolean publico,
        boolean exibirEmCinemateca,
        String linkVotacao,
        LocalDateTime inicioVotacao,
        LocalDateTime fimVotacao,
        Map<String, String> fichaTecnica,
        List<CategoriaGuarnice> categorias,
        List<SessaoGuarnice> sessoes,
        Map<String, Object> registroOriginal) {

    // Campos de equipe que vao para a ficha tecnica (a direcao fica na coluna diretor)
    private static final List<String> CAMPOS_FICHA = List.of(
            "roteiro", "fotografia", "edicao", "arte", "trilha", "som", "elenco", "produtora",
            "complementoFichaTecnica");

    /** Categoria (mostra/concurso) dentro de um evento (edicao do festival). */
    public record CategoriaGuarnice(Long id, String titulo, String statusPublicacao, String descricao,
                                    String tags, Integer posicao, boolean competitiva, boolean paralela,
                                    Long eventoId, Integer eventoAno, String eventoStatus) {
    }

    /** Sessao de exibicao (janela de datas) ligada a um evento. */
    public record SessaoGuarnice(Long id, String titulo, String statusPublicacao, LocalDateTime inicio,
                                 LocalDateTime fim, Boolean dentroHorario, Long eventoId, String eventoStatus) {
    }

    /** Converte o Map lido pelo LeitorGuarnice. Sem id ou titulo, lanca GuarniceException. */
    public static FilmeGuarnice de(Map<String, Object> registro) {
        if (registro == null) {
            throw new GuarniceException("Registro de obra vazio");
        }
        Long id = longOuNull(registro.get("id"));
        if (id == null) {
            throw new GuarniceException("Obra do Guarnice sem id");
        }
        String titulo = texto(registro, "titulo");
        if (titulo == null) {
            throw new GuarniceException("Obra " + id + " do Guarnice sem titulo");
        }
        Optional<String> embedFilme = ConversorGuarnice.embedEduplay(texto(registro, "linkVideoFilme"));
        String status = texto(registro, "statusPublicacao");
        return new FilmeGuarnice(
                id,
                titulo,
                texto(registro, "sinopse"),
                inteiroOuNull(registro.get("ano")),
                texto(registro, "direcao"),
                estado(texto(registro, "uf")),
                ConversorGuarnice.duracaoParaSegundos(texto(registro, "duracao")),
                ConversorGuarnice.classificacao(texto(registro, "classificacaoIndicativa")).orElse(null),
                ConversorGuarnice.genero(texto(registro, "genero")).orElse(null),
                ConversorGuarnice.tags(texto(registro, "tags")),
                embedFilme.orElse(null),
                ConversorGuarnice.embedEduplay(texto(registro, "linkVideoTrailer")).orElse(null),
                ConversorGuarnice.embedEduplay(texto(registro, "linkVideoDirecao")).orElse(null),
                texto(registro, "imagemFile"),
                inteiroOuNull(registro.get("posicao")),
                status,
                "PUBLICO".equalsIgnoreCase(status),
                Boolean.TRUE.equals(registro.get("exibirEmCinemateca")),
                texto(registro, "linkFormVotacao"),
                dataHora(texto(registro, "inicioVotacao")),
                dataHora(texto(registro, "fimVotacao")),
                ficha(registro),
                categorias(registro.get("categorias")),
                sessoes(registro.get("sessoes")),
                registro);
    }

    private static Map<String, String> ficha(Map<String, Object> registro) {
        Map<String, String> ficha = new LinkedHashMap<>();
        for (String campo : CAMPOS_FICHA) {
            String valor = texto(registro, campo);
            if (valor != null) {
                ficha.put(campo, valor);
            }
        }
        return ficha;
    }

    private static String texto(Map<String, Object> registro, String campo) {
        Object valor = registro.get(campo);
        return valor == null ? null : ConversorGuarnice.valorOuNull(valor.toString());
    }

    private static String estado(String uf) {
        if (uf == null || uf.length() != 2) {
            return null;
        }
        return uf.toUpperCase();
    }

    private static Long longOuNull(Object valor) {
        return valor instanceof Number numero ? Long.valueOf(numero.longValue()) : null;
    }

    private static Integer inteiroOuNull(Object valor) {
        return valor instanceof Number numero ? Integer.valueOf(numero.intValue()) : null;
    }

    private static LocalDateTime dataHora(String texto) {
        if (texto == null) {
            return null;
        }
        try {
            return LocalDateTime.parse(texto);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> mapa(Object bruto) {
        return bruto instanceof Map<?, ?> m ? (Map<String, Object>) m : Map.of();
    }

    private static String textoDe(Object valor) {
        return valor == null ? null : ConversorGuarnice.valorOuNull(valor.toString());
    }

    private static List<CategoriaGuarnice> categorias(Object bruto) {
        List<CategoriaGuarnice> resultado = new ArrayList<>();
        if (!(bruto instanceof List<?> lista)) {
            return resultado;
        }
        for (Object item : lista) {
            Map<String, Object> categoria = mapa(item);
            Map<String, Object> evento = mapa(categoria.get("evento"));
            Long eventoId = longOuNull(evento.get("id"));
            if (eventoId == null) {
                continue;
            }
            resultado.add(new CategoriaGuarnice(
                    longOuNull(categoria.get("id")),
                    textoDe(categoria.get("titulo")),
                    textoDe(categoria.get("statusPublicacao")),
                    textoDe(categoria.get("descricao")),
                    textoDe(categoria.get("tags")),
                    inteiroOuNull(categoria.get("posicao")),
                    Boolean.TRUE.equals(categoria.get("competitiva")),
                    Boolean.TRUE.equals(categoria.get("paralela")),
                    eventoId,
                    inteiroOuNull(evento.get("ano")),
                    textoDe(evento.get("statusPublicacao"))));
        }
        return resultado;
    }

    private static List<SessaoGuarnice> sessoes(Object bruto) {
        List<SessaoGuarnice> resultado = new ArrayList<>();
        if (!(bruto instanceof List<?> lista)) {
            return resultado;
        }
        for (Object item : lista) {
            Map<String, Object> sessao = mapa(item);
            Map<String, Object> evento = mapa(sessao.get("evento"));
            Long id = longOuNull(sessao.get("id"));
            Long eventoId = longOuNull(evento.get("id"));
            if (id == null || eventoId == null) {
                continue;
            }
            resultado.add(new SessaoGuarnice(
                    id,
                    textoDe(sessao.get("titulo")),
                    textoDe(sessao.get("statusPublicacao")),
                    dataHora(textoDe(sessao.get("inicio"))),
                    dataHora(textoDe(sessao.get("fim"))),
                    sessao.get("dentroHorarioExibicao") instanceof Boolean b ? b : null,
                    eventoId,
                    textoDe(evento.get("statusPublicacao"))));
        }
        return resultado;
    }
}