package br.labprog.fluxarte.service;

import br.labprog.fluxarte.dto.response.PrateleiraResponse;
import br.labprog.fluxarte.dto.response.RecomendacaoHomeResponse;
import br.labprog.fluxarte.dto.response.RecomendacaoResponse;
import br.labprog.fluxarte.mapper.RecomendacaoMapper;
import br.labprog.fluxarte.model.GeneroObra;
import br.labprog.fluxarte.model.HistoricoVisualizacao;
import br.labprog.fluxarte.model.ObraAudiovisual;
import br.labprog.fluxarte.model.Recomendacao;
import br.labprog.fluxarte.model.Usuario;
import br.labprog.fluxarte.model.enums.AlgoritmoRecomendacao;
import br.labprog.fluxarte.model.enums.ClassificacaoIndicativa;
import br.labprog.fluxarte.model.enums.NomeGenero;
import br.labprog.fluxarte.model.enums.UnidadeFederativa;
import br.labprog.fluxarte.repository.RecomendacaoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.util.*;

@Service
@RequiredArgsConstructor
public class RecomendacaoService {

    private static final int MAX_RECOMENDACOES = 20;

    private final RecomendacaoRepository recomendacaoRepository;
    private final UsuarioService usuarioService;
    private final HistoricoVisualizacaoService historicoService;
    private final ObraAudiovisualService obraService;
    private final RecomendacaoMapper recomendacaoMapper;

    @Transactional
    public List<Recomendacao> gerarParaUsuario(UUID usuarioId) {
        Usuario usuario = usuarioService.buscarEntidadePorId(usuarioId);
        List<HistoricoVisualizacao> historico = historicoService.listarEntidadesPorUsuario(usuarioId);

        Map<Long, ObraAudiovisual> assistidas = new LinkedHashMap<>();
        for (HistoricoVisualizacao h : historico) {
            assistidas.putIfAbsent(h.getObra().getId(), h.getObra());
        }

        boolean temHistoricoReal = !assistidas.isEmpty();
        Map<Long, ObraAudiovisual> seedInteresse = new LinkedHashMap<>();
        if (usuario.getObrasInteresse() != null) {
            for (ObraAudiovisual obra : usuario.getObrasInteresse()) {
                seedInteresse.putIfAbsent(obra.getId(), obra);
            }
        }
        if (usuario.getFavoritos() != null) {
            for (ObraAudiovisual obra : usuario.getFavoritos()) {
                seedInteresse.putIfAbsent(obra.getId(), obra);
            }
        }
        Collection<ObraAudiovisual> baseHistoricoOuSeed = temHistoricoReal ? assistidas.values() : seedInteresse.values();

        Set<Long> idsIgnorar = new HashSet<>(assistidas.keySet());
        if (!temHistoricoReal) {
            idsIgnorar.addAll(seedInteresse.keySet());
        }

        List<ObraAudiovisual> candidatas = obraService.listarExibiveis().stream()
                .filter(obra -> !idsIgnorar.contains(obra.getId()))
                .filter(obra -> podeAssistir(usuario, obra))
                .toList();

        LocalDateTime agora = LocalDateTime.now();
        Map<Long, Recomendacao> melhores = new HashMap<>();

        porPreferenciaGenero(usuario, candidatas, melhores, agora);
        porHistoricoOuSeed(usuario, baseHistoricoOuSeed, candidatas, melhores, agora, temHistoricoReal);
        porSimilarDiretor(usuario, baseHistoricoOuSeed, candidatas, melhores, agora);
        porProximidadeGeografica(usuario, candidatas, melhores, agora);
        porFaixaEtaria(usuario, candidatas, melhores, agora);
        porSazonalidade(usuario, candidatas, melhores, agora);

        List<Recomendacao> resultado = melhores.values().stream()
                .sorted((a, b) -> Float.compare(b.getScore(), a.getScore()))
                .limit(MAX_RECOMENDACOES)
                .toList();

        recomendacaoRepository.deleteByUsuarioId(usuarioId);

        return recomendacaoRepository.saveAll(resultado);
    }

    @Transactional
    public void invalidarRecomendacoes(UUID usuarioId) {
        recomendacaoRepository.deleteByUsuarioId(usuarioId);
    }

    @Transactional(readOnly = true)
    public List<Recomendacao> listarPorUsuario(UUID usuarioId) {
        LocalDateTime agora = LocalDateTime.now();
        return recomendacaoRepository.findByUsuarioIdOrderByScoreDesc(usuarioId).stream()
                .filter(recomendacao -> recomendacao.getObra().isExibivelEm(agora))
                .toList();
    }

    @Transactional
    public List<Recomendacao> obterOuGerarRecomendacoes(UUID usuarioId) {
        List<Recomendacao> existentes = listarPorUsuario(usuarioId);
        if (existentes.isEmpty()) {
            return gerarParaUsuario(usuarioId);
        }
        return existentes;
    }

    @Transactional
    public List<RecomendacaoResponse> obterOuGerarResponses(UUID usuarioId) {
        return obterOuGerarRecomendacoes(usuarioId).stream()
                .map(recomendacaoMapper::toResponse)
                .toList();
    }

    @Transactional
    public List<RecomendacaoResponse> gerarResponsesParaUsuario(UUID usuarioId) {
        return gerarParaUsuario(usuarioId).stream()
                .map(recomendacaoMapper::toResponse)
                .toList();
    }

    @Transactional
    public RecomendacaoHomeResponse obterHome(UUID usuarioId) {
        List<Recomendacao> recomendacoes = obterOuGerarRecomendacoes(usuarioId);
        if (recomendacoes.isEmpty()) {
            return new RecomendacaoHomeResponse(null, List.of());
        }

        RecomendacaoResponse destaque = recomendacaoMapper.toResponse(recomendacoes.get(0));

        List<RecomendacaoResponse> todosResponses = recomendacoes.stream()
                .map(recomendacaoMapper::toResponse)
                .toList();

        List<PrateleiraResponse> especificas = new ArrayList<>();

        List<RecomendacaoResponse> porHistorico = recomendacoes.stream()
                .filter(r -> r.getAlgoritmo() == AlgoritmoRecomendacao.HISTORICO)
                .map(recomendacaoMapper::toResponse)
                .toList();
        if (!porHistorico.isEmpty()) {
            especificas.add(new PrateleiraResponse(
                    "porque-voce-assistiu",
                    "Porque Você Assistiu",
                    porHistorico
            ));
        }

        List<RecomendacaoResponse> porGostoSeed = recomendacoes.stream()
                .filter(r -> r.getAlgoritmo() == AlgoritmoRecomendacao.OBRA_INTERESSE)
                .map(recomendacaoMapper::toResponse)
                .toList();
        if (!porGostoSeed.isEmpty()) {
            especificas.add(new PrateleiraResponse(
                    "com-base-no-seu-gosto",
                    "Com Base no Seu Gosto",
                    porGostoSeed
            ));
        }

        List<RecomendacaoResponse> porDiretor = recomendacoes.stream()
                .filter(r -> r.getAlgoritmo() == AlgoritmoRecomendacao.SIMILAR_DIRETOR)
                .map(recomendacaoMapper::toResponse)
                .toList();
        if (!porDiretor.isEmpty()) {
            especificas.add(new PrateleiraResponse(
                    "mesmo-diretor",
                    "Mais Obras dos Seus Diretores Favoritos",
                    porDiretor
            ));
        }

        List<RecomendacaoResponse> porGeo = recomendacoes.stream()
                .filter(r -> r.getAlgoritmo() == AlgoritmoRecomendacao.PROXIMIDADE_GEOGRAFICA)
                .map(recomendacaoMapper::toResponse)
                .toList();
        if (!porGeo.isEmpty()) {
            Usuario usuario = usuarioService.buscarEntidadePorId(usuarioId);
            String nomeEstado = UnidadeFederativa.buscarPorSigla(usuario.getEstado())
                    .map(UnidadeFederativa::getNome)
                    .orElse("Sua Região");
            especificas.add(new PrateleiraResponse(
                    "cinema-perto-de-voce",
                    "Cinema Perto de Você: " + nomeEstado,
                    porGeo
            ));
        }

        List<RecomendacaoResponse> porIdade = recomendacoes.stream()
                .filter(r -> r.getAlgoritmo() == AlgoritmoRecomendacao.FAIXA_ETARIA)
                .map(recomendacaoMapper::toResponse)
                .toList();
        if (!porIdade.isEmpty()) {
            especificas.add(new PrateleiraResponse(
                    "no-seu-momento",
                    "No Seu Momento",
                    porIdade
            ));
        }

        List<RecomendacaoResponse> porSazonal = recomendacoes.stream()
                .filter(r -> r.getAlgoritmo() == AlgoritmoRecomendacao.SAZONAL)
                .map(recomendacaoMapper::toResponse)
                .toList();
        if (!porSazonal.isEmpty()) {
            especificas.add(new PrateleiraResponse(
                    "especial-da-temporada",
                    obterTituloSazonal(LocalDate.now().getMonthValue()),
                    porSazonal
            ));
        }

        List<PrateleiraResponse> prateleiras = new ArrayList<>();
        boolean prateleiraEspecificaIdenticaATodos = especificas.size() == 1
                && mesmosItens(todosResponses, especificas.get(0).itens());
        if (!prateleiraEspecificaIdenticaATodos) {
            prateleiras.add(new PrateleiraResponse(
                    "em-alta-para-voce",
                    "Em Sintonia com Você",
                    todosResponses
            ));
        }
        prateleiras.addAll(especificas);

        return new RecomendacaoHomeResponse(destaque, prateleiras);
    }

    private boolean mesmosItens(List<RecomendacaoResponse> a, List<RecomendacaoResponse> b) {
        if (a.size() != b.size()) {
            return false;
        }
        for (int i = 0; i < a.size(); i++) {
            if (!Objects.equals(a.get(i).obraId(), b.get(i).obraId())) {
                return false;
            }
        }
        return true;
    }

    private void porPreferenciaGenero(Usuario usuario, List<ObraAudiovisual> candidatas,
                                      Map<Long, Recomendacao> melhores, LocalDateTime agora) {
        Set<GeneroObra> preferidos = usuario.getGenerosPreferidos();
        if (preferidos == null || preferidos.isEmpty()) {
            return;
        }

        for (ObraAudiovisual obra : candidatas) {
            long comuns = obra.getGeneros().stream().filter(preferidos::contains).count();
            registrar(melhores, usuario, obra, AlgoritmoRecomendacao.PREFERENCIA_GENERO,
                    (float) comuns / preferidos.size(), agora);
        }
    }

    private void porHistoricoOuSeed(Usuario usuario, Iterable<ObraAudiovisual> baseObras,
                                    List<ObraAudiovisual> candidatas, Map<Long, Recomendacao> melhores,
                                    LocalDateTime agora, boolean temHistoricoReal) {
        Map<GeneroObra, Integer> frequencia = new HashMap<>();
        int total = 0;
        for (ObraAudiovisual obra : baseObras) {
            for (GeneroObra genero : obra.getGeneros()) {
                frequencia.put(genero, frequencia.getOrDefault(genero, 0) + 1);
                total++;
            }
        }
        if (total == 0) {
            return;
        }

        AlgoritmoRecomendacao algoritmo = temHistoricoReal ? AlgoritmoRecomendacao.HISTORICO : AlgoritmoRecomendacao.OBRA_INTERESSE;

        for (ObraAudiovisual obra : candidatas) {
            int peso = 0;
            for (GeneroObra genero : obra.getGeneros()) {
                peso += frequencia.getOrDefault(genero, 0);
            }
            registrar(melhores, usuario, obra, algoritmo, (float) peso / total, agora);
        }
    }

    private void porSimilarDiretor(Usuario usuario, Iterable<ObraAudiovisual> baseObras,
                                   List<ObraAudiovisual> candidatas, Map<Long, Recomendacao> melhores,
                                   LocalDateTime agora) {
        Set<String> diretores = new HashSet<>();
        for (ObraAudiovisual obra : baseObras) {
            if (obra.getDiretor() != null && !obra.getDiretor().isBlank()) {
                diretores.add(obra.getDiretor().trim().toLowerCase());
            }
        }

        for (ObraAudiovisual obra : candidatas) {
            if (obra.getDiretor() != null && diretores.contains(obra.getDiretor().trim().toLowerCase())) {
                registrar(melhores, usuario, obra, AlgoritmoRecomendacao.SIMILAR_DIRETOR, 1.0f, agora);
            }
        }
    }

    private void porProximidadeGeografica(Usuario usuario, List<ObraAudiovisual> candidatas,
                                          Map<Long, Recomendacao> melhores, LocalDateTime agora) {
        UnidadeFederativa ufUser = UnidadeFederativa.buscarPorSigla(usuario.getEstado()).orElse(null);
        if (ufUser == null) {
            return;
        }

        for (ObraAudiovisual obra : candidatas) {
            UnidadeFederativa ufObra = UnidadeFederativa.buscarPorSigla(obra.getEstadoOrigemEfetivo()).orElse(null);
            if (ufObra == null) {
                continue;
            }
            if (ufUser == ufObra) {
                registrar(melhores, usuario, obra, AlgoritmoRecomendacao.PROXIMIDADE_GEOGRAFICA, 0.98f, agora);
            } else if (ufUser.getRegiao().equals(ufObra.getRegiao())) {
                registrar(melhores, usuario, obra, AlgoritmoRecomendacao.PROXIMIDADE_GEOGRAFICA, 0.65f, agora);
            }
        }
    }

    private void porFaixaEtaria(Usuario usuario, List<ObraAudiovisual> candidatas,
                                Map<Long, Recomendacao> melhores, LocalDateTime agora) {
        if (usuario.getDataNascimento() == null) {
            return;
        }
        int idade = Period.between(usuario.getDataNascimento(), LocalDate.now()).getYears();

        for (ObraAudiovisual obra : candidatas) {
            ClassificacaoIndicativa c = obra.getClassificacaoIndicativa();
            boolean match = false;
            if (idade < 12) {
                match = (c == ClassificacaoIndicativa.LIVRE || c == ClassificacaoIndicativa.DEZ)
                        && obra.getGeneros().stream().anyMatch(g ->
                        g.getNome() == NomeGenero.INFANTIL || g.getNome() == NomeGenero.ANIMACAO);
            } else if (idade < 18) {
                match = (c == ClassificacaoIndicativa.DOZE || c == ClassificacaoIndicativa.QUATORZE || c == ClassificacaoIndicativa.DEZESSEIS)
                        && obra.getGeneros().stream().anyMatch(g ->
                        g.getNome() == NomeGenero.FICCAO || g.getNome() == NomeGenero.AVENTURA
                                || g.getNome() == NomeGenero.ANIMACAO || g.getNome() == NomeGenero.COMEDIA);
            } else {
                match = (c == ClassificacaoIndicativa.DEZESSEIS || c == ClassificacaoIndicativa.DEZOITO);
            }

            if (match) {
                registrar(melhores, usuario, obra, AlgoritmoRecomendacao.FAIXA_ETARIA, 0.85f, agora);
            }
        }
    }

    private void porSazonalidade(Usuario usuario, List<ObraAudiovisual> candidatas,
                                 Map<Long, Recomendacao> melhores, LocalDateTime agora) {
        Set<NomeGenero> generosSazonais = obterGenerosSazonais(agora.getMonthValue());
        if (generosSazonais.isEmpty()) {
            return;
        }

        for (ObraAudiovisual obra : candidatas) {
            boolean combina = obra.getGeneros().stream().anyMatch(g -> generosSazonais.contains(g.getNome()));
            if (combina) {
                registrar(melhores, usuario, obra, AlgoritmoRecomendacao.SAZONAL, 0.82f, agora);
            }
        }
    }

    private Set<NomeGenero> obterGenerosSazonais(int mes) {
        return switch (mes) {
            case 1, 2 -> Set.of(NomeGenero.MUSICAL, NomeGenero.COMEDIA, NomeGenero.AVENTURA);
            case 6, 7 -> Set.of(NomeGenero.MUSICAL, NomeGenero.HISTORICO, NomeGenero.DOCUMENTARIO);
            case 10 -> Set.of(NomeGenero.INFANTIL, NomeGenero.ANIMACAO, NomeGenero.TERROR, NomeGenero.FANTASIA);
            case 11 -> Set.of(NomeGenero.DOCUMENTARIO, NomeGenero.HISTORICO, NomeGenero.BIOGRAFIA);
            case 12 -> Set.of(NomeGenero.INFANTIL, NomeGenero.ANIMACAO, NomeGenero.COMEDIA, NomeGenero.MUSICAL);
            default -> Set.of(NomeGenero.DOCUMENTARIO, NomeGenero.DRAMA);
        };
    }

    //verificar apos essa logica
    private String obterTituloSazonal(int mes) {
        return switch (mes) {
            case 1, 2 -> "No Ritmo do Verão e Carnaval";
            case 6, 7 -> "Especial São João e Tradições Populares";
            case 10 -> "Especial Fantasia e Mistério";
            case 11 -> "Especial Mês da Consciência Negra";
            case 12 -> "Especial Fim de Ano em Família";
            default -> "Destaques da Temporada";
        };
    }

    private void registrar(Map<Long, Recomendacao> melhores, Usuario usuario, ObraAudiovisual obra,
                           AlgoritmoRecomendacao algoritmo, float score, LocalDateTime agora) {
        if (score <= 0) {
            return;
        }

        Recomendacao atual = melhores.get(obra.getId());
        if (atual == null) {
            melhores.put(obra.getId(), Recomendacao.builder()
                    .usuario(usuario)
                    .obra(obra)
                    .algoritmo(algoritmo)
                    .score(score)
                    .geradaEm(agora)
                    .build());
            return;
        }

        if (isAlgoritmoPessoal(atual.getAlgoritmo()) && !isAlgoritmoPessoal(algoritmo)) {
            return;
        }

        if (score > atual.getScore()) {
            melhores.put(obra.getId(), Recomendacao.builder()
                    .usuario(usuario)
                    .obra(obra)
                    .algoritmo(algoritmo)
                    .score(score)
                    .geradaEm(agora)
                    .build());
        }
    }

    private boolean isAlgoritmoPessoal(AlgoritmoRecomendacao algoritmo) {
        return algoritmo == AlgoritmoRecomendacao.PREFERENCIA_GENERO
                || algoritmo == AlgoritmoRecomendacao.HISTORICO
                || algoritmo == AlgoritmoRecomendacao.OBRA_INTERESSE
                || algoritmo == AlgoritmoRecomendacao.SIMILAR_DIRETOR;
    }

    private boolean podeAssistir(Usuario usuario, ObraAudiovisual obra) {
        ClassificacaoIndicativa classificacao = obra.getClassificacaoIndicativa();

        if (classificacao.isAdulto() && !Boolean.TRUE.equals(usuario.getAceitaConteudoAdulto())) {
            return false;
        }
        if (usuario.getDataNascimento() != null) {
            int idade = Period.between(usuario.getDataNascimento(), LocalDate.now()).getYears();
            return idade >= classificacao.getIdadeMinima();
        }
        return true;
    }
}
