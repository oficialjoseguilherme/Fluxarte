package br.labprog.fluxarte.controller;

import br.labprog.fluxarte.dto.request.SolicitacaoProdutorRequest;
import br.labprog.fluxarte.dto.response.SolicitacaoProdutorResponse;
import br.labprog.fluxarte.service.AprovacaoService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/produtores/solicitacoes")
@RequiredArgsConstructor
public class ProdutorSolicitacaoController {

    private final AprovacaoService aprovacaoService;

    @PostMapping
    public ResponseEntity<SolicitacaoProdutorResponse> solicitar(
            @AuthenticationPrincipal UUID usuarioId,
            @RequestBody(required = false) SolicitacaoProdutorRequest request) {
        SolicitacaoProdutorResponse response = aprovacaoService.solicitarVirarProdutor(usuarioId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/minha")
    public ResponseEntity<SolicitacaoProdutorResponse> minhaSolicitacao(
            @AuthenticationPrincipal UUID usuarioId) {
        return ResponseEntity.ok(aprovacaoService.buscarMinhaSolicitacao(usuarioId));
    }
}
