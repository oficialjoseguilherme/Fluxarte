package br.labprog.fluxarte.model.repository;

import br.labprog.fluxarte.dto.response.ObraBombandoResponse;
import br.labprog.fluxarte.model.HistoricoVisualizacao;
import br.labprog.fluxarte.model.MidiaStreaming;
import br.labprog.fluxarte.model.ObraAudiovisual;
import br.labprog.fluxarte.model.Usuario;
import br.labprog.fluxarte.model.enums.StatusAprovacao;
import br.labprog.fluxarte.model.enums.TipoMidia;
import br.labprog.fluxarte.repository.HistoricoVisualizacaoRepository;
import br.labprog.fluxarte.repository.MidiaStreamingRepository;
import br.labprog.fluxarte.repository.ObraAudiovisualRepository;
import br.labprog.fluxarte.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class HistoricoVisualizacaoRepositoryTest extends AbstractRepositoryTest {

    @Autowired HistoricoVisualizacaoRepository repository;
    @Autowired UsuarioRepository usuarioRepository;
    @Autowired ObraAudiovisualRepository obraRepository;
    @Autowired MidiaStreamingRepository midiaRepository;

    @Test
    void deveSalvarCamposERetornarHistoricoMaisRecentePrimeiro() {
        Usuario usuario = usuarioRepository.save(ModelFixtures.usuario("historico@teste.com"));
        ObraAudiovisual obra = obraRepository.save(ModelFixtures.obra("Obra histórica"));
        MidiaStreaming midia = midiaRepository.save(ModelFixtures.midia(obra, TipoMidia.PRINCIPAL));
        HistoricoVisualizacao antigo = historico(usuario, obra, midia,
                LocalDateTime.of(2026, 9, 10, 10, 0), false);
        HistoricoVisualizacao recente = historico(usuario, obra, midia,
                LocalDateTime.of(2026, 9, 18, 10, 0), true);
        repository.saveAllAndFlush(java.util.List.of(antigo, recente));
        entityManager.createQuery("update HistoricoVisualizacao e set e.dataVisualizacao = :momento where e.id in (:primeiro, :segundo)")
                .setParameter("momento", java.time.LocalDateTime.of(2026, 9, 18, 10, 0))
                .setParameter("primeiro", antigo.getId())
                .setParameter("segundo", recente.getId())
                .executeUpdate();
        flushAndClear();

        var historicos = repository.findByUsuarioIdOrderByDataVisualizacaoDescIdDesc(usuario.getId());
        assertEquals(2, historicos.size());
        assertEquals(recente.getId(), historicos.get(0).getId());
        assertTrue(historicos.get(0).getConcluido());
        assertEquals(600, historicos.get(0).getTempoAssistidoSegundos());
        assertEquals(midia.getId(), historicos.get(0).getMidia().getId());
    }

    @Test
    void deveOrdenarRankingPorEspectadoresUnicosComDesempatesEJanelaDeExibicao() {
        LocalDateTime agora = LocalDateTime.of(2026, 11, 1, 12, 0);
        LocalDateTime inicio = agora.minusDays(30);
        Usuario primeiro = usuarioRepository.save(ModelFixtures.usuario("primeiro@teste.com"));
        Usuario segundo = usuarioRepository.save(ModelFixtures.usuario("segundo@teste.com"));
        ObraAudiovisual lider = ModelFixtures.obra("Líder");
        ObraAudiovisual repetida = ModelFixtures.obra("Repetida");
        ObraAudiovisual empate = ModelFixtures.obra("Empate");
        ObraAudiovisual recente = ModelFixtures.obra("Recente");
        ObraAudiovisual antiga = ModelFixtures.obra("Fora do período");
        ObraAudiovisual futura = ModelFixtures.obra("Visualização futura");
        ObraAudiovisual encerrada = ModelFixtures.obra("Exibição encerrada");
        encerrada.setDataFimExibicao(agora.minusSeconds(1));
        ObraAudiovisual estreiaFutura = ModelFixtures.obra("Estreia futura");
        estreiaFutura.setDataInicioExibicao(agora.plusSeconds(1));
        ObraAudiovisual pendente = ModelFixtures.obra("Pendente");
        pendente.setStatusAprovacao(StatusAprovacao.PENDENTE);
        ObraAudiovisual indisponivel = ModelFixtures.obra("Indisponível");
        indisponivel.setDisponivel(false);

        registrarVisualizacoes(lider, primeiro, inicio);
        registrarVisualizacoes(lider, segundo, inicio.plusDays(1));
        registrarVisualizacoes(repetida, primeiro, agora.minusDays(1), agora.minusDays(2), agora.minusDays(3));
        registrarVisualizacoes(empate, primeiro, agora.minusDays(1));
        registrarVisualizacoes(recente, primeiro, agora);
        registrarVisualizacoes(antiga, primeiro, inicio.minusSeconds(1));
        registrarVisualizacoes(futura, primeiro, agora.plusSeconds(1));
        registrarVisualizacoes(encerrada, primeiro, agora);
        registrarVisualizacoes(estreiaFutura, primeiro, agora);
        registrarVisualizacoes(pendente, primeiro, agora);
        registrarVisualizacoes(indisponivel, primeiro, agora);
        flushAndClear();

        assertEquals(List.of(
                new ObraBombandoResponse(lider.getId(), 2),
                new ObraBombandoResponse(recente.getId(), 1),
                new ObraBombandoResponse(empate.getId(), 1),
                new ObraBombandoResponse(repetida.getId(), 1)),
                repository.listarBombando(inicio, agora, PageRequest.of(0, 20)));
        assertEquals(List.of(new ObraBombandoResponse(lider.getId(), 2)),
                repository.listarBombando(inicio, agora, PageRequest.of(0, 1)));
    }

    private void registrarVisualizacoes(ObraAudiovisual obra, Usuario usuario, LocalDateTime... datas) {
        obraRepository.save(obra);
        MidiaStreaming midia = midiaRepository.save(ModelFixtures.midia(obra, TipoMidia.PRINCIPAL));
        for (LocalDateTime data : datas) {
            HistoricoVisualizacao registro = repository.saveAndFlush(historico(usuario, obra, midia, data, false));
            entityManager.createQuery("update HistoricoVisualizacao h set h.dataVisualizacao = :data where h.id = :id")
                    .setParameter("data", data)
                    .setParameter("id", registro.getId())
                    .executeUpdate();
        }
    }

    private HistoricoVisualizacao historico(Usuario usuario, ObraAudiovisual obra,
                                             MidiaStreaming midia, LocalDateTime data,
                                             boolean concluido) {
        return HistoricoVisualizacao.builder()
                .usuario(usuario)
                .obra(obra)
                .midia(midia)
                .dataVisualizacao(data)
                .tempoAssistidoSegundos(600)
                .concluido(concluido)
                .build();
    }
}
