package br.labprog.fluxarte.sincronizacao;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Sobe um servidor HTTP falso na propria maquina; nao chama o Guarnice de verdade. */
class GuarniceClientTest {

    private HttpServer servidor;
    private GuarniceClient client;

    private volatile int statusLista = 200;
    private volatile String metodo;
    private volatile String consulta;
    private volatile String contentType;
    private volatile String corpoRecebido;

    @BeforeEach
    void subirServidor() throws IOException {
        servidor = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        servidor.createContext("/api/filmes/aleatorios/ids", troca -> {
            registrar(troca);
            responder(troca, statusLista, "[3149,2758,2510]");
        });
        servidor.createContext("/api/filmes/por-ids", troca -> {
            registrar(troca);
            responder(troca, 200, "[{\"id\":3149,\"titulo\":\"Trilogia do amor – Parte 1 (RS)\"}]");
        });
        servidor.start();
        client = new GuarniceClient("http://localhost:" + servidor.getAddress().getPort() + "/");
    }

    @AfterEach
    void desligarServidor() {
        servidor.stop(0);
    }

    @Test
    void listaIdsComGetEParametroCinemateca() {
        String json = client.listarIdsJson();

        assertThat(json).isEqualTo("[3149,2758,2510]");
        assertThat(metodo).isEqualTo("GET");
        assertThat(consulta).isEqualTo("cinemateca=true");
    }

    @Test
    void buscaPorIdsComPostEArrayJson() {
        String json = client.buscarPorIdsJson(List.of(3149L, 2758L));

        assertThat(metodo).isEqualTo("POST");
        assertThat(consulta).isEqualTo("cinemateca=true");
        assertThat(contentType).isEqualTo("application/json");
        assertThat(corpoRecebido).isEqualTo("[3149,2758]");
        assertThat(json).contains("Trilogia do amor – Parte 1 (RS)");
    }

    @Test
    void listaVaziaOuNulaNaoFazRequisicao() {
        assertThat(client.buscarPorIdsJson(List.of())).isEqualTo("[]");
        assertThat(client.buscarPorIdsJson(null)).isEqualTo("[]");
        assertThat(metodo).isNull();
    }

    @Test
    void respostaDeErroViraGuarniceException() {
        statusLista = 500;

        assertThatThrownBy(() -> client.listarIdsJson())
                .isInstanceOf(GuarniceException.class)
                .hasMessageContaining("500");
    }

    @Test
    void servidorForaDoArViraGuarniceException() {
        GuarniceClient semServidor = new GuarniceClient("http://localhost:1");

        assertThatThrownBy(semServidor::listarIdsJson)
                .isInstanceOf(GuarniceException.class)
                .hasMessageContaining("rede");
    }

    private void registrar(HttpExchange troca) throws IOException {
        metodo = troca.getRequestMethod();
        consulta = troca.getRequestURI().getRawQuery();
        contentType = troca.getRequestHeaders().getFirst("Content-Type");
        corpoRecebido = new String(troca.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
    }

    private void responder(HttpExchange troca, int status, String corpo) throws IOException {
        byte[] bytes = corpo.getBytes(StandardCharsets.UTF_8);
        troca.getResponseHeaders().add("Content-Type", "application/json; charset=utf-8");
        troca.sendResponseHeaders(status, bytes.length);
        troca.getResponseBody().write(bytes);
        troca.close();
    }
}