package br.labprog.fluxarte.sincronizacao;

import br.labprog.fluxarte.model.enums.NomeGenero;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.SqlParameterValue;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.ObjectMapper;

import java.sql.Types;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Grava as obras do Guarnice com SQL puro. As tabelas dados_cinemateca e programacao_cinemateca
 * nao tem setters nas entidades (foram carregadas por script), entao JDBC e o caminho mais direto.
 */
@Repository
public class RepositorioGuarniceJdbc implements RepositorioGuarnice {

    static final String ORIGEM = "GUARNICE";
    static final String NOME_EVENTO = "Festival Guarnicê";
    static final long ID_FICTICIO_SIMULACAO = 1_000_000_000L;

    private final JdbcTemplate jdbc;
    private final TransactionTemplate transacao;
    private final ObjectMapper mapper;
    private final String modeloImagem;

    public RepositorioGuarniceJdbc(
            JdbcTemplate jdbc,
            PlatformTransactionManager gerenteTransacao,
            ObjectMapper mapper,
            @Value("${fluxarte.sincronizacao.imagem-url-modelo:}") String modeloImagem) {
        this.jdbc = jdbc;
        this.transacao = new TransactionTemplate(gerenteTransacao);
        this.mapper = mapper;
        this.modeloImagem = (modeloImagem == null || modeloImagem.isBlank())
                ? UrlsGuarnice.MODELO_IMAGEM_PADRAO
                : modeloImagem.trim();
    }

    @Override
    public Set<Long> idsJaImportados() {
        List<Long> ids = jdbc.queryForList(SQL_IDS_IMPORTADOS, Long.class, ORIGEM);
        return new HashSet<>(ids);
    }

    @Override
    public Long importar(FilmeGuarnice filme, boolean simular) {
        return transacao.execute(status -> {
            Long idExternoGravado = filme.idExterno();
            // Na simulacao com id que ja existe, usa um id de mentira para nao bater na restricao unica
            if (simular && !jdbc.queryForList(SQL_OBRA_EXISTE, Long.class, ORIGEM, filme.idExterno()).isEmpty()) {
                idExternoGravado = filme.idExterno() + ID_FICTICIO_SIMULACAO;
            }
            Long obraId = inserirObra(filme, idExternoGravado);
            inserirMidias(obraId, filme);
            inserirGenero(obraId, filme);
            inserirDadosCinemateca(obraId, filme);
            ligarProgramacao(obraId, filme);
            if (simular) {
                status.setRollbackOnly();
            }
            return obraId;
        });
    }

    // ---- obra ----

    private Long inserirObra(FilmeGuarnice f, Long idExternoGravado) {
        boolean disponivel = f.publico() && f.exibirEmCinemateca();
        String imagem = UrlsGuarnice.imagem(modeloImagem, f.arquivoImagem());
        LocalDateTime agora = LocalDateTime.now();
        return jdbc.queryForObject(SQL_OBRA, Long.class,
                f.titulo(), f.diretor(), f.sinopse(), f.anoProducao(),
                imagem, imagem, UrlsGuarnice.detalhes(f.idExterno()),
                ORIGEM, idExternoGravado, f.duracaoSegundos(),
                disponivel, disponivel ? "ATIVO" : "INATIVO",
                f.classificacao().name(), f.estadoOrigem(), "APROVADO", agora, agora);
    }

    private void inserirMidias(Long obraId, FilmeGuarnice f) {
        inserirMidia(obraId, "PRINCIPAL", f.embedFilme(), f.duracaoSegundos());
        inserirMidia(obraId, "TRAILER", f.embedTrailer(), null);
        inserirMidia(obraId, "VIDEO_DIRETOR", f.embedDirecao(), null);
    }

    private void inserirMidia(Long obraId, String tipo, String embed, Integer duracao) {
        if (embed == null) {
            return;
        }
        jdbc.update(SQL_MIDIA, obraId, tipo, embed, "EMBED", duracao, LocalDateTime.now());
    }

    // ---- genero ----

    private void inserirGenero(Long obraId, FilmeGuarnice f) {
        NomeGenero genero = f.genero();
        if (genero == null) {
            return;
        }
        List<Long> existentes = jdbc.queryForList(SQL_GENERO_BUSCAR, Long.class, genero.name());
        Long generoId = existentes.isEmpty()
                ? jdbc.queryForObject(SQL_GENERO_INSERIR, Long.class, genero.name())
                : existentes.get(0);
        jdbc.update(SQL_OBRA_GENERO, obraId, generoId);
    }

    // ---- dados da cinemateca ----

    private void inserirDadosCinemateca(Long obraId, FilmeGuarnice f) {
        jdbc.update(SQL_DADOS,
                obraId, f.estadoOrigem(), f.statusPublicacao(), f.exibirEmCinemateca(), f.posicao(),
                f.arquivoImagem(), f.linkVotacao(), f.inicioVotacao(), f.fimVotacao(),
                json(f.tags()), json(List.of()), json(f.fichaTecnica()), json(f.registroOriginal()));
    }

    private SqlParameterValue json(Object valor) {
        return new SqlParameterValue(Types.OTHER, mapper.writeValueAsString(valor));
    }

    // ---- eventos, categorias e sessoes ----

    private void ligarProgramacao(Long obraId, FilmeGuarnice f) {
        Set<Long> ligadas = new HashSet<>();
        for (FilmeGuarnice.CategoriaGuarnice categoria : f.categorias()) {
            if (categoria.id() == null) {
                continue;
            }
            Long eventoId = eventoParaId(categoria.eventoId(), categoria.eventoAno(), categoria.eventoStatus());
            Long programacaoId = programacao("CATEGORIA", categoria.id(), () -> jdbc.queryForObject(
                    SQL_PROGRAMACAO_CATEGORIA, Long.class,
                    ORIGEM, categoria.id(), "CATEGORIA", categoria.titulo(), categoria.statusPublicacao(),
                    categoria.competitiva(), categoria.paralela(), categoria.posicao(),
                    categoria.descricao(), categoria.tags(), eventoId));
            ligar(obraId, programacaoId, ligadas);
        }
        for (FilmeGuarnice.SessaoGuarnice sessao : f.sessoes()) {
            Long eventoId = eventoParaId(sessao.eventoId(), null, sessao.eventoStatus());
            Long programacaoId = programacao("SESSAO", sessao.id(), () -> jdbc.queryForObject(
                    SQL_PROGRAMACAO_SESSAO, Long.class,
                    ORIGEM, sessao.id(), "SESSAO", sessao.titulo(), sessao.statusPublicacao(),
                    sessao.inicio(), sessao.fim(), sessao.dentroHorario(), eventoId));
            ligar(obraId, programacaoId, ligadas);
        }
    }

    private Long eventoParaId(Long idExterno, Integer ano, String status) {
        List<Long> existentes = jdbc.queryForList(SQL_EVENTO_BUSCAR, Long.class, ORIGEM, idExterno);
        if (!existentes.isEmpty()) {
            return existentes.get(0);
        }
        return jdbc.queryForObject(SQL_EVENTO_INSERIR, Long.class, ORIGEM, idExterno, ano, status, NOME_EVENTO);
    }

    private Long programacao(String tipo, Long idExterno, Supplier<Long> criar) {
        List<Long> existentes = jdbc.queryForList(SQL_PROGRAMACAO_BUSCAR, Long.class, ORIGEM, tipo, idExterno);
        return existentes.isEmpty() ? criar.get() : existentes.get(0);
    }

    private void ligar(Long obraId, Long programacaoId, Set<Long> ligadas) {
        if (ligadas.add(programacaoId)) {
            jdbc.update(SQL_LIGAR_PROGRAMACAO, obraId, programacaoId);
        }
    }

    // ---- SQL ----

    static final String SQL_IDS_IMPORTADOS =
            "SELECT id_externo FROM obra_audiovisual WHERE origem = ? AND id_externo IS NOT NULL";

    static final String SQL_OBRA_EXISTE =
            "SELECT id FROM obra_audiovisual WHERE origem = ? AND id_externo = ?";

    static final String SQL_OBRA = """
            INSERT INTO obra_audiovisual
                (titulo, diretor, sinopse, ano_producao, poster_url, banner_url, detalhes_url,
                 origem, id_externo, duracao_segundos, disponivel, status, classificacao_indicativa,
                 estado_origem, status_aprovacao, criado_em, atualizado_em)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            RETURNING id""";

    static final String SQL_MIDIA = """
            INSERT INTO midia_streaming (obra_id, tipo_midia, eduplay_embed_url, player_type, duracao_segundos, atualizado_em)
            VALUES (?, ?, ?, ?, ?, ?)""";

    static final String SQL_GENERO_BUSCAR = "SELECT id FROM genero_obra WHERE nome = ?";
    static final String SQL_GENERO_INSERIR = "INSERT INTO genero_obra (nome) VALUES (?) RETURNING id";
    static final String SQL_OBRA_GENERO = "INSERT INTO obra_genero (obra_id, genero_id) VALUES (?, ?)";

    static final String SQL_DADOS = """
            INSERT INTO dados_cinemateca
                (obra_id, uf, status_publicacao_origem, exibir_em_cinemateca, posicao, imagem_file,
                 link_votacao, inicio_votacao, fim_votacao, tags, rotulos, ficha_tecnica, registro_original)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)""";

    static final String SQL_EVENTO_BUSCAR = "SELECT id FROM eventos WHERE origem = ? AND id_externo = ?";
    static final String SQL_EVENTO_INSERIR = """
            INSERT INTO eventos (origem, id_externo, ano, status_publicacao_origem, nome)
            VALUES (?, ?, ?, ?, ?) RETURNING id""";

    static final String SQL_PROGRAMACAO_BUSCAR =
            "SELECT id FROM programacao_cinemateca WHERE origem = ? AND tipo = ? AND id_externo = ?";
    static final String SQL_PROGRAMACAO_CATEGORIA = """
            INSERT INTO programacao_cinemateca
                (origem, id_externo, tipo, titulo, status_publicacao_origem, competitiva, paralela,
                 posicao, descricao, tags, evento_id)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id""";
    static final String SQL_PROGRAMACAO_SESSAO = """
            INSERT INTO programacao_cinemateca
                (origem, id_externo, tipo, titulo, status_publicacao_origem, inicio, fim,
                 dentro_horario_origem, evento_id)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id""";
    static final String SQL_LIGAR_PROGRAMACAO =
            "INSERT INTO cinemateca_obra_programacao (obra_id, programacao_id) VALUES (?, ?)";
}