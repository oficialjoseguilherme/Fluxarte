package br.labprog.fluxarte.controller;

import br.labprog.fluxarte.config.SecurityConfig;
import br.labprog.fluxarte.dto.request.DecisaoAprovacaoRequest;
import br.labprog.fluxarte.dto.request.SolicitacaoProdutorRequest;
import br.labprog.fluxarte.dto.response.MidiaStreamingResponse;
import br.labprog.fluxarte.dto.response.ObraAudiovisualResponse;
import br.labprog.fluxarte.dto.response.SolicitacaoProdutorResponse;
import br.labprog.fluxarte.exceptions.RegraNegocioException;
import br.labprog.fluxarte.model.enums.ClassificacaoIndicativa;
import br.labprog.fluxarte.model.enums.NomeGenero;
import br.labprog.fluxarte.model.enums.StatusAprovacao;
import br.labprog.fluxarte.model.enums.TipoMidia;
import br.labprog.fluxarte.model.enums.TipoPlayer;
import br.labprog.fluxarte.repository.UsuarioRepository;
import br.labprog.fluxarte.security.JwtFilter;
import br.labprog.fluxarte.security.JwtService;
import br.labprog.fluxarte.service.AprovacaoService;
import br.labprog.fluxarte.service.MidiaStreamingService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({AdminAprovacaoController.class, ProdutorSolicitacaoController.class})
@Import({SecurityConfig.class, JwtFilter.class})
class AdminAprovacaoControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    @MockitoBean private AprovacaoService aprovacaoService;
    @MockitoBean private MidiaStreamingService midiaStreamingService;
    @MockitoBean private UsuarioRepository usuarioRepository;
    @MockitoBean private JwtService jwtService;

    private UsernamePasswordAuthenticationToken auth(UUID id, String role) {
        return new UsernamePasswordAuthenticationToken(
                id, null, List.of(new SimpleGrantedAuthority("ROLE_" + role)));
    }

    @Test
    void adminDeveListarEAprovarProdutores() throws Exception {
        UUID adminId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        SolicitacaoProdutorResponse pendente = new SolicitacaoProdutorResponse(
                10L, userId, "Ana", "ana@fluxarte.com",
                StatusAprovacao.PENDENTE, "Curta premiado", null,
                LocalDateTime.now(), null, null
        );
        SolicitacaoProdutorResponse aprovada = new SolicitacaoProdutorResponse(
                10L, userId, "Ana", "ana@fluxarte.com",
                StatusAprovacao.APROVADO, "Curta premiado", null,
                LocalDateTime.now(), LocalDateTime.now(), adminId
        );

        when(aprovacaoService.listarSolicitacoesProdutor(StatusAprovacao.PENDENTE))
                .thenReturn(List.of(pendente));
        when(aprovacaoService.aprovarProdutor(10L, adminId)).thenReturn(aprovada);

        mockMvc.perform(get("/api/admin/aprovacoes/produtores")
                        .with(authentication(auth(adminId, "ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10L))
                .andExpect(jsonPath("$[0].status").value("PENDENTE"));

        mockMvc.perform(post("/api/admin/aprovacoes/produtores/10/aprovar")
                        .with(authentication(auth(adminId, "ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APROVADO"))
                .andExpect(jsonPath("$.avaliadoPorId").value(adminId.toString()));
    }

    @Test
    void adminDeveRejeitarProdutorComMotivo() throws Exception {
        UUID adminId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        SolicitacaoProdutorResponse rejeitada = new SolicitacaoProdutorResponse(
                11L, userId, "Carlos", "carlos@fluxarte.com",
                StatusAprovacao.REJEITADO, "Portfolio", "Dados incompletos",
                LocalDateTime.now(), LocalDateTime.now(), adminId
        );

        when(aprovacaoService.rejeitarProdutor(eq(11L), eq(adminId), any(DecisaoAprovacaoRequest.class)))
                .thenReturn(rejeitada);

        mockMvc.perform(post("/api/admin/aprovacoes/produtores/11/rejeitar")
                        .with(authentication(auth(adminId, "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new DecisaoAprovacaoRequest("Dados incompletos"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJEITADO"))
                .andExpect(jsonPath("$.motivoRejeicao").value("Dados incompletos"));
    }

    @Test
    void adminDeveListarAprovarERejeitarObras() throws Exception {
        UUID adminId = UUID.randomUUID();
        ObraAudiovisualResponse pendente = new ObraAudiovisualResponse(
                20L, "Filme Pendente", "Filme Pendente", "Diretora", "Sinopse",
                2025, "pt-BR", null, null, null, null, null,
                ClassificacaoIndicativa.LIVRE, Set.of(NomeGenero.DRAMA),
                false, null, null, 0L, StatusAprovacao.PENDENTE, null
        );
        ObraAudiovisualResponse aprovada = new ObraAudiovisualResponse(
                20L, "Filme Pendente", "Filme Pendente", "Diretora", "Sinopse",
                2025, "pt-BR", null, null, null, null, null,
                ClassificacaoIndicativa.LIVRE, Set.of(NomeGenero.DRAMA),
                true, null, new BigDecimal("4.50"), 2L, StatusAprovacao.APROVADO, LocalDateTime.of(2026, 12, 8, 16, 0)
        );

        when(aprovacaoService.listarObrasPorStatusAprovacao(StatusAprovacao.PENDENTE))
                .thenReturn(List.of(pendente));
        when(aprovacaoService.aprovarObra(20L, adminId)).thenReturn(aprovada);
        when(aprovacaoService.rejeitarObra(eq(20L), eq(adminId), any()))
                .thenThrow(new RegraNegocioException("Motivo da rejeicao e obrigatorio"));

        mockMvc.perform(get("/api/admin/aprovacoes/obras")
                        .with(authentication(auth(adminId, "ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(20L))
                .andExpect(jsonPath("$[0].statusAprovacao").value("PENDENTE"));

        mockMvc.perform(post("/api/admin/aprovacoes/obras/20/aprovar")
                        .with(authentication(auth(adminId, "ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusAprovacao").value("APROVADO"))
                .andExpect(jsonPath("$.dataEntradaCatalogo").value("2026-12-08T16:00:00"))
                .andExpect(jsonPath("$.mediaAvaliacoes").value(4.5))
                .andExpect(jsonPath("$.totalAvaliacoes").value(2));

        mockMvc.perform(post("/api/admin/aprovacoes/obras/20/rejeitar")
                        .with(authentication(auth(adminId, "ADMIN")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new DecisaoAprovacaoRequest(""))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void naoAdminDeveReceber403EmRotasAdminE401SemAutenticacao() throws Exception {
        UUID userId = UUID.randomUUID();

        mockMvc.perform(get("/api/admin/aprovacoes/produtores"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/admin/aprovacoes/produtores")
                        .with(authentication(auth(userId, "ESPECTADOR"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/admin/aprovacoes/obras")
                        .with(authentication(auth(userId, "PRODUTOR"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void apenasAdminPodeConsultarVideoParaRevisao() throws Exception {
        var caminho = "/api/admin/aprovacoes/obras/20/video";
        var midia = new MidiaStreamingResponse(5L, 20L, TipoMidia.PRINCIPAL, TipoPlayer.EMBED,
                "https://eduplay.rnp.br/app/video/embed/123", null, null, null, null, null);
        when(midiaStreamingService.buscarPrincipalParaRevisao(20L)).thenReturn(Optional.of(midia));
        when(midiaStreamingService.buscarPrincipalParaRevisao(21L)).thenReturn(Optional.empty());

        mockMvc.perform(get(caminho)).andExpect(status().isUnauthorized());
        for (String perfil : List.of("ESPECTADOR", "PRODUTOR")) {
            mockMvc.perform(get(caminho).with(authentication(auth(UUID.randomUUID(), perfil))))
                    .andExpect(status().isForbidden());
        }
        var admin = authentication(auth(UUID.randomUUID(), "ADMIN"));
        mockMvc.perform(get(caminho).with(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tipoMidia").value("PRINCIPAL"))
                .andExpect(jsonPath("$.eduplayEmbedUrl").value(midia.eduplayEmbedUrl()));
        mockMvc.perform(get("/api/admin/aprovacoes/obras/21/video").with(admin))
                .andExpect(status().isNoContent());
    }

    @Test
    void espectadorAutenticadoDeveSolicitarEConsultarPropriaSolicitacao() throws Exception {
        UUID userId = UUID.randomUUID();
        SolicitacaoProdutorResponse criada = new SolicitacaoProdutorResponse(
                15L, userId, "Lucas", "lucas@fluxarte.com",
                StatusAprovacao.PENDENTE, "Diretor estreante", null,
                LocalDateTime.now(), null, null
        );

        when(aprovacaoService.solicitarVirarProdutor(eq(userId), any(SolicitacaoProdutorRequest.class)))
                .thenReturn(criada);
        when(aprovacaoService.buscarMinhaSolicitacao(userId)).thenReturn(criada);

        mockMvc.perform(post("/api/produtores/solicitacoes")
                        .with(authentication(auth(userId, "ESPECTADOR")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SolicitacaoProdutorRequest("Diretor estreante"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(15L))
                .andExpect(jsonPath("$.status").value("PENDENTE"));

        mockMvc.perform(get("/api/produtores/solicitacoes/minha")
                        .with(authentication(auth(userId, "ESPECTADOR"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(15L));
    }
}
