package br.labprog.fluxarte.sincronizacao;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Faz as chamadas HTTP ao Guarnice/Uira e devolve o JSON como texto.
 * A leitura do JSON fica em outra classe, para este cliente nao depender de biblioteca de JSON.
 */
@Component
public class GuarniceClient {

    private static final Duration TEMPO_CONEXAO = Duration.ofSeconds(10);
    private static final Duration TEMPO_RESPOSTA = Duration.ofSeconds(60);

    private final HttpClient http;
    private final String baseUrl;

    public GuarniceClient(
            @Value("${fluxarte.guarnice.base-url:https://dados-guarnice.ufma.br}") String baseUrl) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.http = HttpClient.newBuilder()
                .connectTimeout(TEMPO_CONEXAO)
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    /** GET que devolve a lista com todos os ids do Uira, por exemplo "[2389,2086,3337]". */
    public String listarIdsJson() {
        HttpRequest requisicao = HttpRequest.newBuilder(
                        URI.create(baseUrl + "/api/filmes/aleatorios/ids?cinemateca=true"))
                .timeout(TEMPO_RESPOSTA)
                .header("Accept", "application/json")
                .GET()
                .build();
        return enviar(requisicao);
    }

    /** POST com um array de ids; devolve o JSON com os dados completos de cada obra. */
    public String buscarPorIdsJson(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return "[]";
        }
        String corpo = ids.stream().map(String::valueOf).collect(Collectors.joining(",", "[", "]"));
        HttpRequest requisicao = HttpRequest.newBuilder(
                        URI.create(baseUrl + "/api/filmes/por-ids?cinemateca=true"))
                .timeout(TEMPO_RESPOSTA)
                .header("Accept", "application/json")
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(corpo, StandardCharsets.UTF_8))
                .build();
        return enviar(requisicao);
    }

    private String enviar(HttpRequest requisicao) {
        try {
            HttpResponse<String> resposta = http.send(
                    requisicao, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            int status = resposta.statusCode();
            if (status < 200 || status >= 300) {
                throw new GuarniceException("Guarnice respondeu com status " + status
                        + " em " + requisicao.method() + " " + requisicao.uri().getPath());
            }
            return resposta.body();
        } catch (IOException e) {
            String detalhe = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
            throw new GuarniceException("Falha de rede ao chamar o Guarnice: " + detalhe, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new GuarniceException("Chamada ao Guarnice interrompida", e);
        }
    }
}