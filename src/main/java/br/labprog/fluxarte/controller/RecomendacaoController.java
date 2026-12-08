package br.labprog.fluxarte.controller;

import br.labprog.fluxarte.dto.response.RecomendacaoHomeResponse;
import br.labprog.fluxarte.dto.response.RecomendacaoResponse;
import br.labprog.fluxarte.service.RecomendacaoService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/recomendacoes")
@RequiredArgsConstructor
public class RecomendacaoController {

    private final RecomendacaoService recomendacaoService;

    @PreAuthorize("isAuthenticated()")
    @GetMapping
    public ResponseEntity<List<RecomendacaoResponse>> listar(Authentication authentication) {
        UUID usuarioId = (UUID) authentication.getPrincipal();
        return ResponseEntity.ok(recomendacaoService.obterOuGerarResponses(usuarioId));
    }

    @PreAuthorize("isAuthenticated()")
    @PostMapping("/atualizar")
    public ResponseEntity<List<RecomendacaoResponse>> atualizar(Authentication authentication) {
        UUID usuarioId = (UUID) authentication.getPrincipal();
        return ResponseEntity.ok(recomendacaoService.gerarResponsesParaUsuario(usuarioId));
    }

    @PreAuthorize("isAuthenticated()")
    @GetMapping("/home")
    public ResponseEntity<RecomendacaoHomeResponse> home(Authentication authentication) {
        UUID usuarioId = (UUID) authentication.getPrincipal();
        RecomendacaoHomeResponse response = recomendacaoService.obterHome(usuarioId);
        return ResponseEntity.ok(response);
    }
}
