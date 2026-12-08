package br.labprog.fluxarte.controller;

import br.labprog.fluxarte.dto.request.AvaliacaoRequest;
import br.labprog.fluxarte.dto.response.AvaliacaoResumoResponse;
import br.labprog.fluxarte.exceptions.RecursoNaoEncontradoException;
import br.labprog.fluxarte.exceptions.RegraNegocioException;
import br.labprog.fluxarte.repository.UsuarioRepository;
import br.labprog.fluxarte.security.JwtService;
import br.labprog.fluxarte.service.AvaliacaoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AvaliacaoController.class)
class AvaliacaoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AvaliacaoService avaliacaoService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UsuarioRepository usuarioRepository;

    @Test
    void obterResumo_autenticado_deveRetornar200ComMinhaNota() throws Exception {
        Long obraId = 10L;
        UUID usuarioId = UUID.randomUUID();
        var auth = new UsernamePasswordAuthenticationToken(usuarioId, null, List.of());
        var response = new AvaliacaoResumoResponse(new BigDecimal("4.25"), 4L, new BigDecimal("4.5"));

        when(avaliacaoService.obterResumo(obraId, usuarioId)).thenReturn(response);

        mockMvc.perform(get("/api/obras/{obraId}/avaliacoes/resumo", obraId)
                        .with(authentication(auth)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.media").value(4.25))
                .andExpect(jsonPath("$.total").value(4))
                .andExpect(jsonPath("$.minhaNota").value(4.5));

        verify(avaliacaoService).obterResumo(obraId, usuarioId);
    }

    @Test
    void obterResumo_visitante_devePassarUsuarioNuloERetornar200() throws Exception {
        Long obraId = 10L;
        var response = new AvaliacaoResumoResponse(new BigDecimal("4.00"), 2L, null);

        when(avaliacaoService.obterResumo(obraId, null)).thenReturn(response);

        mockMvc.perform(get("/api/obras/{obraId}/avaliacoes/resumo", obraId)
                        .with(user("visitante")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.media").value(4.00))
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.minhaNota").doesNotExist());

        verify(avaliacaoService).obterResumo(obraId, null);
    }

    @Test
    void avaliar_comNotaValida_deveRetornar200ComResumoAtualizado() throws Exception {
        Long obraId = 10L;
        UUID usuarioId = UUID.randomUUID();
        var auth = new UsernamePasswordAuthenticationToken(usuarioId, null, List.of());
        var request = new AvaliacaoRequest(new BigDecimal("3.5"));
        var response = new AvaliacaoResumoResponse(new BigDecimal("3.50"), 1L, new BigDecimal("3.5"));

        when(avaliacaoService.avaliar(usuarioId, obraId, new BigDecimal("3.5"))).thenReturn(response);

        mockMvc.perform(put("/api/obras/{obraId}/avaliacoes", obraId)
                        .with(authentication(auth))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.media").value(3.50))
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.minhaNota").value(3.5));

        verify(avaliacaoService).avaliar(usuarioId, obraId, new BigDecimal("3.5"));
    }

    @Test
    void avaliar_semNota_deveRetornar400() throws Exception {
        Long obraId = 10L;
        UUID usuarioId = UUID.randomUUID();
        var auth = new UsernamePasswordAuthenticationToken(usuarioId, null, List.of());

        mockMvc.perform(put("/api/obras/{obraId}/avaliacoes", obraId)
                        .with(authentication(auth))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void avaliar_comNotaInvalida_deveRetornar400() throws Exception {
        Long obraId = 10L;
        UUID usuarioId = UUID.randomUUID();
        var auth = new UsernamePasswordAuthenticationToken(usuarioId, null, List.of());
        var request = new AvaliacaoRequest(new BigDecimal("0.3"));

        when(avaliacaoService.avaliar(usuarioId, obraId, new BigDecimal("0.3")))
                .thenThrow(new RegraNegocioException("A nota deve ser múltiplo de 0.5."));

        mockMvc.perform(put("/api/obras/{obraId}/avaliacoes", obraId)
                        .with(authentication(auth))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.mensagem").value("A nota deve ser múltiplo de 0.5."));
    }

    @Test
    void remover_deveRetornar200ComResumoAtualizado() throws Exception {
        Long obraId = 10L;
        UUID usuarioId = UUID.randomUUID();
        var auth = new UsernamePasswordAuthenticationToken(usuarioId, null, List.of());
        var response = new AvaliacaoResumoResponse(null, 0L, null);

        when(avaliacaoService.remover(usuarioId, obraId)).thenReturn(response);

        mockMvc.perform(delete("/api/obras/{obraId}/avaliacoes", obraId)
                        .with(authentication(auth))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(0))
                .andExpect(jsonPath("$.media").doesNotExist())
                .andExpect(jsonPath("$.minhaNota").doesNotExist());

        verify(avaliacaoService).remover(usuarioId, obraId);
    }

    @Test
    void obterResumo_obraInexistente_deveRetornar404() throws Exception {
        Long obraId = 999L;
        UUID usuarioId = UUID.randomUUID();
        var auth = new UsernamePasswordAuthenticationToken(usuarioId, null, List.of());

        when(avaliacaoService.obterResumo(obraId, usuarioId))
                .thenThrow(new RecursoNaoEncontradoException("Obra não encontrada."));

        mockMvc.perform(get("/api/obras/{obraId}/avaliacoes/resumo", obraId)
                        .with(authentication(auth)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.mensagem").value("Obra não encontrada."));
    }
}
