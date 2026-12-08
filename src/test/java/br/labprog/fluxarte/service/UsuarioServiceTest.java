package br.labprog.fluxarte.service;

import br.labprog.fluxarte.dto.request.UsuarioCadastroRequest;
import br.labprog.fluxarte.dto.response.UsuarioResponse;
import br.labprog.fluxarte.model.GeneroObra;
import br.labprog.fluxarte.model.ObraAudiovisual;
import br.labprog.fluxarte.model.Recomendacao;
import br.labprog.fluxarte.model.Usuario;
import br.labprog.fluxarte.model.enums.AlgoritmoRecomendacao;
import br.labprog.fluxarte.model.enums.NomeGenero;
import br.labprog.fluxarte.model.enums.StatusAprovacao;
import br.labprog.fluxarte.model.enums.TipoUsuario;
import br.labprog.fluxarte.repository.GeneroObraRepository;
import br.labprog.fluxarte.repository.RecomendacaoRepository;
import br.labprog.fluxarte.repository.SolicitacaoProdutorRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import br.labprog.fluxarte.exceptions.ConflitoException;
import br.labprog.fluxarte.exceptions.RecursoNaoEncontradoException;
import br.labprog.fluxarte.exceptions.RegraNegocioException;

import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class UsuarioServiceTest extends AbstractServiceTest {

    @Autowired UsuarioService service;
    @Autowired PasswordEncoder passwordEncoder;
    @Autowired GeneroObraRepository generoRepository;
    @Autowired RecomendacaoRepository recomendacaoRepository;
    @Autowired SolicitacaoProdutorRepository solicitacaoProdutorRepository;
    @Autowired AuthService authService;

    @Test
    void deveCadastrarUsuarioComSenhaCodificadaEValoresPadrao() {
        UsuarioCadastroRequest request = new UsuarioCadastroRequest(
                "Ana", "ana@teste.com", "segredo", LocalDate.of(2000, 5, 10), null, false);
        UsuarioResponse salvo = service.cadastrar(request);
        flushAndClear();

        Usuario recuperado = usuarioRepository.findById(salvo.id()).orElseThrow();
        assertEquals("Ana", recuperado.getNome());
        assertEquals("Ana", recuperado.getNomeExibicao());
        assertTrue(passwordEncoder.matches("segredo", recuperado.getSenhaHash()));
        assertNotEquals("segredo", recuperado.getSenhaHash());
        assertEquals(TipoUsuario.ESPECTADOR, recuperado.getTipoUsuario());
        assertTrue(recuperado.getAtivo());
        assertFalse(recuperado.getAceitaConteudoAdulto());
    }

    @Test
    void deveCadastrarViaDtoComSucesso() {
        UsuarioCadastroRequest request = new UsuarioCadastroRequest(
                "Carlos", "carlos@teste.com", "senhaForte123",
                LocalDate.of(1995, 3, 15), "Carlinhos", true);

        UsuarioResponse response = service.cadastrar(request);
        flushAndClear();

        assertNotNull(response.id());
        assertEquals("Carlos", response.nome());
        assertEquals("carlos@teste.com", response.email());
        assertEquals("Carlinhos", response.nomeExibicao());
        assertTrue(response.aceitaConteudoAdulto());
        assertTrue(response.ativo());
    }

    @Test
    void deveRejeitarEmailDuplicado() {
        UsuarioCadastroRequest request = new UsuarioCadastroRequest(
                "Ana", "duplicado@teste.com", "senha", LocalDate.of(2000, 1, 1), null, false);
        service.cadastrar(request);

        UsuarioCadastroRequest duplicado = new UsuarioCadastroRequest(
                "Outra", "duplicado@teste.com", "senha", LocalDate.of(2000, 1, 1), null, false);
        ConflitoException erro = assertThrows(ConflitoException.class,
                () -> service.cadastrar(duplicado));
        assertEquals("Ja existe um usuario cadastrado com esse email", erro.getMessage());
    }

    @Test
    void deveBuscarUsuarioOuInformarAusencia() {
        Usuario usuario = salvarUsuario("buscar@teste.com");

        assertEquals(usuario.getId(), service.buscarPorId(usuario.getId()).id());
        assertEquals(usuario.getId(), service.buscarEntidadePorId(usuario.getId()).getId());

        RecursoNaoEncontradoException erro = assertThrows(RecursoNaoEncontradoException.class,
                () -> service.buscarPorId(UUID.randomUUID()));
        assertEquals("Usuario nao encontrado", erro.getMessage());
    }

    @Test
    void deveAtualizarPerfilRetornandoResponse() {
        Usuario usuario = salvarUsuario("atualizar@teste.com");

        UsuarioResponse atualizado = service.atualizarPerfil(usuario.getId(), "Nome Modificado", true);
        flushAndClear();

        assertEquals("Nome Modificado", atualizado.nomeExibicao());
        assertTrue(atualizado.aceitaConteudoAdulto());
    }

    @Test
    void deveAtualizarCredenciaisERevogarRenovacaoDasSessoesAnteriores() {
        var usuario = service.cadastrar(new UsuarioCadastroRequest(
                "Conta", "conta@teste.com", "senha-antiga", LocalDate.of(2000, 1, 1), null, false));
        var sessao = authService.login(usuario.email(), "senha-antiga");

        service.alterarEmail(usuario.id(), "novo@teste.com", "senha-antiga");
        service.alterarSenha(usuario.id(), "senha-antiga", "senha-nova");
        flushAndClear();

        assertFalse(service.autenticar(usuario.email(), "senha-nova"));
        assertFalse(service.autenticar("novo@teste.com", "senha-antiga"));
        assertTrue(service.autenticar("novo@teste.com", "senha-nova"));
        assertThrows(org.springframework.security.authentication.BadCredentialsException.class,
                () -> authService.renovar(sessao.refreshToken()));
    }

    @Test
    void deveRecusarEmailDuplicadoESenhaAtualIncorreta() {
        var usuario = service.cadastrar(new UsuarioCadastroRequest(
                "Conta", "original@teste.com", "senha-atual", LocalDate.of(2000, 1, 1), null, false));
        salvarUsuario("ocupado@teste.com");

        assertThrows(RegraNegocioException.class,
                () -> service.alterarEmail(usuario.id(), "novo@teste.com", "senha-errada"));
        assertThrows(ConflitoException.class,
                () -> service.alterarEmail(usuario.id(), "ocupado@teste.com", "senha-atual"));
        assertThrows(RegraNegocioException.class,
                () -> service.alterarSenha(usuario.id(), "senha-errada", "senha-nova"));
        assertTrue(service.autenticar(usuario.email(), "senha-atual"));
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void deveManterPreferenciasSalvasSeUmaDasNovasObrasNaoExistir() {
        Usuario usuario = salvarUsuario("onboarding@teste.com");
        UUID usuarioId = usuario.getId();
        Set<Long> obras = Set.of(
                salvarObra("Obra de interesse 1").getId(),
                salvarObra("Obra de interesse 2").getId(),
                salvarObra("Obra de interesse 3").getId()
        );

        try {
            recomendacaoRepository.saveAndFlush(Recomendacao.builder()
                    .usuario(usuario)
                    .obra(obraRepository.getReferenceById(obras.iterator().next()))
                    .algoritmo(AlgoritmoRecomendacao.HISTORICO)
                    .score(1.0f)
                    .build());

            service.concluirOnboarding(usuarioId, "MA", Set.of(), obras);
            assertTrue(recomendacaoRepository.findByUsuarioIdOrderByScoreDesc(usuarioId).isEmpty());

            Set<Long> tentativa = Set.of(obras.iterator().next(), Long.MAX_VALUE - 1, Long.MAX_VALUE);

            assertThrows(RegraNegocioException.class,
                    () -> service.concluirOnboarding(usuarioId, "SP", Set.of(), tentativa));

            assertEquals("MA", service.buscarPorId(usuarioId).estado());
            assertEquals(obras, service.listarObrasInteresse(usuarioId));
        } finally {
            usuarioRepository.deleteById(usuarioId);
            obraRepository.deleteAllById(obras);
        }
    }

    @Test
    void deveGerarErroAoCadastrarSemNome() {
        UsuarioCadastroRequest semNome = new UsuarioCadastroRequest(
                null, "sem-nome@teste.com", "senha", LocalDate.of(2000, 1, 1), null, false);
        assertThrows(RegraNegocioException.class, () -> service.cadastrar(semNome));
    }

    @Test
    void deveGerarErroAoCadastrarSemEmail() {
        UsuarioCadastroRequest semEmail = new UsuarioCadastroRequest(
                "Sem email", null, "senha", LocalDate.of(2000, 1, 1), null, false);
        assertThrows(RegraNegocioException.class, () -> service.cadastrar(semEmail));
    }

    @Test
    void deveGerarErroAoCadastrarSemSenha() {
        UsuarioCadastroRequest semSenha = new UsuarioCadastroRequest(
                "Sem senha", "sem-senha@teste.com", null, LocalDate.of(2000, 1, 1), null, false);
        assertThrows(RegraNegocioException.class, () -> service.cadastrar(semSenha));
    }

    @Test
    void deveSepararObrasInteresseDeFavoritos() {
        Usuario usuario = salvarUsuario("separacao-interesse@teste.com");
        ObraAudiovisual favorito = salvarObra("Obra Favorita");
        ObraAudiovisual interesse = salvarObra("Obra Interesse");

        usuario.getFavoritos().add(favorito);
        usuarioRepository.saveAndFlush(usuario);

        Set<Long> salvas = service.atualizarObrasInteresse(usuario.getId(), Set.of(interesse.getId()));
        flushAndClear();

        assertEquals(Set.of(interesse.getId()), salvas);
        assertEquals(Set.of(interesse.getId()), service.listarObrasInteresse(usuario.getId()));

        Usuario recarregado = usuarioRepository.findById(usuario.getId()).orElseThrow();
        assertEquals(1, recarregado.getFavoritos().size());
        assertTrue(recarregado.getFavoritos().stream().anyMatch(o -> o.getId().equals(favorito.getId())));
        assertEquals(1, recarregado.getObrasInteresse().size());
        assertTrue(recarregado.getObrasInteresse().stream().anyMatch(o -> o.getId().equals(interesse.getId())));
    }

    @Test
    void deveInvalidarRecomendacoesAoAlterarEstadoGenerosOuObrasInteresse() {
        Usuario usuario = salvarUsuario("invalida-rec@teste.com");
        ObraAudiovisual obra = salvarObra("Obra Cache");
        generoRepository.saveAndFlush(GeneroObra.builder().nome(NomeGenero.DRAMA).build());

        recomendacaoRepository.saveAndFlush(Recomendacao.builder()
                .usuario(usuario).obra(obra).algoritmo(AlgoritmoRecomendacao.PREFERENCIA_GENERO).score(0.9f).build());
        service.atualizarPerfil(usuario.getId(), null, null, "SP");
        flushAndClear();
        assertTrue(recomendacaoRepository.findByUsuarioIdOrderByScoreDesc(usuario.getId()).isEmpty());

        Usuario u2 = usuarioRepository.findById(usuario.getId()).orElseThrow();
        ObraAudiovisual o2 = obraRepository.findById(obra.getId()).orElseThrow();
        recomendacaoRepository.saveAndFlush(Recomendacao.builder()
                .usuario(u2).obra(o2).algoritmo(AlgoritmoRecomendacao.PREFERENCIA_GENERO).score(0.9f).build());
        service.atualizarGenerosPreferidos(usuario.getId(), Set.of(NomeGenero.DRAMA));
        flushAndClear();
        assertTrue(recomendacaoRepository.findByUsuarioIdOrderByScoreDesc(usuario.getId()).isEmpty());

        Usuario u3 = usuarioRepository.findById(usuario.getId()).orElseThrow();
        ObraAudiovisual o3 = obraRepository.findById(obra.getId()).orElseThrow();
        recomendacaoRepository.saveAndFlush(Recomendacao.builder()
                .usuario(u3).obra(o3).algoritmo(AlgoritmoRecomendacao.OBRA_INTERESSE).score(0.9f).build());
        service.atualizarObrasInteresse(usuario.getId(), Set.of(obra.getId()));
        flushAndClear();
        assertTrue(recomendacaoRepository.findByUsuarioIdOrderByScoreDesc(usuario.getId()).isEmpty());
    }

    @Test
    void deveCadastrarProdutorComoEspectadorComSolicitacaoPendenteNaFila() {
        var authResp = service.cadastrarAuth(
                "Produtor Novo",
                "produtor.fila@teste.com",
                "senha123",
                LocalDate.of(1992, 8, 10),
                TipoUsuario.PRODUTOR
        );
        flushAndClear();

        assertEquals(TipoUsuario.ESPECTADOR, authResp.tipoUsuario());
        Usuario salvo = usuarioRepository.findById(authResp.id()).orElseThrow();
        assertEquals(TipoUsuario.ESPECTADOR, salvo.getTipoUsuario());

        var solicitacao = solicitacaoProdutorRepository.findFirstByUsuarioIdOrderBySolicitadoEmDesc(authResp.id())
                .orElseThrow();
        assertEquals(StatusAprovacao.PENDENTE, solicitacao.getStatus());
    }
}
