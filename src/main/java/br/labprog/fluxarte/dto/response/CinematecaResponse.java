package br.labprog.fluxarte.dto.response;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public record CinematecaResponse(
        Long idExterno, String origem, String uf, Integer duracaoSegundos,
        String statusPublicacao, Boolean exibirEmCinemateca, Integer posicao, String imagemFile,
        List<String> tags, List<String> rotulos, Map<String, String> fichaTecnica,
        String linkVotacao, LocalDateTime inicioVotacao, LocalDateTime fimVotacao,
        List<Programacao> programacao, List<Video> videos
) {
    public record Programacao(Long idExterno, String tipo, String titulo, String statusPublicacao,
                             Long eventoIdExterno, String evento, Integer ano, String statusEvento,
                             Boolean competitiva, Boolean paralela, Integer posicao,
                             String descricao, String tags, LocalDateTime inicio, LocalDateTime fim,
                             Boolean dentroHorarioExibicao) {}

    public record Video(String tipo, String url) {}
}
