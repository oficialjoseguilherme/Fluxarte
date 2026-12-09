package br.labprog.fluxarte.controller;

import br.labprog.fluxarte.dto.request.DecisaoAprovacaoRequest;
import br.labprog.fluxarte.dto.response.ObraAudiovisualResponse;
import br.labprog.fluxarte.dto.response.MidiaStreamingResponse;
import br.labprog.fluxarte.dto.response.SolicitacaoProdutorResponse;
import br.labprog.fluxarte.model.enums.StatusAprovacao;
import br.labprog.fluxarte.service.AprovacaoService;
import br.labprog.fluxarte.service.MidiaStreamingService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/aprovacoes")
@RequiredArgsConstructor
public class AdminAprovacaoController {

    private final AprovacaoService aprovacaoService;
    private final MidiaStreamingService midiaStreamingService;

    @GetMapping("/produtores")
    public ResponseEntity<List<SolicitacaoProdutorResponse>> listarProdutores(
            @RequestParam(defaultValue = "PENDENTE") StatusAprovacao status) {
        return ResponseEntity.ok(aprovacaoService.listarSolicitacoesProdutor(status));
    }

    @PostMapping("/produtores/{id}/aprovar")
    public ResponseEntity<SolicitacaoProdutorResponse> aprovarProdutor(
            @PathVariable Long id,
            @AuthenticationPrincipal UUID adminId) {
        return ResponseEntity.ok(aprovacaoService.aprovarProdutor(id, adminId));
    }

    @PostMapping("/produtores/{id}/rejeitar")
    public ResponseEntity<SolicitacaoProdutorResponse> rejeitarProdutor(
            @PathVariable Long id,
            @AuthenticationPrincipal UUID adminId,
            @RequestBody(required = false) DecisaoAprovacaoRequest request) {
        return ResponseEntity.ok(aprovacaoService.rejeitarProdutor(id, adminId, request));
    }

    @GetMapping("/obras")
    public ResponseEntity<List<ObraAudiovisualResponse>> listarObras(
            @RequestParam(defaultValue = "PENDENTE") StatusAprovacao status) {
        return ResponseEntity.ok(aprovacaoService.listarObrasPorStatusAprovacao(status));
    }

    @GetMapping("/obras/{obraId}/video")
    public ResponseEntity<MidiaStreamingResponse> buscarVideoParaRevisao(@PathVariable Long obraId) {
        return midiaStreamingService.buscarPrincipalParaRevisao(obraId)
                .map(midia -> ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(midia))
                .orElseGet(() -> ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build());
    }

    @PostMapping("/obras/{obraId}/aprovar")
    public ResponseEntity<ObraAudiovisualResponse> aprovarObra(
            @PathVariable Long obraId,
            @AuthenticationPrincipal UUID adminId) {
        return ResponseEntity.ok(aprovacaoService.aprovarObra(obraId, adminId));
    }

    @PostMapping("/obras/{obraId}/rejeitar")
    public ResponseEntity<ObraAudiovisualResponse> rejeitarObra(
            @PathVariable Long obraId,
            @AuthenticationPrincipal UUID adminId,
            @RequestBody(required = false) DecisaoAprovacaoRequest request) {
        return ResponseEntity.ok(aprovacaoService.rejeitarObra(obraId, adminId, request));
    }
}
