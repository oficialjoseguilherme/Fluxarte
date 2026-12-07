package br.labprog.fluxarte.service;

import br.labprog.fluxarte.dto.request.ObraAudiovisualRequest;
import br.labprog.fluxarte.dto.response.ObraAudiovisualResponse;
import br.labprog.fluxarte.model.ObraAudiovisual;
import br.labprog.fluxarte.model.enums.ClassificacaoIndicativa;
import br.labprog.fluxarte.model.enums.NomeGenero;
import br.labprog.fluxarte.model.enums.StatusObra;
import br.labprog.fluxarte.repository.GeneroObraRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import br.labprog.fluxarte.exceptions.RecursoNaoEncontradoException;
import br.labprog.fluxarte.exceptions.RegraNegocioException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ObraAudiovisualServiceTest extends AbstractServiceTest {

    @Autowired ObraAudiovisualService service;
    @Autowired GeneroObraRepository generoRepository;
    @Autowired AvaliacaoService avaliacaoService;

    @Test
    void deveCadastrarComTituloNormalizadoEValoresPadrao() {
        ObraAudiovisualRequest request = new ObraAudiovisualRequest(
                "  Filme Teste  ",
                "Original Title",
                "Diretor Teste",
                "Sinopse",
                2026,
                "pt-BR",
                null,
                null,
                null,
                null,
                null,
                null,
                ClassificacaoIndicativa.LIVRE,
                null
        );

        ObraAudiovisualResponse salva = service.cadastrar(request);

        assertNotNull(salva.id());
        assertEquals("Filme Teste", salva.titulo());
        ObraAudiovisual recarregada = service.buscarEntidadePorId(salva.id());
        assertFalse(recarregada.getDisponivel());
        assertEquals(StatusObra.RASCUNHO, recarregada.getStatus());
    }

    @Test
    void deveCadastrarViaDtoComSucesso() {
        ObraAudiovisualRequest request = new ObraAudiovisualRequest(
                "  Documentario DTO  ",
                "Original Title",
                "Diretor DTO",
                "Sinopse explicativa",
                2024,
                "pt-BR",
                "https://cdn.test/poster.jpg",
                "https://cdn.test/banner.jpg",
                null,
                null,
                LocalDateTime.now().plusDays(1),
                LocalDateTime.now().plusDays(10),
                ClassificacaoIndicativa.LIVRE,
                Set.of(NomeGenero.DOCUMENTARIO)
        );

        ObraAudiovisualResponse response = service.cadastrar(request);

        assertNotNull(response.id());
        assertEquals("Documentario DTO", response.titulo());
        assertEquals("Diretor DTO", response.diretor());
        assertEquals(ClassificacaoIndicativa.LIVRE, response.classificacaoIndicativa());
    }

    @Test
    void deveAtualizarViaDtoSemAlterarStatusEDisponibilidade() {
        ObraAudiovisual existente = salvarObra("Obra DTO Antes");
        ObraAudiovisualRequest request = new ObraAudiovisualRequest(
                "  Obra DTO Atualizada  ",
                "Original Title Updated",
                "Novo Diretor",
                "Nova Sinopse",
                2023,
                "pt-BR",
                null,
                null,
                false,
                StatusObra.INATIVO,
                null,
                null,
                ClassificacaoIndicativa.QUATORZE,
                null
        );

        ObraAudiovisualResponse response = service.atualizar(existente.getId(), request);

        assertEquals("Obra DTO Atualizada", response.titulo());
        assertEquals("Novo Diretor", response.diretor());
        ObraAudiovisual recarregada = service.buscarEntidadePorId(existente.getId());
        assertEquals(StatusObra.ATIVO, recarregada.getStatus());
        assertTrue(recarregada.getDisponivel());
    }

    @Test
    void deveValidarDadosObrigatoriosEJanela() {
        assertEquals("Dados da obra sao obrigatorios",
                assertThrows(RegraNegocioException.class, () -> service.cadastrar(null)).getMessage());
    }

    @Test
    void deveConsultarCatalogoEInformarObraAusente() {
        ObraAudiovisual obra = salvarObra("Busca Especial");
        obra.setDiretor("Diretor Único");
        obraRepository.saveAndFlush(obra);

        assertEquals(obra.getId(), service.buscarPorId(obra.getId()).id());
        assertEquals(obra.getId(), service.buscarEntidadePorId(obra.getId()).getId());
        assertFalse(service.listarTodas().isEmpty());
        assertEquals(1, service.buscarPorTitulo("especial").size());
        assertEquals(1, service.buscarPorDiretor("único").size());
        assertEquals(1, service.listarExibiveis().size());
        assertThrows(RecursoNaoEncontradoException.class, () -> service.buscarPorId(Long.MAX_VALUE));
    }

    @Test
    void deveAlterarStatusEDisponibilidade() {
        ObraAudiovisual obra = salvarObra("Alterações");

        ObraAudiovisualResponse aposStatus = service.alterarStatus(obra.getId(), StatusObra.INATIVO);
        assertFalse(aposStatus.exibivel());
        assertEquals(StatusObra.INATIVO, service.buscarEntidadePorId(obra.getId()).getStatus());

        ObraAudiovisualResponse aposDisponibilidade = service.alterarDisponibilidade(obra.getId(), false);
        assertFalse(aposDisponibilidade.exibivel());
        assertFalse(service.buscarEntidadePorId(obra.getId()).getDisponivel());

        assertEquals("Status da obra e obrigatorio",
                assertThrows(RegraNegocioException.class,
                        () -> service.alterarStatus(obra.getId(), null)).getMessage());
    }

    @Test
    void deveAdicionarReutilizarERemoverGenero() {
        ObraAudiovisual primeira = salvarObra("Primeira");
        ObraAudiovisual segunda = salvarObra("Segunda");

        service.adicionarGenero(primeira.getId(), NomeGenero.DOCUMENTARIO);
        service.adicionarGenero(segunda.getId(), NomeGenero.DOCUMENTARIO);
        service.adicionarGenero(primeira.getId(), NomeGenero.DOCUMENTARIO);

        assertEquals(1, generoRepository.count());
        assertEquals(1, service.buscarPorId(primeira.getId()).generos().size());
        assertTrue(service.removerGenero(primeira.getId(), NomeGenero.DOCUMENTARIO).generos().isEmpty());
        assertThrows(RegraNegocioException.class, () -> service.adicionarGenero(primeira.getId(), null));
        assertThrows(RegraNegocioException.class, () -> service.removerGenero(primeira.getId(), null));
    }

    @Test
    void devePreencherMediaETotalDeAvaliacoesNaConsultaEListagem() {
        ObraAudiovisual obra = salvarObra("Obra Avaliada");
        var u1 = salvarUsuario("av1@fluxarte.com");
        var u2 = salvarUsuario("av2@fluxarte.com");

        avaliacaoService.avaliar(u1.getId(), obra.getId(), new BigDecimal("4.5"));
        avaliacaoService.avaliar(u2.getId(), obra.getId(), new BigDecimal("3.5"));

        ObraAudiovisualResponse detalhada = service.buscarPorId(obra.getId());
        assertEquals(new BigDecimal("4.00"), detalhada.mediaAvaliacoes());
        assertEquals(2L, detalhada.totalAvaliacoes());

        ObraAudiovisualResponse daLista = service.listarTodas().stream()
                .filter(o -> o.id().equals(obra.getId()))
                .findFirst()
                .orElseThrow();
        assertEquals(new BigDecimal("4.00"), daLista.mediaAvaliacoes());
        assertEquals(2L, daLista.totalAvaliacoes());
    }

    @Test
    void deveExcluirObra() {
        ObraAudiovisual obra = salvarObra("Excluir");
        service.excluir(obra.getId());
        obraRepository.flush();
        assertFalse(obraRepository.existsById(obra.getId()));
    }
}
