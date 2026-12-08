package br.labprog.fluxarte.controller;

import br.labprog.fluxarte.dto.request.AtualizarGenerosPreferidosRequest;
import br.labprog.fluxarte.dto.request.AlterarEmailRequest;
import br.labprog.fluxarte.dto.request.AlterarSenhaRequest;
import br.labprog.fluxarte.dto.request.AtualizarObrasInteresseRequest;
import br.labprog.fluxarte.dto.request.AtualizarPerfilRequest;
import br.labprog.fluxarte.dto.request.ConcluirOnboardingRequest;
import br.labprog.fluxarte.dto.response.GenerosPreferidosResponse;
import br.labprog.fluxarte.dto.response.ObrasInteresseResponse;
import br.labprog.fluxarte.dto.response.UsuarioResponse;
import br.labprog.fluxarte.model.enums.NomeGenero;
import br.labprog.fluxarte.service.UsuarioService;
import br.labprog.fluxarte.service.FotoPerfilService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Set;
import java.util.UUID;

@RestController
@RequestMapping("/api/usuarios")
@RequiredArgsConstructor
public class UsuarioController {

    private final UsuarioService usuarioService;
    private final FotoPerfilService fotoPerfilService;

    @GetMapping("/me")
    public ResponseEntity<UsuarioResponse> me(Authentication authentication) {
        UUID usuarioId = (UUID) authentication.getPrincipal();
        return ResponseEntity.ok(usuarioService.buscarPorId(usuarioId));
    }

    @PutMapping("/me")
    public ResponseEntity<UsuarioResponse> atualizarMe(Authentication authentication,
                                                       @RequestBody @Valid AtualizarPerfilRequest request) {
        UUID usuarioId = (UUID) authentication.getPrincipal();
        UsuarioResponse response = usuarioService.atualizarPerfil(
                usuarioId, request.nomeExibicao(), request.aceitaConteudoAdulto(), request.estado()
        );
        return ResponseEntity.ok(response);
    }

    @PutMapping("/me/email")
    public UsuarioResponse alterarEmail(@AuthenticationPrincipal UUID usuarioId,
                                        @RequestBody @Valid AlterarEmailRequest request) {
        return usuarioService.alterarEmail(usuarioId, request.email(), request.senhaAtual());
    }

    @PutMapping("/me/senha")
    public ResponseEntity<Void> alterarSenha(@AuthenticationPrincipal UUID usuarioId,
                                             @RequestBody @Valid AlterarSenhaRequest request) {
        usuarioService.alterarSenha(usuarioId, request.senhaAtual(), request.novaSenha());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me/foto")
    public ResponseEntity<byte[]> buscarFoto(@AuthenticationPrincipal UUID usuarioId) throws IOException {
        byte[] foto = fotoPerfilService.buscar(usuarioId);
        if (foto == null) return ResponseEntity.notFound().cacheControl(CacheControl.noStore()).build();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).contentType(MediaType.IMAGE_PNG).body(foto);
    }

    @PutMapping(value = "/me/foto", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Void> atualizarFoto(@AuthenticationPrincipal UUID usuarioId,
                                               @RequestPart("foto") MultipartFile foto) throws IOException {
        fotoPerfilService.salvar(usuarioId, foto);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/me/onboarding")
    public ResponseEntity<Void> concluirOnboarding(Authentication authentication,
                                                   @RequestBody @Valid ConcluirOnboardingRequest request) {
        UUID usuarioId = (UUID) authentication.getPrincipal();
        usuarioService.concluirOnboarding(usuarioId, request.estado(), request.generos(), request.obraIds());
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/me/obras-interesse")
    public ResponseEntity<ObrasInteresseResponse> atualizarObrasInteresse(
            Authentication authentication,
            @RequestBody @Valid AtualizarObrasInteresseRequest request) {
        UUID usuarioId = (UUID) authentication.getPrincipal();
        Set<Long> obraIds = usuarioService.atualizarObrasInteresse(usuarioId, request.obraIds());
        return ResponseEntity.ok(new ObrasInteresseResponse(obraIds));
    }

    @GetMapping("/me/obras-interesse")
    public ResponseEntity<ObrasInteresseResponse> listarObrasInteresse(
            Authentication authentication) {
        UUID usuarioId = (UUID) authentication.getPrincipal();
        Set<Long> obraIds = usuarioService.listarObrasInteresse(usuarioId);
        return ResponseEntity.ok(new ObrasInteresseResponse(obraIds));
    }

    @PutMapping("/me/generos-preferidos")
    public ResponseEntity<GenerosPreferidosResponse> atualizarGenerosPreferidos(
            Authentication authentication,
            @RequestBody @Valid AtualizarGenerosPreferidosRequest request) {
        UUID usuarioId = (UUID) authentication.getPrincipal();
        Set<NomeGenero> generos = usuarioService.atualizarGenerosPreferidos(usuarioId, request.generos());
        return ResponseEntity.ok(new GenerosPreferidosResponse(generos));
    }

    @GetMapping("/me/generos-preferidos")
    public ResponseEntity<GenerosPreferidosResponse> listarGenerosPreferidos(
            Authentication authentication) {
        UUID usuarioId = (UUID) authentication.getPrincipal();
        Set<NomeGenero> generos = usuarioService.listarGenerosPreferidos(usuarioId);
        return ResponseEntity.ok(new GenerosPreferidosResponse(generos));
    }

    @DeleteMapping("/me")
    public ResponseEntity<Void> desativarMe(Authentication authentication) {
        UUID usuarioId = (UUID) authentication.getPrincipal();
        usuarioService.desativar(usuarioId);
        return ResponseEntity.noContent().build();
    }
}
