package br.labprog.fluxarte.sincronizacao;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Varredura do Guarnice: descobre os ids que ainda nao temos, busca os dados deles,
 * converte e grava. Uma obra com problema vai para a lista de falhas e nao derruba as outras.
 */
@Service
public class SincronizadorGuarnice {

    private static final Logger log = LoggerFactory.getLogger(SincronizadorGuarnice.class);

    private final GuarniceClient cliente;
    private final LeitorGuarnice leitor;
    private final RepositorioGuarnice repositorio;
    private final Set<Long> idsIgnorados;
    private final int tamanhoLote;
    private final int maxPorExecucao;
    private final AtomicBoolean emExecucao = new AtomicBoolean(false);

    public SincronizadorGuarnice(
            GuarniceClient cliente,
            LeitorGuarnice leitor,
            RepositorioGuarnice repositorio,
            @Value("${fluxarte.sincronizacao.ids-ignorados:2510}") List<Long> idsIgnorados,
            @Value("${fluxarte.sincronizacao.tamanho-lote:50}") int tamanhoLote,
            @Value("${fluxarte.sincronizacao.max-por-execucao:500}") int maxPorExecucao) {
        this.cliente = cliente;
        this.leitor = leitor;
        this.repositorio = repositorio;
        this.idsIgnorados = Set.copyOf(idsIgnorados);
        this.tamanhoLote = Math.max(1, tamanhoLote);
        this.maxPorExecucao = Math.max(1, maxPorExecucao);
    }

    /** Indica se ja ha uma varredura em andamento (o endpoint responde 409 nesse caso). */
    public boolean emExecucao() {
        return emExecucao.get();
    }

    /**
     * @param simular   executa tudo no banco e desfaz no fim
     * @param idsForcados so vale com simular=true: processa estes ids mesmo que ja existam (teste)
     */
    public ResultadoSincronizacao sincronizar(boolean simular, Set<Long> idsForcados) {
        if (idsForcados != null && !idsForcados.isEmpty() && !simular) {
            throw new IllegalArgumentException("Ids forcados so podem ser usados com simular=true");
        }
        if (!emExecucao.compareAndSet(false, true)) {
            throw new IllegalStateException("Ja existe uma varredura em andamento");
        }
        try {
            return executar(simular, idsForcados == null ? Set.of() : idsForcados);
        } finally {
            emExecucao.set(false);
        }
    }

    private ResultadoSincronizacao executar(boolean simular, Set<Long> idsForcados) {
        List<String> falhas = new ArrayList<>();
        List<String> avisos = new ArrayList<>();

        Set<Long> remotos = new LinkedHashSet<>(leitor.lerIds(cliente.listarIdsJson()));
        Set<Long> existentes = repositorio.idsJaImportados();

        int ignorados = (int) remotos.stream().filter(idsIgnorados::contains).count();
        int jaImportados = (int) remotos.stream()
                .filter(id -> !idsIgnorados.contains(id) && existentes.contains(id)).count();

        Set<Long> alvo = new TreeSet<>();
        if (idsForcados.isEmpty()) {
            for (Long id : remotos) {
                if (!idsIgnorados.contains(id) && !existentes.contains(id)) {
                    alvo.add(id);
                }
            }
        } else {
            alvo.addAll(idsForcados);
        }

        int novos = alvo.size();
        List<Long> ordenados = new ArrayList<>(alvo);
        int restantes = Math.max(0, ordenados.size() - maxPorExecucao);
        if (restantes > 0) {
            avisos.add(restantes + " id(s) ficaram para a proxima execucao (limite de " + maxPorExecucao + ")");
            ordenados = ordenados.subList(0, maxPorExecucao);
        }

        int importados = 0;
        for (int inicio = 0; inicio < ordenados.size(); inicio += tamanhoLote) {
            List<Long> lote = ordenados.subList(inicio, Math.min(inicio + tamanhoLote, ordenados.size()));
            importados += processarLote(lote, simular, falhas, avisos);
        }

        ResultadoSincronizacao resultado = new ResultadoSincronizacao(simular, remotos.size(), ignorados,
                jaImportados, novos, importados, restantes, List.copyOf(falhas), List.copyOf(avisos));
        log.info("Varredura do Guarnice{}: {} ids no Guarnice, {} ignorados, {} ja importados, {} novos, {} importados, {} falhas",
                simular ? " (simulada)" : "", resultado.idsNoGuarnice(), ignorados, jaImportados, novos,
                importados, falhas.size());
        return resultado;
    }

    private int processarLote(List<Long> lote, boolean simular, List<String> falhas, List<String> avisos) {
        List<Map<String, Object>> obras;
        try {
            obras = leitor.lerObras(cliente.buscarPorIdsJson(lote));
        } catch (GuarniceException e) {
            falhas.add("lote " + lote + ": " + e.getMessage());
            log.warn("Falha ao buscar o lote {}: {}", lote, e.getMessage());
            return 0;
        }

        Set<Long> recebidos = new LinkedHashSet<>();
        int importados = 0;
        for (Map<String, Object> registro : obras) {
            Object id = registro == null ? null : registro.get("id");
            String rotulo = "obra " + id;
            try {
                FilmeGuarnice filme = FilmeGuarnice.de(registro);
                recebidos.add(filme.idExterno());
                if (!lote.contains(filme.idExterno())) {
                    avisos.add(rotulo + " veio na resposta sem ter sido pedida; ignorada");
                    continue;
                }
                if (filme.classificacao() == null) {
                    falhas.add(rotulo + ": classificacao indicativa desconhecida ("
                            + registro.get("classificacaoIndicativa") + ")");
                    continue;
                }
                if (filme.embedFilme() == null) {
                    avisos.add(rotulo + ": sem link de video reconhecido; importada sem midia principal");
                }
                repositorio.importar(filme, simular);
                importados++;
            } catch (RuntimeException e) {
                falhas.add(rotulo + ": " + e.getMessage());
                log.warn("Falha ao importar {}: {}", rotulo, e.getMessage(), e);
            }
        }
        for (Long pedido : lote) {
            if (!recebidos.contains(pedido)) {
                avisos.add("obra " + pedido + ": o Guarnice nao devolveu dados");
            }
        }
        return importados;
    }
}