package br.labprog.fluxarte.security;

import br.labprog.fluxarte.repository.UsuarioRepository;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class JwtFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UsuarioRepository usuarios;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain)
            throws ServletException, IOException {

        String header = request.getHeader("Authorization");

        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7);

            try {
                Claims claims = jwtService.extrairClaims(token);
                UUID usuarioId = UUID.fromString(claims.getSubject());
                usuarios.findById(usuarioId)
                        .filter(usuario -> Boolean.TRUE.equals(usuario.getAtivo()))
                        .ifPresent(usuario -> {
                            var authorities = List.of(new SimpleGrantedAuthority("ROLE_" + usuario.getTipoUsuario().name()));
                            var auth = new UsernamePasswordAuthenticationToken(usuarioId, null, authorities);
                            SecurityContextHolder.getContext().setAuthentication(auth);
                        });
            } catch (Exception ignored) {
            }
        }

        chain.doFilter(request, response);
    }
}