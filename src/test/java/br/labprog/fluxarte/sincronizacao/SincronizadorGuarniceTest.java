package br.labprog.fluxarte.sincronizacao;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SincronizadorGuarniceTest {

    /** Cliente falso: devolve ids fixos e, no POST, uma obra valida para cada id pedido. */
    static class ClienteFalso extends GuarniceClient {
        final String idsJson;
        final List<List<Long>> lotesPedidos = new ArrayList<>();
        final Set<Long> semDados = new HashSet<>();
        final Set<Long> classificacaoRuim = new HashSet<>();
        boolean falharNoPost;

        ClienteFalso(String idsJson) {
            super("http://localhost:1");
            this.idsJson = idsJson;
        }

        @Override
        public String listarIdsJson() {
            return idsJson;
        }

        @Override
        public String buscarPorIdsJson(List<Long> ids) {
            lotesPedidos.add(List.copyOf(ids));
            if (falharNoPost) {
                throw new GuarniceException("Guarnice respondeu com status 500");
            }
            return ids.stream().filter(id -> !semDados.contains(id)).map(id -> """
                    {"id":%d,"titulo":"Obra %d","classificacaoIndicativa":"%s","genero":"Ficção",
                     "duracao":"07min","uf":"MA","statusPublicacao":"PUBLICO","exibirEmCinemateca":true,
                     "linkVideoFilme":"https://dados-guarnice.ufma.br/public/player?videoId=%d",
                     "categorias":[],"sessoes":[]}""".formatted(id, id,
                            classificacaoRuim.contains(id) ? "XX" : "AL", id))
                    .collect(Collectors.joining(",", "[", "]"));
        }
    }

    static class RepositorioFalso implements RepositorioGuarnice {
        final Set<Long> existentes = new HashSet<>();
        final List<Long> importados = new ArrayList<>();
        final Set<Long> queFalham = new HashSet<>();
        Boolean ultimaSimulacao;

        @Override
        public Set<Long> idsJaImportados() {
            return existentes;
        }

        @Override
        public Long importar(FilmeGuarnice filme, boolean simular) {
            ultimaSimulacao = simular;
            if (queFalham.contains(filme.idExterno())) {
                throw new IllegalStateException("erro de banco");
            }
            importados.add(filme.idExterno());
            return filme.idExterno();
        }
    }

    private final LeitorGuarnice leitor = new LeitorGuarnice(JsonMapper.builder().build());

    private SincronizadorGuarnice criar(ClienteFalso cliente, RepositorioFalso repo, int lote, int maximo) {
        return new SincronizadorGuarnice(cliente, leitor, repo, List.of(2510L), lote, maximo);
    }

    @Test
    void importaSomenteOsIdsNovosEIgnoraAObraDeTeste() {
        ClienteFalso cliente = new ClienteFalso("[1,2,3,2510,4]");
        RepositorioFalso repo = new RepositorioFalso();
        repo.existentes.addAll(Set.of(1L, 2L));

        ResultadoSincronizacao r = criar(cliente, repo, 50, 500).sincronizar(false, Set.of());

        assertThat(repo.importados).containsExactly(3L, 4L);
        assertThat(cliente.lotesPedidos).containsExactly(List.of(3L, 4L));
        assertThat(r.idsNoGuarnice()).isEqualTo(5);
        assertThat(r.ignorados()).isEqualTo(1);
        assertThat(r.jaImportados()).isEqualTo(2);
        assertThat(r.novos()).isEqualTo(2);
        assertThat(r.importados()).isEqualTo(2);
        assertThat(r.falhas()).isEmpty();
        assertThat(repo.ultimaSimulacao).isFalse();
    }

    @Test
    void semIdsNovosNaoFazRequisicaoPorIds() {
        ClienteFalso cliente = new ClienteFalso("[1,2510]");
        RepositorioFalso repo = new RepositorioFalso();
        repo.existentes.add(1L);

        ResultadoSincronizacao r = criar(cliente, repo, 50, 500).sincronizar(false, Set.of());

        assertThat(cliente.lotesPedidos).isEmpty();
        assertThat(r.novos()).isZero();
        assertThat(r.importados()).isZero();
    }

    @Test
    void falhaEmUmaObraNaoDerrubaAsOutras() {
        ClienteFalso cliente = new ClienteFalso("[10,11,12]");
        RepositorioFalso repo = new RepositorioFalso();
        repo.queFalham.add(11L);

        ResultadoSincronizacao r = criar(cliente, repo, 50, 500).sincronizar(false, Set.of());

        assertThat(repo.importados).containsExactly(10L, 12L);
        assertThat(r.importados()).isEqualTo(2);
        assertThat(r.falhas()).hasSize(1);
        assertThat(r.falhas().get(0)).contains("obra 11").contains("erro de banco");
    }

    @Test
    void classificacaoDesconhecidaViraFalhaSemGravar() {
        ClienteFalso cliente = new ClienteFalso("[20,21]");
        cliente.classificacaoRuim.add(20L);
        RepositorioFalso repo = new RepositorioFalso();

        ResultadoSincronizacao r = criar(cliente, repo, 50, 500).sincronizar(false, Set.of());

        assertThat(repo.importados).containsExactly(21L);
        assertThat(r.falhas()).hasSize(1);
        assertThat(r.falhas().get(0)).contains("obra 20").contains("XX");
    }

    @Test
    void idQueOGuarniceNaoDevolveViraAviso() {
        ClienteFalso cliente = new ClienteFalso("[30,31]");
        cliente.semDados.add(31L);
        RepositorioFalso repo = new RepositorioFalso();

        ResultadoSincronizacao r = criar(cliente, repo, 50, 500).sincronizar(false, Set.of());

        assertThat(repo.importados).containsExactly(30L);
        assertThat(String.join("|", r.avisos())).contains("obra 31");
    }

    @Test
    void dividePedidosEmLotes() {
        ClienteFalso cliente = new ClienteFalso("[1,2,3,4,5]");
        RepositorioFalso repo = new RepositorioFalso();

        criar(cliente, repo, 2, 500).sincronizar(false, Set.of());

        assertThat(cliente.lotesPedidos).containsExactly(List.of(1L, 2L), List.of(3L, 4L), List.of(5L));
        assertThat(repo.importados).containsExactly(1L, 2L, 3L, 4L, 5L);
    }

    @Test
    void respeitaOLimitePorExecucao() {
        ClienteFalso cliente = new ClienteFalso("[1,2,3,4,5]");
        RepositorioFalso repo = new RepositorioFalso();

        ResultadoSincronizacao r = criar(cliente, repo, 50, 3).sincronizar(false, Set.of());

        assertThat(repo.importados).containsExactly(1L, 2L, 3L);
        assertThat(r.novos()).isEqualTo(5);
        assertThat(r.restantes()).isEqualTo(2);
    }

    @Test
    void falhaNoLoteViraFalhaEContinua() {
        ClienteFalso cliente = new ClienteFalso("[1,2]");
        cliente.falharNoPost = true;
        RepositorioFalso repo = new RepositorioFalso();

        ResultadoSincronizacao r = criar(cliente, repo, 50, 500).sincronizar(false, Set.of());

        assertThat(repo.importados).isEmpty();
        assertThat(r.falhas()).hasSize(1);
        assertThat(r.falhas().get(0)).contains("lote").contains("500");
    }

    @Test
    void simulacaoPodeForcarIdsQueJaExistem() {
        ClienteFalso cliente = new ClienteFalso("[1,2]");
        RepositorioFalso repo = new RepositorioFalso();
        repo.existentes.addAll(Set.of(1L, 2L));

        ResultadoSincronizacao r = criar(cliente, repo, 50, 500).sincronizar(true, Set.of(2L));

        assertThat(r.simulado()).isTrue();
        assertThat(repo.importados).containsExactly(2L);
        assertThat(repo.ultimaSimulacao).isTrue();
    }

    @Test
    void idsForcadosSemSimularSaoRecusados() {
        ClienteFalso cliente = new ClienteFalso("[1]");
        RepositorioFalso repo = new RepositorioFalso();

        assertThatThrownBy(() -> criar(cliente, repo, 50, 500).sincronizar(false, Set.of(1L)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(repo.importados).isEmpty();
    }

    @Test
    void respostaDeIdsInvalidaPropagaGuarniceException() {
        ClienteFalso cliente = new ClienteFalso("nao e json");
        RepositorioFalso repo = new RepositorioFalso();

        assertThatThrownBy(() -> criar(cliente, repo, 50, 500).sincronizar(false, Set.of()))
                .isInstanceOf(GuarniceException.class);
    }
}