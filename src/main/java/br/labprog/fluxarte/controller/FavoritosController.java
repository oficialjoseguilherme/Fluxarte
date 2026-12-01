package br.labprog.fluxarte.controller;

import br.labprog.fluxarte.dto.response.ObraAudiovisualResponse;
import br.labprog.fluxarte.service.FavoritosService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/usuarios/me/favoritos")
@RequiredArgsConstructor
public class FavoritosController {
    private final FavoritosService favoritosService;

    @GetMapping
    public List<ObraAudiovisualResponse> listar(@AuthenticationPrincipal UUID usuarioId) {
        return favoritosService.listar(usuarioId);
    }

    @PutMapping("/{obraId}")
    public ResponseEntity<Void> adicionar(@AuthenticationPrincipal UUID usuarioId, @PathVariable Long obraId) {
        favoritosService.adicionar(usuarioId, obraId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{obraId}")
    public ResponseEntity<Void> remover(@AuthenticationPrincipal UUID usuarioId, @PathVariable Long obraId) {
        favoritosService.remover(usuarioId, obraId);
        return ResponseEntity.noContent().build();
    }
}
