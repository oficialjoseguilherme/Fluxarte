package br.labprog.fluxarte.controller;

import br.labprog.fluxarte.dto.auth.LoginRequest;
import br.labprog.fluxarte.dto.auth.LogoutRequest;
import br.labprog.fluxarte.dto.auth.RegistroRequest;
import br.labprog.fluxarte.dto.auth.RenovarTokenRequest;
import br.labprog.fluxarte.dto.auth.TokenResponse;
import br.labprog.fluxarte.dto.auth.UsuarioResponse;
import br.labprog.fluxarte.model.RefreshToken;
import br.labprog.fluxarte.model.Usuario;
import br.labprog.fluxarte.security.JwtService;
import br.labprog.fluxarte.service.AuthService;
import br.labprog.fluxarte.service.UsuarioService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;
import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private static final String REFRESH_COOKIE = "__Secure-uira_refresh";
    private static final String SESSION_HEADER = "X-Uira-Session";

    private final AuthService authService;
    private final JwtService jwtService;
    private final UsuarioService usuarioService;

    @PostMapping("/registrar")
    public ResponseEntity<UsuarioResponse> registrar(@RequestBody RegistroRequest request) {
        Usuario usuario = request.tipoUsuario() == null
                ? usuarioService.cadastrar(request.nome(), request.email(), request.senha(), request.dataNascimento())
                : usuarioService.cadastrar(request.nome(), request.email(), request.senha(),
                        request.dataNascimento(), request.tipoUsuario());
        return ResponseEntity.status(HttpStatus.CREATED).body(mapearParaResponse(usuario));
    }

    private UsuarioResponse mapearParaResponse(Usuario usuario) {
        return new UsuarioResponse(
                usuario.getId(), usuario.getNome(), usuario.getEmail(),
                usuario.getNomeExibicao(), usuario.getTipoUsuario()
        );
    }

    @PostMapping("/login")
    public ResponseEntity<TokenResponse> login(
            @RequestBody LoginRequest request,
            @RequestHeader(name = SESSION_HEADER, defaultValue = "") String sessao) {
        RefreshToken refreshToken = authService.login(request.email(), request.senha());
        return responderComTokens(refreshToken, "cookie".equals(sessao));
    }

    @PostMapping("/renovar")
    public ResponseEntity<TokenResponse> renovar(
            @RequestBody(required = false) RenovarTokenRequest request,
            @RequestHeader(name = SESSION_HEADER, defaultValue = "") String sessao,
            @CookieValue(name = REFRESH_COOKIE, required = false) String cookie) {
        if (request != null) {
            return responderComTokens(authService.renovar(request.refreshToken()), false);
        }
        if (!"cookie".equals(sessao) || cookie == null) {
            return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
        }
        try {
            return responderComTokens(authService.renovar(cookie), true);
        } catch (BadCredentialsException excecao) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .cacheControl(CacheControl.noStore())
                    .header(HttpHeaders.SET_COOKIE, cookieRefresh("", Duration.ZERO).toString())
                    .build();
        }
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @RequestBody(required = false) LogoutRequest request,
            @RequestHeader(name = SESSION_HEADER, defaultValue = "") String sessao,
            @CookieValue(name = REFRESH_COOKIE, required = false) String cookie) {
        var resposta = ResponseEntity.noContent().cacheControl(CacheControl.noStore());
        if (request != null) {
            authService.logout(request.refreshToken());
        } else if ("cookie".equals(sessao)) {
            authService.logout(cookie);
            resposta.header(HttpHeaders.SET_COOKIE, cookieRefresh("", Duration.ZERO).toString());
        }
        return resposta.build();
    }

    private ResponseEntity<TokenResponse> responderComTokens(RefreshToken refreshToken, boolean usarCookie) {
        String accessToken = jwtService.gerarToken(
                refreshToken.getUsuario().getId(),
                refreshToken.getUsuario().getEmail(),
                refreshToken.getUsuario().getTipoUsuario()
        );
        var resposta = ResponseEntity.ok().cacheControl(CacheControl.noStore());
        if (usarCookie) {
            Duration validade = Duration.between(LocalDateTime.now(), refreshToken.getExpiraEm());
            resposta.header(HttpHeaders.SET_COOKIE, cookieRefresh(refreshToken.getToken(), validade).toString());
        }
        return resposta.body(new TokenResponse(accessToken, usarCookie ? null : refreshToken.getToken(), "Bearer"));
    }

    private ResponseCookie cookieRefresh(String token, Duration validade) {
        return ResponseCookie.from(REFRESH_COOKIE, token)
                .path("/api/auth")
                .secure(true)
                .httpOnly(true)
                .sameSite("Strict")
                .maxAge(validade)
                .build();
    }
}
