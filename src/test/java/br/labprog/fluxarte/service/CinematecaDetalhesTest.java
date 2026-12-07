package br.labprog.fluxarte.service;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;

class CinematecaDetalhesTest extends AbstractServiceTest {
    @Autowired private JdbcTemplate jdbc;
    @Autowired private ObraAudiovisualService service;

    @Test
    void fichaMostraSomenteProgramacaoPublicaSemAfetarAListagem() {
        var obra = salvarObra("Obra com ficha");
        obra.setOrigem("GUARNICE");
        obra.setIdExterno(123L);
        obra.setDuracaoSegundos(1219);
        flushAndClear();
        jdbc.update("""
            INSERT INTO dados_cinemateca (obra_id, uf, status_publicacao_origem, tags, rotulos,
                                           ficha_tecnica, registro_original)
            VALUES (?, 'MA', 'PUBLICO', '["cinema"]' FORMAT JSON, '["Expositivo"]' FORMAT JSON,
                    '{"roteiro":"Pessoa do roteiro"}' FORMAT JSON, '{}' FORMAT JSON)
            """, obra.getId());
        jdbc.update("INSERT INTO eventos (id, nome, origem, id_externo, ano, status_publicacao_origem) VALUES (?, ?, ?, ?, ?, ?)",
                9000L, "Festival Guarnicê", "GUARNICE", 14L, 1991, "PUBLICO");
        for (var status : new String[]{"PUBLICO", "PRIVADO"}) {
            long id = "PUBLICO".equals(status) ? 9001 : 9002;
            jdbc.update("""
                INSERT INTO programacao_cinemateca (id, origem, id_externo, tipo, titulo, evento_id, status_publicacao_origem)
                VALUES (?, 'GUARNICE', ?, 'CATEGORIA', ?, 9000, ?)
                """, id, id, status, status);
            jdbc.update("INSERT INTO cinemateca_obra_programacao (obra_id, programacao_id) VALUES (?, ?)", obra.getId(), id);
        }

        var resposta = service.buscarPorId(obra.getId());
        assertThat(resposta.cinemateca().duracaoSegundos()).isEqualTo(1219);
        assertThat(resposta.cinemateca().tags()).containsExactly("cinema");
        assertThat(resposta.cinemateca().fichaTecnica()).containsEntry("roteiro", "Pessoa do roteiro");
        assertThat(resposta.cinemateca().programacao()).extracting("titulo").containsExactly("PUBLICO");
        assertThat(service.listarTodas()).filteredOn(item -> item.id().equals(obra.getId()))
                .allMatch(item -> item.cinemateca() == null);
    }
}
