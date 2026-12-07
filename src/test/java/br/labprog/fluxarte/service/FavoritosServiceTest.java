package br.labprog.fluxarte.service;

import br.labprog.fluxarte.dto.response.ObraAudiovisualResponse;
import br.labprog.fluxarte.exceptions.RecursoNaoEncontradoException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FavoritosServiceTest extends AbstractServiceTest {
    @Autowired private FavoritosService favoritos;
    @Autowired private ObraAudiovisualService obras;

    @Test
    void listaPertenceAContaEAdicaoERemocaoSaoIdempotentes() {
        var conta = salvarUsuario("favoritos@fluxarte.test").getId();
        var outraConta = salvarUsuario("outra-conta@fluxarte.test").getId();
        var segunda = salvarObra("Bacuri").getId();
        var primeira = salvarObra("Água").getId();

        favoritos.adicionar(conta, segunda);
        favoritos.adicionar(conta, primeira);
        favoritos.adicionar(conta, segunda);
        flushAndClear();
        assertThat(favoritos.listar(conta)).extracting(ObraAudiovisualResponse::id)
                .containsExactly(primeira, segunda);
        assertThat(favoritos.listar(outraConta)).isEmpty();

        favoritos.remover(conta, primeira);
        favoritos.remover(conta, primeira);
        flushAndClear();
        assertThat(favoritos.listar(conta)).extracting(ObraAudiovisualResponse::id)
                .containsExactly(segunda);
        assertThatThrownBy(() -> favoritos.adicionar(conta, Long.MAX_VALUE))
                .isInstanceOf(RecursoNaoEncontradoException.class);
    }

    @Test
    void excluirObraApagaSeusVinculos() {
        var conta = salvarUsuario("exclusao@fluxarte.test").getId();
        var obraId = salvarObra("Obra excluída").getId();
        favoritos.adicionar(conta, obraId);
        flushAndClear();

        obras.excluir(obraId);
        flushAndClear();

        assertThat(favoritos.listar(conta)).isEmpty();
        assertThat(obraRepository.findById(obraId)).isEmpty();
    }

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void adicoesSimultaneasNaoDuplicamObra() throws Exception {
        var conta = salvarUsuario(UUID.randomUUID() + "@fluxarte.test").getId();
        var obraId = salvarObra("Obra concorrente").getId();
        var iniciar = new CountDownLatch(1);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var primeira = executor.submit(() -> {
                iniciar.await();
                favoritos.adicionar(conta, obraId);
                return null;
            });
            var segunda = executor.submit(() -> {
                iniciar.await();
                favoritos.adicionar(conta, obraId);
                return null;
            });
            iniciar.countDown();
            primeira.get(10, TimeUnit.SECONDS);
            segunda.get(10, TimeUnit.SECONDS);
            assertThat(favoritos.listar(conta)).extracting(ObraAudiovisualResponse::id)
                    .containsExactly(obraId);
        } finally {
            obras.excluir(obraId);
            usuarioRepository.deleteById(conta);
        }
    }
}
