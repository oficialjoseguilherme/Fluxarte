package br.labprog.fluxarte.sincronizacao;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Endpoint chamado pelo agendador diario (GitHub Actions). Nao usa o login de usuario:
 * quem chama envia o cabecalho X-Sincronizacao-Token, comparado com SINCRONIZACAO_TOKEN.
 * Sem token configurado no servidor, o endpoint fica desligado.
 *
 * Os erros sao devolvidos como ResponseEntity (e nao como excecao) porque o
 * ExceptionGlobalHandler do projeto transforma qualquer Exception em 500.
 */
@RestController
@RequestMapping("/api/sincronizacao")
public class SincronizacaoController {

    private final SincronizadorGuarnice sincronizador;
    private final String tokenEsperado;

    public SincronizacaoController(SincronizadorGuarnice sincronizador,
                                   @Value("${fluxarte.sincronizacao.token:}") String tokenEsperado) {
        this.sincronizador = sincronizador;
        this.tokenEsperado = tokenEsperado == null ? "" : tokenEsperado;
    }

    @PostMapping("/guarnice")
    public ResponseEntity<Object> guarnice(
            @RequestHeader(value = "X-Sincronizacao-Token", required = false) String token,
            @RequestParam(defaultValue = "false") boolean simular,
            @RequestParam(required = false) Set<Long> ids) {
        if (tokenEsperado.isBlank()) {
            return erro(HttpStatus.FORBIDDEN, "Sincronizacao desativada neste servidor");
        }
        if (!tokenConfere(token)) {
            return erro(HttpStatus.FORBIDDEN, "Token invalido");
        }

        Set<Long> forcados = ids == null ? Set.of() : new LinkedHashSet<>(ids);
        if (!forcados.isEmpty() && !simular) {
            return erro(HttpStatus.BAD_REQUEST, "O parametro ids so pode ser usado com simular=true");
        }
        if (sincronizador.emExecucao()) {
            return erro(HttpStatus.CONFLICT, "Ja existe uma varredura em andamento");
        }
        try {
            return ResponseEntity.ok(sincronizador.sincronizar(simular, forcados));
        } catch (GuarniceException e) {
            return erro(HttpStatus.BAD_GATEWAY, e.getMessage());
        } catch (IllegalStateException e) {
            return erro(HttpStatus.CONFLICT, e.getMessage());
        }
    }

    private boolean tokenConfere(String token) {
        byte[] esperado = tokenEsperado.getBytes(StandardCharsets.UTF_8);
        byte[] recebido = (token == null ? "" : token).getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(esperado, recebido);
    }

    private static ResponseEntity<Object> erro(HttpStatus status, String mensagem) {
        return ResponseEntity.status(status).body(Map.of(
                "status", status.value(),
                "mensagem", mensagem == null ? status.getReasonPhrase() : mensagem));
    }
}