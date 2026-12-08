package br.labprog.fluxarte.controller;

import br.labprog.fluxarte.dto.request.ObraAudiovisualRequest;
import br.labprog.fluxarte.dto.response.ObraAudiovisualResponse;
import br.labprog.fluxarte.dto.response.ObraBombandoResponse;
import br.labprog.fluxarte.service.ObraAudiovisualService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/obras")
@RequiredArgsConstructor
public class ObraAudiovisualController {

    private final ObraAudiovisualService obraService;

    @PostMapping
    public ResponseEntity<ObraAudiovisualResponse> cadastrar(
            @RequestBody ObraAudiovisualRequest request,
            @AuthenticationPrincipal UUID usuarioId) {
        ObraAudiovisualResponse response = usuarioId != null
                ? obraService.cadastrar(request, usuarioId)
                : obraService.cadastrar(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<List<ObraAudiovisualResponse>> listarTodas() {
        return ResponseEntity.ok(obraService.listarTodas());
    }

    @GetMapping("/bombando")
    public ResponseEntity<List<ObraBombandoResponse>> listarBombando() {
        return ResponseEntity.ok(obraService.listarBombando());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ObraAudiovisualResponse> buscarPorId(
            @PathVariable Long id,
            Authentication authentication) {
        UUID solicitanteId = (authentication != null && authentication.getPrincipal() instanceof UUID uuid)
                ? uuid
                : null;
        boolean isAdmin = authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        return ResponseEntity.ok(obraService.buscarPorIdPublico(id, solicitanteId, isAdmin));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ObraAudiovisualResponse> atualizar(
            @PathVariable Long id,
            @RequestBody ObraAudiovisualRequest request) {
        return ResponseEntity.ok(obraService.atualizar(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Long id) {
        obraService.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
