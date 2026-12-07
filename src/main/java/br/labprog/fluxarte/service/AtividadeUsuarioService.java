package br.labprog.fluxarte.service;

import br.labprog.fluxarte.dto.request.AtividadeUsuarioRequest;
import br.labprog.fluxarte.dto.response.AtividadeUsuarioResponse;
import br.labprog.fluxarte.exceptions.RegraNegocioException;
import br.labprog.fluxarte.mapper.AtividadeUsuarioMapper;
import br.labprog.fluxarte.model.AtividadeUsuario;
import br.labprog.fluxarte.model.Usuario;
import br.labprog.fluxarte.model.enums.TipoAtividade;
import br.labprog.fluxarte.repository.AtividadeUsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AtividadeUsuarioService {

    private final AtividadeUsuarioRepository atividadeRepository;
    private final UsuarioService usuarioService;
    private final ObraAudiovisualService obraService;
    private final AtividadeUsuarioMapper atividadeMapper;

    @Transactional
    public AtividadeUsuarioResponse registrar(UUID usuarioId, AtividadeUsuarioRequest request) {
        if (request == null) {
            throw new RegraNegocioException("Dados da atividade sao obrigatorios");
        }
        Usuario usuario = usuarioService.buscarEntidadePorId(usuarioId);

        if (request.tipoAtividade() != TipoAtividade.BUSCA && request.obraIdReferenciada() != null) {
            obraService.buscarEntidadePorId(request.obraIdReferenciada());
        }

        AtividadeUsuario atividade = atividadeMapper.toEntity(request);
        atividade.setUsuario(usuario);
        if (request.tipoAtividade() == TipoAtividade.BUSCA) {
            atividade.setTermoBusca(request.termoBusca() != null ? request.termoBusca().trim() : null);
            atividade.setObraIdReferenciada(null);
        } else {
            atividade.setTermoBusca(null);
            atividade.setObraIdReferenciada(request.obraIdReferenciada());
        }

        return atividadeMapper.toResponse(atividadeRepository.save(atividade));
    }

    @Transactional(readOnly = true)
    public List<AtividadeUsuarioResponse> listarPorUsuario(UUID usuarioId) {
        return atividadeRepository.findByUsuarioIdOrderByRegistradoEmDescIdDesc(usuarioId).stream()
                .map(atividadeMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AtividadeUsuarioResponse> listarPorUsuarioETipo(UUID usuarioId, TipoAtividade tipo) {
        return atividadeRepository.findByUsuarioIdAndTipoAtividadeOrderByRegistradoEmDescIdDesc(usuarioId, tipo).stream()
                .map(atividadeMapper::toResponse)
                .toList();
    }
}