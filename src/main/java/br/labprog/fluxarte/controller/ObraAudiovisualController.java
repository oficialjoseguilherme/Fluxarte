package br.labprog.fluxarte.controller;

import br.labprog.fluxarte.dto.request.ObraAudiovisualRequest;
import br.labprog.fluxarte.dto.response.ObraAudiovisualResponse;
import br.labprog.fluxarte.dto.response.ObraBombandoResponse;
import br.labprog.fluxarte.service.ImagemObraService;
import br.labprog.fluxarte.service.ObraAudiovisualService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/obras")
@RequiredArgsConstructor
public class ObraAudiovisualController {

    private final ObraAudiovisualService obraService;

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<ObraAudiovisualResponse> cadastrar(
            @RequestBody ObraAudiovisualRequest request,
            @AuthenticationPrincipal UUID usuarioId) {
        ObraAudiovisualResponse response = usuarioId != null
                ? obraService.cadastrar(request, usuarioId)
                : obraService.cadastrar(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ObraAudiovisualResponse> cadastrarComImagens(
            @RequestPart("obra") @Valid ObraAudiovisualRequest request,
            @RequestPart(name = "poster", required = false) MultipartFile poster,
            @RequestPart(name = "banner", required = false) MultipartFile banner,
            @AuthenticationPrincipal UUID usuarioId) throws IOException {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(obraService.cadastrarComImagens(request, usuarioId, poster, banner));
    }

    @GetMapping("/{id}/imagens/{tipo}")
    public ResponseEntity<Resource> buscarImagem(
            @PathVariable Long id, @PathVariable String tipo, Authentication authentication) {
        Resource imagem = obraService.buscarImagem(
                id, ImagemObraService.Tipo.daRota(tipo), usuarioId(authentication), ehAdmin(authentication));
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .contentType(MediaType.IMAGE_PNG).body(imagem);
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
        return ResponseEntity.ok(obraService.buscarPorIdPublico(id, usuarioId(authentication), ehAdmin(authentication)));
    }

    private UUID usuarioId(Authentication authentication) {
        return (authentication != null && authentication.getPrincipal() instanceof UUID uuid)
                ? uuid
                : null;
    }

    private boolean ehAdmin(Authentication authentication) {
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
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
