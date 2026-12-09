package br.labprog.fluxarte.service;

import br.labprog.fluxarte.dto.request.DecisaoAprovacaoRequest;
import br.labprog.fluxarte.dto.request.ObraAudiovisualRequest;
import br.labprog.fluxarte.dto.request.SolicitacaoProdutorRequest;
import br.labprog.fluxarte.dto.response.ObraAudiovisualResponse;
import br.labprog.fluxarte.dto.response.SolicitacaoProdutorResponse;
import br.labprog.fluxarte.exceptions.ConflitoException;
import br.labprog.fluxarte.exceptions.RegraNegocioException;
import br.labprog.fluxarte.model.ObraAudiovisual;
import br.labprog.fluxarte.model.Usuario;
import br.labprog.fluxarte.model.enums.ClassificacaoIndicativa;
import br.labprog.fluxarte.model.enums.StatusAprovacao;
import br.labprog.fluxarte.model.enums.StatusObra;
import br.labprog.fluxarte.model.enums.TipoUsuario;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AprovacaoServiceTest extends AbstractServiceTest {

    @Autowired private AprovacaoService aprovacaoService;
    @Autowired private ObraAudiovisualService obraService;

    @Test
    void espectadorDeveSolicitarVirarProdutorEBloquearDuplicidade() {
        Usuario espectador = salvarUsuario("espectador.sol@fluxarte.com");

        SolicitacaoProdutorResponse criada = aprovacaoService.solicitarVirarProdutor(
                espectador.getId(), new SolicitacaoProdutorRequest("Tenho 3 curtas autorais"));

        assertNotNull(criada.id());
        assertEquals(StatusAprovacao.PENDENTE, criada.status());
        assertEquals("Tenho 3 curtas autorais", criada.justificativa());
        assertEquals(espectador.getId(), criada.usuarioId());

        SolicitacaoProdutorResponse minha = aprovacaoService.buscarMinhaSolicitacao(espectador.getId());
        assertEquals(criada.id(), minha.id());

        assertThrows(ConflitoException.class, () -> aprovacaoService.solicitarVirarProdutor(
                espectador.getId(), new SolicitacaoProdutorRequest("Tentativa duplicada")));
    }

    @Test
    void produtorOuAdminNaoPodemSolicitarVirarProdutor() {
        Usuario produtor = salvarUsuario("ja.produtor@fluxarte.com");
        produtor.setTipoUsuario(TipoUsuario.PRODUTOR);
        usuarioRepository.saveAndFlush(produtor);

        Usuario admin = salvarUsuario("ja.admin@fluxarte.com");
        admin.setTipoUsuario(TipoUsuario.ADMIN);
        usuarioRepository.saveAndFlush(admin);

        assertThrows(RegraNegocioException.class, () -> aprovacaoService.solicitarVirarProdutor(
                produtor.getId(), new SolicitacaoProdutorRequest("Ja sou produtor")));
        assertThrows(RegraNegocioException.class, () -> aprovacaoService.solicitarVirarProdutor(
                admin.getId(), new SolicitacaoProdutorRequest("Ja sou admin")));
    }

    @Test
    void adminDeveAprovarProdutorEPromoverTipoUsuario() {
        Usuario espectador = salvarUsuario("promover@fluxarte.com");
        Usuario admin = salvarUsuario("admin.aprova@fluxarte.com");
        admin.setTipoUsuario(TipoUsuario.ADMIN);
        usuarioRepository.saveAndFlush(admin);

        SolicitacaoProdutorResponse solicitacao = aprovacaoService.solicitarVirarProdutor(
                espectador.getId(), new SolicitacaoProdutorRequest("Portfolio independente"));

        List<SolicitacaoProdutorResponse> pendentes = aprovacaoService.listarSolicitacoesProdutor(StatusAprovacao.PENDENTE);
        assertTrue(pendentes.stream().anyMatch(s -> s.id().equals(solicitacao.id())));

        SolicitacaoProdutorResponse aprovada = aprovacaoService.aprovarProdutor(solicitacao.id(), admin.getId());

        assertEquals(StatusAprovacao.APROVADO, aprovada.status());
        assertEquals(admin.getId(), aprovada.avaliadoPorId());
        assertNotNull(aprovada.avaliadoEm());

        Usuario atualizado = usuarioRepository.findById(espectador.getId()).orElseThrow();
        assertEquals(TipoUsuario.PRODUTOR, atualizado.getTipoUsuario());

        assertThrows(RegraNegocioException.class, () -> aprovacaoService.aprovarProdutor(solicitacao.id(), admin.getId()));
    }

    @Test
    void adminDeveRejeitarProdutorComMotivoObrigatorio() {
        Usuario espectador = salvarUsuario("rejeitar@fluxarte.com");
        Usuario admin = salvarUsuario("admin.rejeita@fluxarte.com");
        admin.setTipoUsuario(TipoUsuario.ADMIN);
        usuarioRepository.saveAndFlush(admin);

        SolicitacaoProdutorResponse solicitacao = aprovacaoService.solicitarVirarProdutor(
                espectador.getId(), new SolicitacaoProdutorRequest("Quero publicar"));

        assertThrows(RegraNegocioException.class, () -> aprovacaoService.rejeitarProdutor(
                solicitacao.id(), admin.getId(), new DecisaoAprovacaoRequest("   ")));

        SolicitacaoProdutorResponse rejeitada = aprovacaoService.rejeitarProdutor(
                solicitacao.id(), admin.getId(), new DecisaoAprovacaoRequest("Falta comprovacao de autoria"));

        assertEquals(StatusAprovacao.REJEITADO, rejeitada.status());
        assertEquals("Falta comprovacao de autoria", rejeitada.motivoRejeicao());
        assertEquals(admin.getId(), rejeitada.avaliadoPorId());
        assertNotNull(rejeitada.avaliadoEm());

        Usuario mantido = usuarioRepository.findById(espectador.getId()).orElseThrow();
        assertEquals(TipoUsuario.ESPECTADOR, mantido.getTipoUsuario());
    }

    @Test
    void obraDeProdutorNascePendenteEEntraNoCatalogoAposAprovacao() {
        Usuario produtor = salvarUsuario("produtor.obra@fluxarte.com");
        produtor.setTipoUsuario(TipoUsuario.PRODUTOR);
        usuarioRepository.saveAndFlush(produtor);

        Usuario admin = salvarUsuario("admin.obra@fluxarte.com");
        admin.setTipoUsuario(TipoUsuario.ADMIN);
        usuarioRepository.saveAndFlush(admin);

        ObraAudiovisualRequest request = new ObraAudiovisualRequest(
                "Curta Independente",
                "Curta Independente",
                "Diretora Produtora",
                "Sinopse autoral",
                2025,
                "pt-BR",
                null,
                null,
                true,
                StatusObra.ATIVO,
                null,
                null,
                ClassificacaoIndicativa.LIVRE,
                null
        );

        ObraAudiovisualResponse criada = obraService.cadastrar(request, produtor.getId());
        assertEquals(StatusAprovacao.PENDENTE, criada.statusAprovacao());
        assertFalse(criada.exibivel());
        assertNull(criada.dataEntradaCatalogo());

        ObraAudiovisual entidade = obraService.buscarEntidadePorId(criada.id());
        assertFalse(entidade.getDisponivel());
        assertEquals(produtor.getId(), entidade.getProdutor().getId());

        assertTrue(obraService.listarTodas().stream().noneMatch(o -> o.id().equals(criada.id())));
        assertTrue(obraService.listarDisponiveis().stream().noneMatch(o -> o.id().equals(criada.id())));
        assertTrue(obraService.buscarPorTitulo("Curta Independente").isEmpty());
        assertTrue(aprovacaoService.listarObrasPorStatusAprovacao(StatusAprovacao.PENDENTE)
                .stream().anyMatch(o -> o.id().equals(criada.id())));

        ObraAudiovisualResponse aprovada = aprovacaoService.aprovarObra(criada.id(), admin.getId());
        assertEquals(StatusAprovacao.APROVADO, aprovada.statusAprovacao());
        assertTrue(aprovada.exibivel());

        ObraAudiovisual entidadeAprovada = obraService.buscarEntidadePorId(criada.id());
        assertTrue(entidadeAprovada.getDisponivel());
        assertEquals(StatusObra.ATIVO, entidadeAprovada.getStatus());
        assertEquals(admin.getId(), entidadeAprovada.getAvaliadoPor().getId());
        assertNotNull(entidadeAprovada.getAvaliadoEm());
        assertEquals(entidadeAprovada.getAvaliadoEm(), aprovada.dataEntradaCatalogo());
        assertEquals(aprovada.dataEntradaCatalogo(), aprovacaoService.aprovarObra(criada.id(), admin.getId()).dataEntradaCatalogo());
        assertTrue(obraService.listarTodas().stream().anyMatch(o -> o.id().equals(criada.id())
                && o.dataEntradaCatalogo().equals(aprovada.dataEntradaCatalogo())));
        assertNull(entidadeAprovada.getMotivoRejeicao());

        assertTrue(obraService.listarTodas().stream().anyMatch(o -> o.id().equals(criada.id())));
        assertTrue(obraService.listarDisponiveis().stream().anyMatch(o -> o.id().equals(criada.id())));
    }

    @Test
    void adminDeveRejeitarObraComMotivoObrigatorioEManterForaDoCatalogo() {
        Usuario produtor = salvarUsuario("produtor.rejeita@fluxarte.com");
        produtor.setTipoUsuario(TipoUsuario.PRODUTOR);
        usuarioRepository.saveAndFlush(produtor);

        Usuario admin = salvarUsuario("admin.rejeita.obra@fluxarte.com");
        admin.setTipoUsuario(TipoUsuario.ADMIN);
        usuarioRepository.saveAndFlush(admin);

        ObraAudiovisualRequest request = new ObraAudiovisualRequest(
                "Obra Rejeitada",
                "Obra Rejeitada",
                "Diretor X",
                "Sinopse",
                2025,
                "pt-BR",
                null,
                null,
                true,
                StatusObra.ATIVO,
                null,
                null,
                ClassificacaoIndicativa.LIVRE,
                null
        );

        ObraAudiovisualResponse criada = obraService.cadastrar(request, produtor.getId());

        assertThrows(RegraNegocioException.class, () -> aprovacaoService.rejeitarObra(
                criada.id(), admin.getId(), new DecisaoAprovacaoRequest("")));

        ObraAudiovisualResponse rejeitada = aprovacaoService.rejeitarObra(
                criada.id(), admin.getId(), new DecisaoAprovacaoRequest("Audio fora do padrao"));

        assertEquals(StatusAprovacao.REJEITADO, rejeitada.statusAprovacao());
        assertFalse(rejeitada.exibivel());

        ObraAudiovisual entidade = obraService.buscarEntidadePorId(criada.id());
        assertFalse(entidade.getDisponivel());
        assertEquals("Audio fora do padrao", entidade.getMotivoRejeicao());
        assertEquals(admin.getId(), entidade.getAvaliadoPor().getId());
        assertNotNull(entidade.getAvaliadoEm());

        assertTrue(obraService.listarTodas().stream().noneMatch(o -> o.id().equals(criada.id())));
    }

    @Test
    void obraDeAdminNasceAprovada() {
        Usuario admin = salvarUsuario("admin.cria.obra@fluxarte.com");
        admin.setTipoUsuario(TipoUsuario.ADMIN);
        usuarioRepository.saveAndFlush(admin);

        ObraAudiovisualRequest request = new ObraAudiovisualRequest(
                "Obra Oficial Admin",
                "Obra Oficial Admin",
                "Curadoria",
                "Sinopse oficial",
                2025,
                "pt-BR",
                null,
                null,
                true,
                StatusObra.ATIVO,
                null,
                null,
                ClassificacaoIndicativa.LIVRE,
                null
        );

        ObraAudiovisualResponse criada = obraService.cadastrar(request, admin.getId());
        assertEquals(StatusAprovacao.APROVADO, criada.statusAprovacao());
        assertTrue(obraService.listarTodas().stream().anyMatch(o -> o.id().equals(criada.id())));
    }
}
