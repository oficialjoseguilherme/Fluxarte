package br.labprog.fluxarte.service;

import br.labprog.fluxarte.dto.response.AvaliacaoResumoResponse;
import br.labprog.fluxarte.exceptions.RecursoNaoEncontradoException;
import br.labprog.fluxarte.exceptions.RegraNegocioException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AvaliacaoServiceTest extends AbstractServiceTest {

    @Autowired
    private AvaliacaoService avaliacaoService;

    @ParameterizedTest
    @ValueSource(strings = {"0.0", "0.3", "5.5", "-0.5", "2.25", "4.75"})
    void avaliar_comNotaInvalida_deveLancarRegraNegocioException(String notaInvalida) {
        var usuarioId = salvarUsuario("nota-invalida-" + notaInvalida + "@fluxarte.test").getId();
        var obraId = salvarObra("Obra Nota Inválida").getId();

        assertThatThrownBy(() -> avaliacaoService.avaliar(usuarioId, obraId, new BigDecimal(notaInvalida)))
                .isInstanceOf(RegraNegocioException.class);
    }

    @Test
    void avaliar_comNotaNula_deveLancarRegraNegocioException() {
        var usuarioId = salvarUsuario("nota-nula@fluxarte.test").getId();
        var obraId = salvarObra("Obra Nota Nula").getId();

        assertThatThrownBy(() -> avaliacaoService.avaliar(usuarioId, obraId, null))
                .isInstanceOf(RegraNegocioException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0.5", "3.5", "5.0"})
    void avaliar_comNotasValidas_deveSalvarERetornarResumo(String notaValida) {
        var usuarioId = salvarUsuario("nota-valida-" + notaValida + "@fluxarte.test").getId();
        var obraId = salvarObra("Obra Nota Válida " + notaValida).getId();
        BigDecimal nota = new BigDecimal(notaValida);

        AvaliacaoResumoResponse resumo = avaliacaoService.avaliar(usuarioId, obraId, nota);
        flushAndClear();

        assertThat(resumo.total()).isEqualTo(1L);
        assertThat(resumo.media()).isEqualByComparingTo(nota);
        assertThat(resumo.minhaNota()).isEqualByComparingTo(nota);
    }

    @Test
    void avaliar_atualizarERemover_deveRecalcularMediaDinamica() {
        var usuario1 = salvarUsuario("avaliador1@fluxarte.test").getId();
        var usuario2 = salvarUsuario("avaliador2@fluxarte.test").getId();
        var usuario3 = salvarUsuario("avaliador3@fluxarte.test").getId();
        var obraId = salvarObra("Obra Média Dinâmica").getId();

        AvaliacaoResumoResponse inicial = avaliacaoService.obterResumo(obraId, null);
        assertThat(inicial.media()).isNull();
        assertThat(inicial.total()).isZero();
        assertThat(inicial.minhaNota()).isNull();

        avaliacaoService.avaliar(usuario1, obraId, new BigDecimal("1.0"));
        avaliacaoService.avaliar(usuario2, obraId, new BigDecimal("2.0"));
        AvaliacaoResumoResponse comTres = avaliacaoService.avaliar(usuario3, obraId, new BigDecimal("2.0"));

        assertThat(comTres.total()).isEqualTo(3L);
        assertThat(comTres.media()).isEqualByComparingTo(new BigDecimal("1.67"));
        assertThat(comTres.minhaNota()).isEqualByComparingTo(new BigDecimal("2.0"));

        AvaliacaoResumoResponse aposAtualizacao = avaliacaoService.avaliar(usuario1, obraId, new BigDecimal("5.0"));
        assertThat(aposAtualizacao.total()).isEqualTo(3L);
        assertThat(aposAtualizacao.media()).isEqualByComparingTo(new BigDecimal("3.00"));
        assertThat(aposAtualizacao.minhaNota()).isEqualByComparingTo(new BigDecimal("5.0"));

        AvaliacaoResumoResponse visitante = avaliacaoService.obterResumo(obraId, null);
        assertThat(visitante.total()).isEqualTo(3L);
        assertThat(visitante.media()).isEqualByComparingTo(new BigDecimal("3.00"));
        assertThat(visitante.minhaNota()).isNull();

        AvaliacaoResumoResponse aposRemocao = avaliacaoService.remover(usuario1, obraId);
        assertThat(aposRemocao.total()).isEqualTo(2L);
        assertThat(aposRemocao.media()).isEqualByComparingTo(new BigDecimal("2.00"));
        assertThat(aposRemocao.minhaNota()).isNull();

        avaliacaoService.remover(usuario2, obraId);
        AvaliacaoResumoResponse semAvaliacoes = avaliacaoService.remover(usuario3, obraId);
        assertThat(semAvaliacoes.total()).isZero();
        assertThat(semAvaliacoes.media()).isNull();
        assertThat(semAvaliacoes.minhaNota()).isNull();
    }

    @Test
    void operacoesComObraInexistente_devemLancarRecursoNaoEncontradoException() {
        var usuarioId = salvarUsuario("obra-inexistente@fluxarte.test").getId();
        Long obraInexistente = 999_999L;

        assertThatThrownBy(() -> avaliacaoService.obterResumo(obraInexistente, usuarioId))
                .isInstanceOf(RecursoNaoEncontradoException.class);
        assertThatThrownBy(() -> avaliacaoService.avaliar(usuarioId, obraInexistente, new BigDecimal("4.0")))
                .isInstanceOf(RecursoNaoEncontradoException.class);
        assertThatThrownBy(() -> avaliacaoService.remover(usuarioId, obraInexistente))
                .isInstanceOf(RecursoNaoEncontradoException.class);
    }

    @Test
    void obterResumosEmLote_deveRetornarMediasETotaisPorObra() {
        var usuario1 = salvarUsuario("lote1@fluxarte.test").getId();
        var usuario2 = salvarUsuario("lote2@fluxarte.test").getId();
        var obra1 = salvarObra("Obra Lote 1").getId();
        var obra2 = salvarObra("Obra Lote 2").getId();
        var obraSemNota = salvarObra("Obra Sem Nota").getId();

        avaliacaoService.avaliar(usuario1, obra1, new BigDecimal("3.5"));
        avaliacaoService.avaliar(usuario2, obra1, new BigDecimal("5.0"));
        avaliacaoService.avaliar(usuario1, obra2, new BigDecimal("0.5"));
        flushAndClear();

        assertThat(avaliacaoService.obterResumosEmLote(List.of())).isEmpty();
        assertThat(avaliacaoService.obterResumosEmLote(null)).isEmpty();

        Map<Long, AvaliacaoService.ResumoMediaObra> resumos =
                avaliacaoService.obterResumosEmLote(List.of(obra1, obra2, obraSemNota));

        assertThat(resumos).containsOnlyKeys(obra1, obra2);
        assertThat(resumos.get(obra1).media()).isEqualByComparingTo(new BigDecimal("4.25"));
        assertThat(resumos.get(obra1).total()).isEqualTo(2L);
        assertThat(resumos.get(obra2).media()).isEqualByComparingTo(new BigDecimal("0.50"));
        assertThat(resumos.get(obra2).total()).isEqualTo(1L);
    }
}
