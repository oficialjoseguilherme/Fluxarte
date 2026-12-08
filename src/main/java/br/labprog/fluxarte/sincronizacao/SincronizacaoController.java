package br.labprog.fluxarte.sincronizacao;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Endpoint chamado pelo agendador diario (GitHub Actions). Nao usa o login de usuario:
 * quem chama envia o cabecalho X-Sincronizacao-Token, comparado com SINCRONIZACAO_TOKEN.
 * Sem token configurado no servidor, o endpoint fica desligado.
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
    public ResultadoSincronizacao guarnice(
            @RequestHeader(value = "X-Sincronizacao-Token", required = false) String token,
            @RequestParam(defaultValue = "false") boolean simular,
            @RequestParam(required = false) Set<Long> ids) {
        autorizar(token);
        Set<Long> forcados = ids == null ? Set.of() : new LinkedHashSet<>(ids);
        if (!forcados.isEmpty() && !simular) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "O parametro ids so pode ser usado com simular=true");
        }
        if (sincronizador.emExecucao()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Ja existe uma varredura em andamento");
        }
        try {
            return sincronizador.sincronizar(simular, forcados);
        } catch (GuarniceException e) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, e.getMessage(), e);
        } catch (IllegalStateException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, e.getMessage());
        }
    }

    private void autorizar(String token) {
        if (tokenEsperado.isBlank()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Sincronizacao desativada neste servidor");
        }
        byte[] esperado = tokenEsperado.getBytes(StandardCharsets.UTF_8);
        byte[] recebido = (token == null ? "" : token).getBytes(StandardCharsets.UTF_8);
        if (!MessageDigest.isEqual(esperado, recebido)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Token invalido");
        }
    }
}