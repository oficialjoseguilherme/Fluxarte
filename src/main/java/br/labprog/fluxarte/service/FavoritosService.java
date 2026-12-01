package br.labprog.fluxarte.service;

import br.labprog.fluxarte.dto.response.ObraAudiovisualResponse;
import br.labprog.fluxarte.exceptions.RecursoNaoEncontradoException;
import br.labprog.fluxarte.mapper.ObraAudiovisualMapper;
import br.labprog.fluxarte.model.ObraAudiovisual;
import br.labprog.fluxarte.model.Usuario;
import br.labprog.fluxarte.repository.ObraAudiovisualRepository;
import br.labprog.fluxarte.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Collator;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FavoritosService {
    private final UsuarioService usuarioService;
    private final UsuarioRepository usuarioRepository;
    private final ObraAudiovisualRepository obraRepository;
    private final ObraAudiovisualMapper obraMapper;

    @Transactional(readOnly = true)
    public List<ObraAudiovisualResponse> listar(UUID usuarioId) {
        Collator ordem = Collator.getInstance(Locale.forLanguageTag("pt-BR"));
        ordem.setStrength(Collator.SECONDARY);
        return usuarioService.buscarEntidadePorId(usuarioId).getFavoritos().stream()
                .sorted(Comparator.comparing(ObraAudiovisual::getTitulo, ordem)
                        .thenComparing(ObraAudiovisual::getId))
                .map(obraMapper::toResponse)
                .toList();
    }

    @Transactional
    public void adicionar(UUID usuarioId, Long obraId) {
        // A exclusão da obra usa o mesmo bloqueio antes de remover seus vínculos.
        ObraAudiovisual obra = obraRepository.buscarParaAtualizarFavoritos(obraId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Obra não encontrada."));
        bloquearUsuario(usuarioId).getFavoritos().add(obra);
    }

    @Transactional
    public void remover(UUID usuarioId, Long obraId) {
        bloquearUsuario(usuarioId).getFavoritos().removeIf(obra -> obra.getId().equals(obraId));
    }

    private Usuario bloquearUsuario(UUID usuarioId) {
        return usuarioRepository.buscarParaAtualizarFavoritos(usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado."));
    }
}
