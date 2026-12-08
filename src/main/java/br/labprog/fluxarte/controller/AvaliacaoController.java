package br.labprog.fluxarte.controller;

import br.labprog.fluxarte.dto.request.AvaliacaoRequest;
import br.labprog.fluxarte.dto.response.AvaliacaoResumoResponse;
import br.labprog.fluxarte.service.AvaliacaoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/obras/{obraId}/avaliacoes")
@RequiredArgsConstructor
public class AvaliacaoController {

    private final AvaliacaoService avaliacaoService;

    @GetMapping("/resumo")
    public ResponseEntity<AvaliacaoResumoResponse> obterResumo(
            @PathVariable Long obraId,
            @AuthenticationPrincipal UUID usuarioId) {
        return ResponseEntity.ok(avaliacaoService.obterResumo(obraId, usuarioId));
    }

    @PutMapping
    public ResponseEntity<AvaliacaoResumoResponse> avaliar(
            @PathVariable Long obraId,
            @AuthenticationPrincipal UUID usuarioId,
            @Valid @RequestBody AvaliacaoRequest request) {
        return ResponseEntity.ok(avaliacaoService.avaliar(usuarioId, obraId, request.nota()));
    }

    @DeleteMapping
    public ResponseEntity<AvaliacaoResumoResponse> remover(
            @PathVariable Long obraId,
            @AuthenticationPrincipal UUID usuarioId) {
        return ResponseEntity.ok(avaliacaoService.remover(usuarioId, obraId));
    }
}
