\set ON_ERROR_STOP on
\set aplicar __APLICAR__
BEGIN;
\if :aplicar
LOCK TABLE obra_audiovisual, midia_streaming, eventos IN SHARE ROW EXCLUSIVE MODE;
\endif

CREATE TEMP TABLE entrada_cinemateca ON COMMIT DROP AS
SELECT (item->'registro'->>'id')::bigint AS externo,
       item->'registro' AS dados, item->>'poster' AS poster
FROM jsonb_array_elements(__ENTRADA__) AS entrada(item);

CREATE TEMP TABLE mapa_cinemateca ON COMMIT DROP AS
SELECT key::bigint AS externo, value::bigint AS interno FROM jsonb_each_text(__MAPA__);

CREATE TEMP TABLE candidatos_cinemateca ON COMMIT DROP AS
SELECT e.externo, o.id AS interno FROM entrada_cinemateca e
JOIN obra_audiovisual o ON o.origem = 'GUARNICE' AND o.id_externo = e.externo
UNION
SELECT e.externo, m.interno FROM entrada_cinemateca e JOIN mapa_cinemateca m USING (externo)
UNION
SELECT e.externo, m.obra_id FROM entrada_cinemateca e
JOIN midia_streaming m ON m.tipo_midia = 'PRINCIPAL' AND (
    substring(m.eduplay_embed_url from '[?&]idFilme=([0-9]+)') = e.externo::text
       AND m.eduplay_embed_url ~ '^https://([^/]+\.)?ufma\.br/'
    OR substring(e.dados->>'linkVideoFilme' from '[?&]videoId=([0-9]+)') = COALESCE(
       substring(m.player_externo_url from '^https://dados-guarnice\.ufma\.br/[^?]*[?&]videoId=([0-9]+)'),
       substring(m.eduplay_embed_url from '^https://dados-guarnice\.ufma\.br/[^?]*[?&]videoId=([0-9]+)'),
       substring(m.eduplay_embed_url from '^https://eduplay\.rnp\.br/app/video/embed/([0-9]+)'))
)
WHERE NOT EXISTS (SELECT 1 FROM mapa_cinemateca x WHERE x.externo = e.externo)
  AND NOT EXISTS (SELECT 1 FROM obra_audiovisual o
                  WHERE o.origem = 'GUARNICE' AND o.id_externo = e.externo);

CREATE TEMP TABLE decisao_cinemateca ON COMMIT DROP AS
WITH escolhas AS (
    SELECT e.externo, min(c.interno) AS interno, count(c.interno) AS candidatos
    FROM entrada_cinemateca e LEFT JOIN candidatos_cinemateca c USING (externo)
    GROUP BY e.externo
)
SELECT x.externo, x.interno, CASE
    WHEN x.candidatos > 1 THEN 'mais de uma correspondência'
    WHEN x.interno IS NOT NULL AND o.id IS NULL THEN 'ID interno inexistente'
    WHEN o.id_externo IS NOT NULL AND (o.origem, o.id_externo) IS DISTINCT FROM ('GUARNICE', x.externo)
        THEN 'obra já vinculada a outra origem ou ID'
    WHEN x.interno IS NOT NULL AND count(*) OVER (PARTITION BY x.interno) > 1
        THEN 'ID interno proposto para mais de uma obra'
    WHEN x.interno IS NULL
        AND NOT EXISTS (SELECT 1 FROM mapa_cinemateca m WHERE m.externo=x.externo AND m.interno IS NULL)
        AND EXISTS (
        SELECT 1 FROM obra_audiovisual igual
        WHERE lower(btrim(igual.titulo)) = lower(btrim(e.dados->>'titulo'))
    ) THEN 'título existente sem identificação segura'
END AS conflito
FROM escolhas x JOIN entrada_cinemateca e USING (externo)
LEFT JOIN obra_audiovisual o ON o.id = x.interno;

SELECT count(*) FILTER (WHERE conflito IS NULL AND interno IS NOT NULL) AS atualizar,
       count(*) FILTER (WHERE conflito IS NULL AND interno IS NULL) AS inserir,
       count(*) FILTER (WHERE conflito IS NOT NULL) AS conflitos
FROM decisao_cinemateca;
SELECT d.externo, e.dados->>'titulo' AS titulo, d.conflito,
       ARRAY(SELECT c.interno FROM candidatos_cinemateca c WHERE c.externo=d.externo ORDER BY c.interno)
           AS candidatos
FROM decisao_cinemateca d JOIN entrada_cinemateca e USING (externo)
WHERE d.conflito IS NOT NULL ORDER BY d.externo;

\if :aplicar
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM decisao_cinemateca WHERE conflito IS NOT NULL) THEN
        RAISE EXCEPTION 'Resolva os conflitos informados na prévia antes de importar.';
    END IF;
END $$;

INSERT INTO obra_audiovisual (origem, id_externo, titulo, sinopse, diretor, ano_producao,
    classificacao_indicativa, duracao_segundos, poster_url, status, disponivel, criado_em, atualizado_em)
SELECT 'GUARNICE', e.externo, btrim(dados->>'titulo'), nullif(btrim(dados->>'sinopse'), ''),
       nullif(nullif(btrim(dados->>'direcao'), ''), 'N/A'), (dados->>'ano')::integer,
       dados->>'classificacaoIndicativa', (dados->>'duracaoSegundos')::integer, e.poster,
       CASE WHEN dados->>'statusPublicacao' = 'PUBLICO' THEN 'ATIVO' ELSE 'INATIVO' END,
       COALESCE(dados->>'linkVideoFilme' ~ '^https://[^/]+', false), now(), now()
FROM entrada_cinemateca e JOIN decisao_cinemateca d USING (externo)
WHERE d.interno IS NULL;

UPDATE obra_audiovisual o
SET origem = 'GUARNICE', id_externo = e.externo, titulo = btrim(dados->>'titulo'),
    sinopse = COALESCE(nullif(btrim(dados->>'sinopse'), ''), o.sinopse),
    diretor = COALESCE(nullif(nullif(btrim(dados->>'direcao'), ''), 'N/A'), o.diretor),
    ano_producao = COALESCE((dados->>'ano')::integer, o.ano_producao),
    classificacao_indicativa = dados->>'classificacaoIndicativa',
    duracao_segundos = COALESCE((dados->>'duracaoSegundos')::integer, o.duracao_segundos),
    poster_url = COALESCE(e.poster, o.poster_url), atualizado_em = now()
FROM entrada_cinemateca e JOIN decisao_cinemateca d USING (externo)
WHERE o.id = d.interno;

CREATE TEMP TABLE obras_importadas ON COMMIT DROP AS
SELECT o.id, e.dados FROM entrada_cinemateca e
JOIN obra_audiovisual o ON o.origem = 'GUARNICE' AND o.id_externo = e.externo;

CREATE TEMP TABLE generos_importados ON COMMIT DROP AS
SELECT o.id AS obra_id, rotulo, CASE rotulo
    WHEN 'Animação' THEN 'ANIMACAO' WHEN 'Aventura' THEN 'AVENTURA'
    WHEN 'Comédia' THEN 'COMEDIA' WHEN 'Documentário' THEN 'DOCUMENTARIO'
    WHEN 'Drama' THEN 'DRAMA' WHEN 'Experimental' THEN 'EXPERIMENTAL'
    WHEN 'Ficção' THEN 'FICCAO' WHEN 'Ficção científica' THEN 'SCI_FI'
    WHEN 'Infantil' THEN 'INFANTIL' WHEN 'Institucional' THEN 'INSTITUCIONAL'
    WHEN 'Policial' THEN 'POLICIAL' WHEN 'Romance' THEN 'ROMANCE'
    WHEN 'Terror' THEN 'TERROR' WHEN 'Videoarte' THEN 'VIDEOARTE'
    WHEN 'Videoclipe' THEN 'VIDEOCLIPE' END AS nome
FROM obras_importadas o CROSS JOIN LATERAL jsonb_array_elements_text(o.dados->'generos') AS g(rotulo);

INSERT INTO genero_obra (nome)
SELECT DISTINCT nome FROM generos_importados WHERE nome IS NOT NULL ON CONFLICT (nome) DO NOTHING;
INSERT INTO obra_genero (obra_id, genero_id)
SELECT DISTINCT i.obra_id, g.id FROM generos_importados i JOIN genero_obra g USING (nome)
ON CONFLICT DO NOTHING;

INSERT INTO dados_cinemateca (obra_id, uf, status_publicacao_origem, exibir_em_cinemateca, posicao,
    imagem_file, link_votacao, inicio_votacao, fim_votacao, tags, rotulos, ficha_tecnica, registro_original)
SELECT o.id, nullif(btrim(o.dados->>'uf'), ''), o.dados->>'statusPublicacao',
       (o.dados->>'exibirEmCinemateca')::boolean, (o.dados->>'posicao')::integer,
       o.dados->>'imagemFile', o.dados->>'linkFormVotacao',
       (o.dados->>'inicioVotacao')::timestamp, (o.dados->>'fimVotacao')::timestamp, o.dados->'tags',
       COALESCE((SELECT jsonb_agg(g.rotulo ORDER BY g.rotulo) FROM generos_importados g
                 WHERE g.obra_id=o.id AND g.nome IS NULL), '[]'::jsonb),
       COALESCE((SELECT jsonb_object_agg(k, btrim(v)) FROM jsonb_each_text(o.dados) AS campos(k,v)
                 WHERE k IN ('roteiro','fotografia','edicao','arte','trilha','som','elenco','produtora',
                             'miniBioDiretor','complementoFichaTecnica')
                   AND upper(btrim(v)) NOT IN ('','N/A')), '{}'::jsonb), o.dados
FROM obras_importadas o
ON CONFLICT (obra_id) DO UPDATE SET
    uf=EXCLUDED.uf, status_publicacao_origem=EXCLUDED.status_publicacao_origem,
    exibir_em_cinemateca=EXCLUDED.exibir_em_cinemateca, posicao=EXCLUDED.posicao,
    imagem_file=EXCLUDED.imagem_file, link_votacao=EXCLUDED.link_votacao,
    inicio_votacao=EXCLUDED.inicio_votacao, fim_votacao=EXCLUDED.fim_votacao,
    tags=EXCLUDED.tags, rotulos=EXCLUDED.rotulos, ficha_tecnica=EXCLUDED.ficha_tecnica,
    registro_original=EXCLUDED.registro_original;

CREATE TEMP TABLE videos_cinemateca ON COMMIT DROP AS
SELECT o.id AS obra_id, v.tipo, v.url,
       CASE WHEN v.tipo='PRINCIPAL' THEN (o.dados->>'duracaoSegundos')::integer END AS segundos
FROM obras_importadas o CROSS JOIN LATERAL (VALUES
    ('PRINCIPAL', o.dados->>'linkVideoFilme'), ('TRAILER', o.dados->>'linkVideoTrailer'),
    ('VIDEO_DIRETOR', o.dados->>'linkVideoDirecao')
) v(tipo,url)
WHERE v.url ~ '^https://[^/]+';

UPDATE midia_streaming m SET player_externo_url = v.url,
    duracao_segundos = COALESCE(m.duracao_segundos, v.segundos)
FROM videos_cinemateca v
WHERE m.obra_id=v.obra_id AND m.tipo_midia=v.tipo AND (
    m.player_externo_url=v.url OR m.eduplay_embed_url=v.url OR
    substring(v.url from '[?&]videoId=([0-9]+)') =
        substring(m.eduplay_embed_url from '^https://eduplay\.rnp\.br/app/video/embed/([0-9]+)'));

INSERT INTO midia_streaming (obra_id, tipo_midia, player_type, player_externo_url, duracao_segundos, atualizado_em)
SELECT v.obra_id, v.tipo, 'EMBED', v.url, v.segundos, now()
FROM videos_cinemateca v
WHERE NOT EXISTS (SELECT 1 FROM midia_streaming m WHERE m.obra_id=v.obra_id
    AND m.tipo_midia=v.tipo AND m.player_externo_url=v.url);

CREATE TEMP TABLE vinculos_cinemateca ON COMMIT DROP AS
SELECT o.id AS obra_id, 'CATEGORIA' AS tipo, item FROM obras_importadas o,
    LATERAL jsonb_array_elements(o.dados->'categorias') AS c(item)
UNION ALL
SELECT o.id, 'SESSAO', item FROM obras_importadas o,
    LATERAL jsonb_array_elements(o.dados->'sessoes') AS s(item);

INSERT INTO eventos (origem,id_externo,nome,ano,status_publicacao_origem)
SELECT 'GUARNICE', (item->'evento'->>'id')::bigint,
       'Festival Guarnicê', max((item->'evento'->>'ano')::integer), max(item->'evento'->>'statusPublicacao')
FROM vinculos_cinemateca GROUP BY item->'evento'->>'id'
ON CONFLICT (origem,id_externo) DO UPDATE SET
    ano=COALESCE(EXCLUDED.ano,eventos.ano), status_publicacao_origem=EXCLUDED.status_publicacao_origem;

INSERT INTO programacao_cinemateca (origem,tipo,id_externo,evento_id,titulo,status_publicacao_origem,
    competitiva,paralela,posicao,descricao,tags,inicio,fim,dentro_horario_origem)
SELECT DISTINCT ON (v.tipo, (v.item->>'id')::bigint)
       'GUARNICE', v.tipo,(v.item->>'id')::bigint,e.id,v.item->>'titulo',v.item->>'statusPublicacao',
       (v.item->>'competitiva')::boolean,(v.item->>'paralela')::boolean,(v.item->>'posicao')::integer,
       nullif(v.item->>'descricao',''),nullif(v.item->>'tags',''),
       (v.item->>'inicio')::timestamp,(v.item->>'fim')::timestamp,(v.item->>'dentroHorarioExibicao')::boolean
FROM vinculos_cinemateca v JOIN eventos e ON e.origem='GUARNICE' AND e.id_externo=(v.item->'evento'->>'id')::bigint
ORDER BY v.tipo,(v.item->>'id')::bigint,v.obra_id
ON CONFLICT (origem,tipo,id_externo) DO UPDATE SET
    evento_id=EXCLUDED.evento_id,titulo=EXCLUDED.titulo,status_publicacao_origem=EXCLUDED.status_publicacao_origem,
    competitiva=EXCLUDED.competitiva,paralela=EXCLUDED.paralela,posicao=EXCLUDED.posicao,
    descricao=EXCLUDED.descricao,tags=EXCLUDED.tags,inicio=EXCLUDED.inicio,fim=EXCLUDED.fim,
    dentro_horario_origem=EXCLUDED.dentro_horario_origem;

DELETE FROM cinemateca_obra_programacao v USING obras_importadas o WHERE v.obra_id=o.id;
INSERT INTO cinemateca_obra_programacao (obra_id,programacao_id)
SELECT DISTINCT v.obra_id,p.id FROM vinculos_cinemateca v JOIN programacao_cinemateca p
    ON p.origem='GUARNICE' AND p.tipo=v.tipo AND p.id_externo=(v.item->>'id')::bigint;

SELECT count(*) AS obras_importadas FROM obras_importadas;
COMMIT;
\else
ROLLBACK;
\endif
